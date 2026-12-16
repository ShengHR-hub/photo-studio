package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.config.AppProperties;
import com.photostudio.dto.BookingCreateRequest;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.CustomerProfile;
import com.photostudio.entity.PackageCategory;
import com.photostudio.entity.PhotoPackage;
import com.photostudio.entity.Photographer;
import com.photostudio.entity.ScheduleSlot;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.CustomerProfileMapper;
import com.photostudio.mapper.PackageCategoryMapper;
import com.photostudio.mapper.PhotoPackageMapper;
import com.photostudio.mapper.PhotographerMapper;
import com.photostudio.mapper.ScheduleSlotMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.OrderVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 预约提交（PRD 4.2 第 2 条）。
 * 同一个事务里：校验 → 插入订单 → 条件更新占用档期 → 写日志 → 补全档案。
 * 条件更新受影响行数为 0 时抛 40901 并整体回滚，因此不会出现
 * 「订单已生成但档期未占用」或「档期已占用但无订单」。
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final BookingOrderMapper orderMapper;
    private final ScheduleSlotMapper slotMapper;
    private final PhotoPackageMapper packageMapper;
    private final PackageCategoryMapper categoryMapper;
    private final PhotographerMapper photographerMapper;
    private final CustomerProfileMapper profileMapper;
    private final OrderService orderService;
    private final SlotService slotService;
    private final SysConfigService configService;
    private final NotificationService notificationService;
    private final AppProperties properties;

    public BookingService(BookingOrderMapper orderMapper,
                          ScheduleSlotMapper slotMapper,
                          PhotoPackageMapper packageMapper,
                          PackageCategoryMapper categoryMapper,
                          PhotographerMapper photographerMapper,
                          CustomerProfileMapper profileMapper,
                          OrderService orderService,
                          SlotService slotService,
                          SysConfigService configService,
                          NotificationService notificationService,
                          AppProperties properties) {
        this.orderMapper = orderMapper;
        this.slotMapper = slotMapper;
        this.packageMapper = packageMapper;
        this.categoryMapper = categoryMapper;
        this.photographerMapper = photographerMapper;
        this.profileMapper = profileMapper;
        this.orderService = orderService;
        this.slotService = slotService;
        this.configService = configService;
        this.notificationService = notificationService;
        this.properties = properties;
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderVO submit(Long userId, BookingCreateRequest req) {
        // 1. 套餐必须上架（BR-PKG-02）
        PhotoPackage pkg = packageMapper.selectById(req.getPackageId());
        if (pkg == null) {
            throw new BizException(BizCode.NOT_FOUND, "套餐不存在");
        }
        if (pkg.getStatus() == null || pkg.getStatus() != 1) {
            throw new BizException(BizCode.PACKAGE_OFF_SHELF, "该套餐已下架，请返回套餐列表重新选择");
        }
        if (req.getPeopleCount() != null && pkg.getMaxPeople() != null
                && req.getPeopleCount() > pkg.getMaxPeople()) {
            throw new BizException(BizCode.PARAM_ERROR, "该套餐最多可拍摄 " + pkg.getMaxPeople() + " 人");
        }

        // 2. 有效订单数上限（BR-BK-04 / Q7）
        Long active = orderMapper.selectCount(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getUserId, userId)
                .in(BookingOrder::getStatus, List.of(10, 20)));
        int limit = configService.maxActiveOrders();
        if (active != null && active >= limit) {
            throw new BizException(BizCode.ACTIVE_ORDER_LIMIT,
                    "您已有 " + active + " 个进行中的预约，最多同时持有 " + limit + " 个");
        }

        // 3. 读取档期（乐观锁读普通快照，悲观锁读 FOR UPDATE）
        boolean forUpdate = properties.getBooking().useForUpdate();
        ScheduleSlot slot = forUpdate ? slotMapper.selectForUpdate(req.getSlotId())
                : slotMapper.selectById(req.getSlotId());
        if (slot == null) {
            throw new BizException(BizCode.NOT_FOUND, "档期不存在");
        }
        if (slot.getStatus() == null || slot.getStatus() != 0) {
            throw new BizException(BizCode.SLOT_OCCUPIED, "该时段刚刚被预约，请重新选择");
        }
        if (slot.getShootDate().isBefore(configService.bookableFrom())
                || slot.getShootDate().isAfter(configService.bookableTo())) {
            throw new BizException(BizCode.SLOT_OUT_OF_RANGE, "该时段已不可预约，请刷新后重新选择");
        }

        // 4. 客户档案（BR-CP-01 注册时已建档，这里兜底）
        CustomerProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<CustomerProfile>()
                .eq(CustomerProfile::getUserId, userId));
        if (profile == null) {
            profile = new CustomerProfile();
            profile.setUserId(userId);
            profile.setName(SecurityUtil.clean(req.getContactName()));
            profile.setPhone(req.getContactPhone());
            profile.setGender(0);
            profile.setSource(1);
            profileMapper.insert(profile);
        } else if (!req.getContactPhone().equals(profile.getPhone())
                && !req.getContactName().equals(profile.getName())) {
            // 预约时补全档案缺失信息（不覆盖已有联系方式）
            if (profile.getName() == null || profile.getName().isEmpty()) {
                profile.setName(SecurityUtil.clean(req.getContactName()));
                profileMapper.updateById(profile);
            }
        }

        // 5. 插入订单（含套餐与档期快照，BR-BK-03）
        BookingOrder order = new BookingOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setProfileId(profile.getId());
        order.setPackageId(pkg.getId());
        order.setPkgName(pkg.getName());
        PackageCategory category = categoryMapper.selectById(pkg.getCategoryId());
        order.setPkgCategory(category == null ? null : category.getName());
        order.setPkgPrice(pkg.getPrice());
        order.setPkgDeposit(pkg.getDeposit());
        order.setOutfitCount(pkg.getOutfitCount());
        order.setRetouchCount(pkg.getRetouchCount());
        order.setNegativeCount(pkg.getNegativeCount());
        order.setSlotId(slot.getId());
        order.setPhotographerId(slot.getPhotographerId());
        order.setShootDate(slot.getShootDate());
        order.setPeriod(slot.getPeriod());
        order.setStartTime(slot.getStartTime());
        order.setEndTime(slot.getEndTime());
        Photographer photographer = photographerMapper.selectById(slot.getPhotographerId());
        order.setPhotographerName(photographer == null ? null : photographer.getName());
        order.setContactName(SecurityUtil.clean(req.getContactName()));
        order.setContactPhone(req.getContactPhone());
        order.setPeopleCount(req.getPeopleCount());
        order.setCustomerRemark(SecurityUtil.clean(req.getCustomerRemark()));
        order.setStatus(10);
        order.setDepositStatus(0);
        order.setDepositAmount(java.math.BigDecimal.ZERO);
        orderMapper.insert(order);

        // 6. 条件更新占用档期（PRD 4.2 第 2、3 条）
        int rows = forUpdate
                ? slotMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<ScheduleSlot>()
                        .eq("id", slot.getId())
                        .eq("status", 0)
                        .set("status", 1)
                        .set("order_id", order.getId())
                        .setSql("version = version + 1"))
                : slotService.occupyOptimistic(slot.getId(), slot.getVersion(), order.getId());
        if (rows == 0) {
            throw new BizException(BizCode.SLOT_OCCUPIED, "该时段刚刚被预约，请重新选择");
        }

        // 7. 日志
        orderService.writeLog(order.getId(), null, 10, OrderService.EVENT_SUBMIT, userId, "CUSTOMER",
                "提交预约：" + pkg.getName() + "，" + slot.getShootDate() + " "
                        + OrderService.periodLabel(slot.getPeriod()));

        notificationService.send(userId, "预约已提交",
                "订单 " + order.getOrderNo() + " 已提交，工作室将尽快审核，结果会通过站内消息通知您。",
                order.getId());

        log.info("预约提交成功 orderNo={} userId={} slotId={} lockMode={}",
                order.getOrderNo(), userId, slot.getId(), properties.getBooking().getLockMode());
        return orderService.toVO(orderMapper.selectById(order.getId()), true);
    }

    /** BR-BK-07：PS + yyyyMMddHHmmss + 4 位随机数，数据库唯一索引兜底 */
    private String generateOrderNo() {
        for (int i = 0; i < 5; i++) {
            String no = "PS" + LocalDateTime.now().format(NO_FMT) + SecurityUtil.randomDigits(4);
            Long dup = orderMapper.selectCount(new LambdaQueryWrapper<BookingOrder>()
                    .eq(BookingOrder::getOrderNo, no));
            if (dup == null || dup == 0) {
                return no;
            }
        }
        return "PS" + LocalDateTime.now().format(NO_FMT) + SecurityUtil.randomDigits(6);
    }
}
