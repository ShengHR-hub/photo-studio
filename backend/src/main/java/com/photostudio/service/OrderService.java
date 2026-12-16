package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.common.OrderStatus;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.CommunicationNote;
import com.photostudio.entity.CustomerProfile;
import com.photostudio.entity.OrderStatusLog;
import com.photostudio.entity.Review;
import com.photostudio.entity.Photographer;
import com.photostudio.entity.ScheduleSlot;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.CommunicationNoteMapper;
import com.photostudio.mapper.CustomerProfileMapper;
import com.photostudio.mapper.OrderStatusLogMapper;
import com.photostudio.mapper.ReviewMapper;
import com.photostudio.mapper.PhotographerMapper;
import com.photostudio.mapper.ScheduleSlotMapper;
import com.photostudio.mapper.SysUserMapper;
import com.photostudio.entity.SysUser;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.NoteVO;
import com.photostudio.vo.OrderDetailVO;
import com.photostudio.vo.OrderLogVO;
import com.photostudio.vo.OrderVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 订单状态机与日志（PRD 4.3 表4-4）。
 * 所有状态变更都经过 changeStatus：先校验「当前状态 + 事件」，再用
 * UPDATE ... WHERE id=? AND status=当前状态 做条件更新，最后写日志。
 */
@Service
public class OrderService {

    public static final String EVENT_SUBMIT = "SUBMIT";
    public static final String EVENT_APPROVE = "APPROVE";
    public static final String EVENT_REJECT = "REJECT";
    public static final String EVENT_CANCEL = "CANCEL";
    public static final String EVENT_AUTO_CANCEL = "AUTO_CANCEL";
    public static final String EVENT_SHOOT = "SHOOT";
    public static final String EVENT_SELECT = "SELECT";
    public static final String EVENT_DELIVER = "DELIVER";
    public static final String EVENT_REVIEW = "REVIEW";
    public static final String EVENT_RESCHEDULE = "RESCHEDULE";

    private static final Map<String, Integer> TARGET = Map.of(
            EVENT_APPROVE, 20,
            EVENT_REJECT, 90,
            EVENT_CANCEL, 91,
            EVENT_AUTO_CANCEL, 91,
            EVENT_SHOOT, 30,
            EVENT_SELECT, 40,
            EVENT_DELIVER, 50,
            EVENT_REVIEW, 60
    );

    private static final Map<String, String> EVENT_LABEL = Map.of(
            EVENT_SUBMIT, "提交预约",
            EVENT_APPROVE, "审核通过",
            EVENT_REJECT, "驳回",
            EVENT_CANCEL, "取消预约",
            EVENT_AUTO_CANCEL, "超时自动取消",
            EVENT_SHOOT, "标记已拍摄",
            EVENT_SELECT, "登记选片完成",
            EVENT_DELIVER, "登记交付",
            EVENT_REVIEW, "提交评价",
            EVENT_RESCHEDULE, "改期"
    );

    private final BookingOrderMapper orderMapper;
    private final OrderStatusLogMapper logMapper;
    private final ScheduleSlotMapper slotMapper;
    private final PhotographerMapper photographerMapper;
    private final CustomerProfileMapper profileMapper;
    private final CommunicationNoteMapper noteMapper;
    private final ReviewMapper reviewMapper;
    private final SysUserMapper sysUserMapper;
    private final SlotService slotService;
    private final NotificationService notificationService;
    private final SysConfigService configService;
    private final ReviewConverter reviewConverter;

    public OrderService(BookingOrderMapper orderMapper,
                        OrderStatusLogMapper logMapper,
                        ScheduleSlotMapper slotMapper,
                        PhotographerMapper photographerMapper,
                        CustomerProfileMapper profileMapper,
                        CommunicationNoteMapper noteMapper,
                        ReviewMapper reviewMapper,
                        SysUserMapper sysUserMapper,
                        SlotService slotService,
                        NotificationService notificationService,
                        SysConfigService configService,
                        ReviewConverter reviewConverter) {
        this.orderMapper = orderMapper;
        this.logMapper = logMapper;
        this.slotMapper = slotMapper;
        this.photographerMapper = photographerMapper;
        this.profileMapper = profileMapper;
        this.noteMapper = noteMapper;
        this.reviewMapper = reviewMapper;
        this.sysUserMapper = sysUserMapper;
        this.slotService = slotService;
        this.notificationService = notificationService;
        this.configService = configService;
        this.reviewConverter = reviewConverter;
    }

    // ------------------------------------------------------------ 统一状态变更

    /**
     * 统一的订单状态变更入口。
     *
     * @param extra 追加到条件更新里的字段（审核信息、选片信息等），可为 null
     */
    @Transactional(rollbackFor = Exception.class)
    public BookingOrder changeStatus(Long orderId, String event, Long operatorId, String operatorRole,
                                     String remark, Consumer<UpdateWrapper<BookingOrder>> extra) {
        BookingOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(BizCode.NOT_FOUND, "订单不存在");
        }
        Integer target = TARGET.get(event);
        if (target == null) {
            throw new BizException(BizCode.PARAM_ERROR, "未知的订单事件：" + event);
        }
        int from = order.getStatus() == null ? 0 : order.getStatus();
        if (!OrderStatus.canTransit(from, target)) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED,
                    "订单当前为「" + OrderStatus.labelOf(from) + "」，无法执行「" + EVENT_LABEL.get(event) + "」");
        }

        UpdateWrapper<BookingOrder> uw = new UpdateWrapper<BookingOrder>()
                .eq("id", orderId)
                .eq("status", from)
                .set("status", target);
        if (extra != null) {
            extra.accept(uw);
        }
        int rows = orderMapper.update(null, uw);
        if (rows == 0) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "订单状态已变化，请刷新后重试");
        }

        writeLog(orderId, from, target, event, operatorId, operatorRole, remark);

        // 90 / 91 释放档期（PRD 4.2 第 3 条）
        if (!OrderStatus.occupiesSlot(target)) {
            releaseSlot(order, event);
        }
        return orderMapper.selectById(orderId);
    }

    public void writeLog(Long orderId, Integer from, Integer to, String event,
                         Long operatorId, String operatorRole, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setEvent(event);
        log.setOperatorId(operatorId);
        log.setOperatorRole(operatorRole);
        log.setRemark(SecurityUtil.clean(remark));
        logMapper.insert(log);
    }

    private void releaseSlot(BookingOrder order, String event) {
        ScheduleSlot slot = slotMapper.selectById(order.getSlotId());
        if (slot == null || !order.getId().equals(slot.getOrderId())) {
            return;
        }
        boolean notStarted = slotStart(slot).isAfter(LocalDateTime.now());
        String remark = "订单 " + order.getOrderNo() + (EVENT_REJECT.equals(event) ? " 驳回释放" : " 取消释放");
        slotService.release(slot.getId(), remark, notStarted);
    }

    public LocalDateTime slotStart(ScheduleSlot slot) {
        return LocalDateTime.of(slot.getShootDate(), slot.getStartTime());
    }

    public LocalDateTime slotStart(BookingOrder order) {
        return LocalDateTime.of(order.getShootDate(), order.getStartTime());
    }

    // ------------------------------------------------------------ 具体事件

    /** T1 审核通过 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO approve(Long orderId, Long adminId, String remark) {
        BookingOrder order = require(orderId);
        if (order.getStatus() == null || order.getStatus() != 10) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "只有待审核的预约可以通过");
        }
        ScheduleSlot slot = slotMapper.selectById(order.getSlotId());
        if (slot == null || !orderId.equals(slot.getOrderId())) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "档期已不再关联本订单，请刷新后重试");
        }
        if (!slotStart(slot).isAfter(LocalDateTime.now())) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "档期开始时间已过，请驳回或等待系统自动取消");
        }
        String cleanRemark = SecurityUtil.clean(remark);
        BookingOrder updated = changeStatus(orderId, EVENT_APPROVE, adminId, "ADMIN", cleanRemark, uw -> {
            uw.set("audit_by", adminId);
            uw.set("audit_time", LocalDateTime.now());
            uw.set("audit_remark", cleanRemark);
        });
        notificationService.send(order.getUserId(), "预约已通过审核",
                "订单 " + order.getOrderNo() + " 已通过审核，拍摄时间 "
                        + order.getShootDate() + " " + periodLabel(order.getPeriod())
                        + "，请按时到店。", orderId);
        return toVO(updated);
    }

    /** T2 驳回 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO reject(Long orderId, Long adminId, String reason) {
        BookingOrder order = require(orderId);
        if (order.getStatus() == null || order.getStatus() != 10) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "只有待审核的预约可以驳回");
        }
        String cleanReason = SecurityUtil.clean(reason);
        BookingOrder updated = changeStatus(orderId, EVENT_REJECT, adminId, "ADMIN", "驳回原因：" + cleanReason,
                uw -> {
                    uw.set("audit_by", adminId);
                    uw.set("audit_time", LocalDateTime.now());
                    uw.set("reject_reason", cleanReason);
                });
        notificationService.send(order.getUserId(), "预约未通过审核",
                "订单 " + order.getOrderNo() + " 未通过审核，原因：" + cleanReason + "。档期已释放，您可重新选择时段。",
                orderId);
        return toVO(updated);
    }

    /** T3 / T5 客户取消 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO cancelByCustomer(Long orderId, Long userId, String reason) {
        BookingOrder order = requireOwn(orderId, userId);
        int status = order.getStatus() == null ? 0 : order.getStatus();
        if (status == 20) {
            long hours = Duration.between(LocalDateTime.now(), slotStart(order)).toHours();
            int limit = configService.cancelLimitHours();
            if (hours < limit) {
                throw new BizException(BizCode.CANCEL_NOT_ALLOWED,
                        "距拍摄不足 " + limit + " 小时，请致电门店处理");
            }
        } else if (status != 10) {
            throw new BizException(BizCode.CANCEL_NOT_ALLOWED, "当前订单状态不可取消");
        }
        String cleanReason = SecurityUtil.clean(reason);
        BookingOrder updated = changeStatus(orderId, EVENT_CANCEL, userId, "CUSTOMER",
                cleanReason == null ? "客户取消" : "客户取消：" + cleanReason, uw -> {
                    uw.set("cancel_reason", cleanReason);
                    uw.set("cancel_by_role", "CUSTOMER");
                    uw.set("cancel_time", LocalDateTime.now());
                });
        if (status == 20) {
            notificationService.notifyAdmins("客户取消了已确认的预约",
                    "订单 " + order.getOrderNo() + "（" + order.getContactName() + "）已由客户取消，档期已释放。", orderId);
        }
        return toVO(updated);
    }

    /** T6 管理员取消 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO cancelByAdmin(Long orderId, Long adminId, String reason) {
        BookingOrder order = require(orderId);
        int status = order.getStatus() == null ? 0 : order.getStatus();
        if (status != 10 && status != 20) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "只有待审核或已确认的订单可以取消");
        }
        if (!StringUtils.hasText(reason)) {
            throw new BizException(BizCode.PARAM_ERROR, "请填写取消原因");
        }
        String cleanReason = SecurityUtil.clean(reason);
        BookingOrder updated = changeStatus(orderId, EVENT_CANCEL, adminId, "ADMIN",
                "门店取消：" + cleanReason, uw -> {
                    uw.set("cancel_reason", cleanReason);
                    uw.set("cancel_by_role", "ADMIN");
                    uw.set("cancel_time", LocalDateTime.now());
                });
        notificationService.send(order.getUserId(), "订单已取消",
                "订单 " + order.getOrderNo() + " 已由门店取消，原因：" + cleanReason + "。", orderId);
        return toVO(updated);
    }

    /** T7 标记已拍摄 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO markShot(Long orderId, Long adminId, String remark) {
        BookingOrder order = require(orderId);
        if (order.getStatus() == null || order.getStatus() != 20) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "只有已确认的订单可以标记已拍摄");
        }
        if (LocalDateTime.now().isBefore(slotStart(order))) {
            throw new BizException(BizCode.SHOOT_TIME_NOT_REACHED, "未到拍摄时间，不能提前标记已拍摄");
        }
        BookingOrder updated = changeStatus(orderId, EVENT_SHOOT, adminId, "ADMIN",
                SecurityUtil.clean(remark) == null ? "拍摄完成" : SecurityUtil.clean(remark), null);
        notificationService.send(order.getUserId(), "拍摄已完成",
                "订单 " + order.getOrderNo() + " 已完成拍摄，请留意选片安排。", orderId);
        return toVO(updated);
    }

    /** T8 登记选片完成 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO registerSelection(Long orderId, Long adminId, Integer selectedCount,
                                     Integer extraCount, String extraFeeDesc) {
        BookingOrder order = require(orderId);
        if (order.getStatus() == null || order.getStatus() != 30) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "只有已拍摄的订单可以登记选片");
        }
        int extra = extraCount == null ? 0 : extraCount;
        String desc = SecurityUtil.clean(extraFeeDesc);
        String remark = "选片 " + selectedCount + " 张" + (extra > 0 ? "，加选 " + extra + " 张" : "");
        BookingOrder updated = changeStatus(orderId, EVENT_SELECT, adminId, "ADMIN", remark, uw -> {
            uw.set("selected_count", selectedCount);
            uw.set("extra_count", extra);
            uw.set("extra_fee_desc", desc);
        });
        notificationService.send(order.getUserId(), "选片已完成",
                "订单 " + order.getOrderNo() + " 选片已完成，后期制作中，请耐心等待交付。", orderId);
        return toVO(updated);
    }

    /** T9 登记交付 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO registerDelivery(Long orderId, Long adminId, String deliveryType, String link,
                                    String code, String expressCompany, String expressNo, String remark) {
        BookingOrder order = require(orderId);
        if (order.getStatus() == null || order.getStatus() != 40) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "只有选片完成的订单可以登记交付");
        }
        validateDelivery(deliveryType, link, expressNo);

        String cleanLink = SecurityUtil.clean(link);
        String cleanCode = SecurityUtil.clean(code);
        String cleanCompany = SecurityUtil.clean(expressCompany);
        String cleanNo = SecurityUtil.clean(expressNo);
        String cleanRemark = SecurityUtil.clean(remark);

        BookingOrder updated = changeStatus(orderId, EVENT_DELIVER, adminId, "ADMIN",
                "交付方式：" + deliveryType, uw -> {
                    uw.set("delivery_type", deliveryType);
                    uw.set("delivery_link", cleanLink);
                    uw.set("delivery_code", cleanCode);
                    uw.set("express_company", cleanCompany);
                    uw.set("express_no", cleanNo);
                    uw.set("delivery_remark", cleanRemark);
                    uw.set("delivery_time", LocalDateTime.now());
                });
        notificationService.send(order.getUserId(), "成片已交付",
                "订单 " + order.getOrderNo() + " 已交付，欢迎前往订单详情查看并评价。", orderId);
        return toVO(updated);
    }

    private void validateDelivery(String deliveryType, String link, String expressNo) {
        if (!"网盘".equals(deliveryType) && !"到店领取".equals(deliveryType) && !"快递".equals(deliveryType)) {
            throw new BizException(BizCode.PARAM_ERROR, "交付方式只能是 网盘 / 到店领取 / 快递");
        }
        if ("网盘".equals(deliveryType)) {
            if (!StringUtils.hasText(link)) {
                throw new BizException(BizCode.PARAM_ERROR, "交付方式为网盘时必须填写网盘链接");
            }
            String lower = link.trim().toLowerCase();
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                throw new BizException(BizCode.PARAM_ERROR, "网盘链接需以 http:// 或 https:// 开头");
            }
        }
        if ("快递".equals(deliveryType) && !StringUtils.hasText(expressNo)) {
            throw new BizException(BizCode.PARAM_ERROR, "交付方式为快递时必须填写快递单号");
        }
    }

    /** F-ORD-08 定金登记：不触发状态变化 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO registerDeposit(Long orderId, Integer depositStatus, java.math.BigDecimal amount, String remark) {
        BookingOrder order = require(orderId);
        java.math.BigDecimal value = amount == null ? java.math.BigDecimal.ZERO : amount;
        if (depositStatus != null && depositStatus != 0) {
            if (value.compareTo(java.math.BigDecimal.ZERO) <= 0) {
                throw new BizException(BizCode.PARAM_ERROR, "定金状态为已收或已退时必须填写金额");
            }
            if (order.getPkgPrice() != null && value.compareTo(order.getPkgPrice()) > 0) {
                throw new BizException(BizCode.PARAM_ERROR, "定金金额不能超过订单金额");
            }
        } else {
            value = java.math.BigDecimal.ZERO;
        }
        int rows = orderMapper.update(null, new UpdateWrapper<BookingOrder>()
                .eq("id", orderId)
                .set("deposit_status", depositStatus)
                .set("deposit_amount", value)
                .set("deposit_remark", SecurityUtil.clean(remark)));
        if (rows == 0) {
            throw new BizException(BizCode.NOT_FOUND, "订单不存在");
        }
        return toVO(orderMapper.selectById(orderId));
    }

    /** F-ORD-10 改期（P2）：占用新档期 + 释放旧档期，单事务 */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO reschedule(Long orderId, Long adminId, Long newSlotId, String remark) {
        BookingOrder order = require(orderId);
        int status = order.getStatus() == null ? 0 : order.getStatus();
        if (status != 10 && status != 20) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "只有待审核或已确认的订单可以改期");
        }
        if (order.getSlotId().equals(newSlotId)) {
            throw new BizException(BizCode.PARAM_ERROR, "新档期与当前档期相同");
        }
        ScheduleSlot newSlot = slotMapper.selectById(newSlotId);
        if (newSlot == null) {
            throw new BizException(BizCode.NOT_FOUND, "新档期不存在");
        }
        if (newSlot.getStatus() == null || newSlot.getStatus() != 0) {
            throw new BizException(BizCode.SLOT_OCCUPIED, "新档期不可预约");
        }
        if (newSlot.getShootDate().isBefore(configService.bookableFrom())
                || newSlot.getShootDate().isAfter(configService.bookableTo())) {
            throw new BizException(BizCode.SLOT_OUT_OF_RANGE, "新档期不在可预约范围内");
        }

        int rows = slotService.occupyOptimistic(newSlotId, newSlot.getVersion(), orderId);
        if (rows == 0) {
            throw new BizException(BizCode.SLOT_OCCUPIED, "新档期刚刚被占用，请重新选择");
        }

        ScheduleSlot oldSlot = slotMapper.selectById(order.getSlotId());
        if (oldSlot != null && orderId.equals(oldSlot.getOrderId())) {
            boolean notStarted = slotStart(oldSlot).isAfter(LocalDateTime.now());
            slotService.release(oldSlot.getId(), "订单 " + order.getOrderNo() + " 改期释放", notStarted);
        }

        com.photostudio.entity.Photographer newPhotographer = photographerMapper.selectById(newSlot.getPhotographerId());
        String photographerName = newPhotographer == null ? order.getPhotographerName() : newPhotographer.getName();
        int updated = orderMapper.update(null, new UpdateWrapper<BookingOrder>()
                .eq("id", orderId)
                .eq("status", status)
                .set("slot_id", newSlotId)
                .set("photographer_id", newSlot.getPhotographerId())
                .set("shoot_date", newSlot.getShootDate())
                .set("period", newSlot.getPeriod())
                .set("start_time", newSlot.getStartTime())
                .set("end_time", newSlot.getEndTime())
                .set("photographer_name", photographerName));
        if (updated == 0) {
            throw new BizException(BizCode.ORDER_STATUS_CHANGED, "订单状态已变化，请刷新后重试");
        }

        String cleanRemark = SecurityUtil.clean(remark);
        writeLog(orderId, status, status, EVENT_RESCHEDULE, adminId, "ADMIN",
                "改期至 " + newSlot.getShootDate() + " " + periodLabel(newSlot.getPeriod())
                        + (cleanRemark == null ? "" : "，" + cleanRemark));
        notificationService.send(order.getUserId(), "订单已改期",
                "订单 " + order.getOrderNo() + " 已改期至 " + newSlot.getShootDate() + " "
                        + periodLabel(newSlot.getPeriod()) + "。", orderId);
        return toVO(orderMapper.selectById(orderId));
    }

    // ------------------------------------------------------------ 查询

    public BookingOrder require(Long orderId) {
        BookingOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(BizCode.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    /** BR-ORD-01：访问他人订单返回 404，不暴露订单是否存在 */
    public BookingOrder requireOwn(Long orderId, Long userId) {
        BookingOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getId, orderId)
                .eq(BookingOrder::getUserId, userId));
        if (order == null) {
            throw new BizException(BizCode.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    public Page<OrderVO> pageByUser(Long userId, String tab, long page, long size) {
        LambdaQueryWrapper<BookingOrder> qw = new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getUserId, userId);
        applyTab(qw, tab);
        qw.orderByDesc(BookingOrder::getCreateTime);
        Page<BookingOrder> p = orderMapper.selectPage(new Page<>(page, size), qw);
        Page<OrderVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(toVOList(p.getRecords(), true));
        return result;
    }

    public Page<OrderVO> pageAdmin(String orderNo, String keyword, Integer status, Long photographerId,
                                   java.time.LocalDate from, java.time.LocalDate to, long page, long size) {
        LambdaQueryWrapper<BookingOrder> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(orderNo)) {
            qw.like(BookingOrder::getOrderNo, orderNo.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(BookingOrder::getContactName, kw).or().like(BookingOrder::getContactPhone, kw));
        }
        if (status != null) {
            qw.eq(BookingOrder::getStatus, status);
        }
        if (photographerId != null) {
            qw.eq(BookingOrder::getPhotographerId, photographerId);
        }
        if (from != null) {
            qw.ge(BookingOrder::getShootDate, from);
        }
        if (to != null) {
            qw.le(BookingOrder::getShootDate, to);
        }
        // BR-ORD-05：后台按拍摄日期升序
        qw.orderByAsc(BookingOrder::getShootDate).orderByAsc(BookingOrder::getStartTime);
        Page<BookingOrder> p = orderMapper.selectPage(new Page<>(page, size), qw);
        Page<OrderVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(toVOList(p.getRecords(), false));
        return result;
    }

    private void applyTab(LambdaQueryWrapper<BookingOrder> qw, String tab) {
        if (!StringUtils.hasText(tab) || "all".equals(tab)) {
            return;
        }
        switch (tab) {
            case "pending" -> qw.eq(BookingOrder::getStatus, 10);
            case "shoot" -> qw.eq(BookingOrder::getStatus, 20);
            case "select" -> qw.eq(BookingOrder::getStatus, 30);
            case "deliver" -> qw.eq(BookingOrder::getStatus, 40);
            case "review" -> qw.eq(BookingOrder::getStatus, 50);
            case "done" -> qw.eq(BookingOrder::getStatus, 60);
            case "closed" -> qw.in(BookingOrder::getStatus, List.of(90, 91));
            default -> {
                // 未知标签按全部处理
            }
        }
    }

    public OrderDetailVO detail(Long orderId, Long userId, boolean adminView) {
        BookingOrder order = adminView ? require(orderId) : requireOwn(orderId, userId);
        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrder(toVO(order, !adminView));

        List<OrderStatusLog> logs = logMapper.selectList(new LambdaQueryWrapper<OrderStatusLog>()
                .eq(OrderStatusLog::getOrderId, orderId)
                .orderByAsc(OrderStatusLog::getCreateTime)
                .orderByAsc(OrderStatusLog::getId));
        List<OrderLogVO> logVOs = new ArrayList<>();
        for (OrderStatusLog l : logs) {
            OrderLogVO lv = new OrderLogVO();
            lv.setId(l.getId());
            lv.setFromStatus(l.getFromStatus());
            lv.setFromLabel(l.getFromStatus() == null ? null : OrderStatus.labelOf(l.getFromStatus()));
            lv.setToStatus(l.getToStatus());
            lv.setToLabel(OrderStatus.labelOf(l.getToStatus()));
            lv.setEvent(l.getEvent());
            lv.setEventLabel(EVENT_LABEL.getOrDefault(l.getEvent(), l.getEvent()));
            lv.setOperatorRole(l.getOperatorRole());
            lv.setRemark(l.getRemark());
            lv.setCreateTime(l.getCreateTime());
            logVOs.add(lv);
        }
        vo.setLogs(logVOs);

        Review review = reviewMapper.selectOne(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, orderId));
        if (review != null) {
            vo.setReview(reviewConverter.toVO(review, order, !adminView));
        }

        vo.setAuditRemark(order.getAuditRemark());
        vo.setAuditTime(order.getAuditTime());
        if (order.getAuditBy() != null) {
            SysUser auditor = sysUserMapper.selectById(order.getAuditBy());
            if (auditor != null) {
                vo.setAuditByName(auditor.getNickname() == null ? auditor.getUsername() : auditor.getNickname());
            }
        }
        vo.setSelectedCount(order.getSelectedCount());
        vo.setExtraCount(order.getExtraCount());
        vo.setExtraFeeDesc(order.getExtraFeeDesc());
        // BR-ORD-04：交付信息仅订单所属客户与管理员可见，此处两者都已通过归属校验
        vo.setDeliveryLink(order.getDeliveryLink());
        vo.setDeliveryCode(order.getDeliveryCode());
        vo.setExpressCompany(order.getExpressCompany());
        vo.setExpressNo(order.getExpressNo());
        vo.setDeliveryRemark(order.getDeliveryRemark());
        vo.setDepositRemark(order.getDepositRemark());

        if (adminView) {
            CustomerProfile profile = profileMapper.selectById(order.getProfileId());
            if (profile != null) {
                vo.setCustomerStyleTags(profile.getStyleTags());
                vo.setCustomerSpecialNote(profile.getSpecialNote());
            }
            Long historyCount = orderMapper.selectCount(new LambdaQueryWrapper<BookingOrder>()
                    .eq(BookingOrder::getProfileId, order.getProfileId()));
            vo.setCustomerOrderCount(historyCount == null ? 0 : historyCount.intValue());

            List<CommunicationNote> notes = noteMapper.selectList(new LambdaQueryWrapper<CommunicationNote>()
                    .eq(CommunicationNote::getProfileId, order.getProfileId())
                    .orderByDesc(CommunicationNote::getCreateTime)
                    .last("LIMIT 5"));
            vo.setCustomerNotes(toNoteVOs(notes));
        }
        return vo;
    }

    public List<NoteVO> toNoteVOs(List<CommunicationNote> notes) {
        List<NoteVO> vos = new ArrayList<>();
        if (notes.isEmpty()) {
            return vos;
        }
        List<Long> orderIds = new ArrayList<>();
        List<Long> adminIds = new ArrayList<>();
        for (CommunicationNote n : notes) {
            if (n.getOrderId() != null) {
                orderIds.add(n.getOrderId());
            }
            if (n.getAdminId() != null) {
                adminIds.add(n.getAdminId());
            }
        }
        Map<Long, String> orderNoMap = new HashMap<>();
        if (!orderIds.isEmpty()) {
            for (BookingOrder o : orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                    .select(BookingOrder::getId, BookingOrder::getOrderNo)
                    .in(BookingOrder::getId, orderIds))) {
                orderNoMap.put(o.getId(), o.getOrderNo());
            }
        }
        Map<Long, String> adminNameMap = new HashMap<>();
        if (!adminIds.isEmpty()) {
            for (SysUser u : sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                    .select(SysUser::getId, SysUser::getUsername, SysUser::getNickname)
                    .in(SysUser::getId, adminIds))) {
                adminNameMap.put(u.getId(), u.getNickname() == null ? u.getUsername() : u.getNickname());
            }
        }
        for (CommunicationNote n : notes) {
            NoteVO vo = new NoteVO();
            vo.setId(n.getId());
            vo.setProfileId(n.getProfileId());
            vo.setOrderId(n.getOrderId());
            vo.setOrderNo(n.getOrderId() == null ? null : orderNoMap.get(n.getOrderId()));
            vo.setChannel(n.getChannel());
            vo.setChannelLabel(channelLabel(n.getChannel()));
            vo.setContent(n.getContent());
            vo.setAdminId(n.getAdminId());
            vo.setAdminName(n.getAdminId() == null ? null : adminNameMap.get(n.getAdminId()));
            vo.setCreateTime(n.getCreateTime());
            vos.add(vo);
        }
        return vos;
    }

    public static String channelLabel(Integer channel) {
        if (channel == null) {
            return "";
        }
        return switch (channel) {
            case 1 -> "电话";
            case 2 -> "微信";
            case 3 -> "到店";
            case 4 -> "其他";
            default -> "";
        };
    }

    public static String periodLabel(String period) {
        return "AM".equals(period) ? "上午" : "下午";
    }

    // ------------------------------------------------------------ VO

    public List<OrderVO> toVOList(List<BookingOrder> list) {
        return toVOList(list, false);
    }

    public List<OrderVO> toVOList(List<BookingOrder> list, boolean clientView) {
        List<OrderVO> vos = new ArrayList<>();
        if (list.isEmpty()) {
            return vos;
        }
        List<Long> ids = new ArrayList<>();
        for (BookingOrder o : list) {
            ids.add(o.getId());
        }
        Set<Long> reviewed = new HashSet<>();
        for (Map<String, Object> row : reviewMapper.selectMaps(new QueryWrapper<Review>()
                .select("order_id")
                .in("order_id", ids))) {
            reviewed.add(toLong(row.get("order_id")));
        }
        for (BookingOrder o : list) {
            vos.add(toVO(o, clientView, reviewed.contains(o.getId())));
        }
        return vos;
    }

    public OrderVO toVO(BookingOrder o) {
        return toVO(o, false);
    }

    public OrderVO toVO(BookingOrder o, boolean clientView) {
        boolean hasReview = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, o.getId())) > 0;
        return toVO(o, clientView, hasReview);
    }

    private OrderVO toVO(BookingOrder o, boolean clientView, boolean hasReview) {
        OrderVO vo = new OrderVO();
        vo.setId(o.getId());
        vo.setOrderNo(o.getOrderNo());
        vo.setUserId(o.getUserId());
        vo.setProfileId(o.getProfileId());
        vo.setPackageId(o.getPackageId());
        vo.setPkgName(o.getPkgName());
        vo.setPkgCategory(o.getPkgCategory());
        vo.setPkgPrice(o.getPkgPrice());
        vo.setPkgDeposit(o.getPkgDeposit());
        vo.setOutfitCount(o.getOutfitCount());
        vo.setRetouchCount(o.getRetouchCount());
        vo.setNegativeCount(o.getNegativeCount());
        vo.setSlotId(o.getSlotId());
        vo.setPhotographerId(o.getPhotographerId());
        vo.setPhotographerName(o.getPhotographerName());
        vo.setShootDate(o.getShootDate());
        vo.setPeriod(o.getPeriod());
        vo.setPeriodLabel(periodLabel(o.getPeriod()));
        vo.setStartTime(o.getStartTime());
        vo.setEndTime(o.getEndTime());
        vo.setContactName(o.getContactName());
        vo.setContactPhone(o.getContactPhone());
        vo.setPeopleCount(o.getPeopleCount());
        vo.setCustomerRemark(o.getCustomerRemark());
        vo.setStatus(o.getStatus());
        vo.setStatusLabel(OrderStatus.labelOf(o.getStatus() == null ? 0 : o.getStatus()));
        vo.setActions(actions(o, clientView));
        vo.setDepositStatus(o.getDepositStatus());
        vo.setDepositAmount(o.getDepositAmount());
        vo.setRejectReason(o.getRejectReason());
        vo.setCancelReason(o.getCancelReason());
        vo.setCancelByRole(o.getCancelByRole());
        vo.setCancelTime(o.getCancelTime());
        vo.setDeliveryType(o.getDeliveryType());
        vo.setDeliveryTime(o.getDeliveryTime());
        vo.setHasReview(hasReview);
        vo.setCreateTime(o.getCreateTime());
        vo.setUpdateTime(o.getUpdateTime());
        return vo;
    }

    /** BR-ORD-02：前端只显示当前状态允许的操作，后端仍会二次校验 */
    private List<String> actions(BookingOrder o, boolean clientView) {
        List<String> list = new ArrayList<>();
        int status = o.getStatus() == null ? 0 : o.getStatus();
        if (clientView) {
            if (status == 10) {
                list.add("cancel");
            } else if (status == 20) {
                long hours = Duration.between(LocalDateTime.now(), slotStart(o)).toHours();
                if (hours >= configService.cancelLimitHours()) {
                    list.add("cancel");
                }
            } else if (status == 50 && !hasReview(o)) {
                list.add("review");
            }
            return list;
        }
        switch (status) {
            case 10 -> {
                list.add("approve");
                list.add("reject");
                list.add("cancel");
                list.add("reschedule");
            }
            case 20 -> {
                list.add("shoot");
                list.add("cancel");
                list.add("reschedule");
            }
            case 30 -> list.add("select");
            case 40 -> list.add("deliver");
            default -> {
                // 终态无可执行操作
            }
        }
        if (status >= 10 && status <= 60) {
            list.add("deposit");
        }
        return list;
    }

    private boolean hasReview(BookingOrder o) {
        return reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderId, o.getId())) > 0;
    }

    private Long toLong(Object v) {
        if (v instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(String.valueOf(v));
    }

    /** 订单导出（F-ORD-11，P2）：CSV，Excel 可直接打开 */
    public String exportCsv(String orderNo, String keyword, Integer status, Long photographerId,
                            java.time.LocalDate from, java.time.LocalDate to) {
        Page<OrderVO> page = pageAdmin(orderNo, keyword, status, photographerId, from, to, 1, 50);
        StringBuilder sb = new StringBuilder();
        sb.append("订单号,状态,套餐,类型,价格,拍摄日期,时段,摄影师,联系人,联系电话,人数,定金状态,定金金额,下单时间\n");
        long current = 1;
        long totalPages = page.getPages();
        while (current <= totalPages) {
            Page<OrderVO> p = current == 1 ? page
                    : pageAdmin(orderNo, keyword, status, photographerId, from, to, current, 50);
            for (OrderVO o : p.getRecords()) {
                sb.append(csv(o.getOrderNo())).append(',')
                        .append(csv(o.getStatusLabel())).append(',')
                        .append(csv(o.getPkgName())).append(',')
                        .append(csv(o.getPkgCategory())).append(',')
                        .append(csv(o.getPkgPrice())).append(',')
                        .append(csv(o.getShootDate())).append(',')
                        .append(csv(o.getPeriodLabel())).append(',')
                        .append(csv(o.getPhotographerName())).append(',')
                        .append(csv(o.getContactName())).append(',')
                        .append(csv(o.getContactPhone())).append(',')
                        .append(csv(o.getPeopleCount())).append(',')
                        .append(csv(depositLabel(o.getDepositStatus()))).append(',')
                        .append(csv(o.getDepositAmount())).append(',')
                        .append(csv(o.getCreateTime())).append('\n');
            }
            current++;
        }
        return sb.toString();
    }

    private String depositLabel(Integer s) {
        if (s == null) {
            return "";
        }
        return switch (s) {
            case 0 -> "未收";
            case 1 -> "已收";
            case 2 -> "已退";
            default -> "";
        };
    }

    private String csv(Object v) {
        if (v == null) {
            return "";
        }
        return "\"" + String.valueOf(v).replace("\"", "\"\"") + "\"";
    }
}
