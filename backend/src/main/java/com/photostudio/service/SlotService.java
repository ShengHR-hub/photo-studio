package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.common.SlotDisplayState;
import com.photostudio.dto.SlotBatchRequest;
import com.photostudio.dto.SlotCreateRequest;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.Photographer;
import com.photostudio.entity.ScheduleSlot;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.PhotographerMapper;
import com.photostudio.mapper.ScheduleSlotMapper;
import com.photostudio.util.SecurityUtil;
import com.photostudio.vo.BatchResultVO;
import com.photostudio.vo.SlotCalendarDayVO;
import com.photostudio.vo.SlotVO;
import com.photostudio.vo.SlotWeekVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 档期管理（PRD 4.2） */
@Service
public class SlotService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ScheduleSlotMapper slotMapper;
    private final PhotographerMapper photographerMapper;
    private final BookingOrderMapper orderMapper;
    private final SysConfigService configService;

    public SlotService(ScheduleSlotMapper slotMapper,
                       PhotographerMapper photographerMapper,
                       BookingOrderMapper orderMapper,
                       SysConfigService configService) {
        this.slotMapper = slotMapper;
        this.photographerMapper = photographerMapper;
        this.orderMapper = orderMapper;
        this.configService = configService;
    }

    // ------------------------------------------------------------ 查询

    /** 某天的档期明细（客户视角或管理端视角） */
    public List<SlotVO> listByDate(LocalDate date, Long photographerId, boolean clientView) {
        LambdaQueryWrapper<ScheduleSlot> qw = new LambdaQueryWrapper<ScheduleSlot>()
                .eq(ScheduleSlot::getShootDate, date);
        if (photographerId != null) {
            qw.eq(ScheduleSlot::getPhotographerId, photographerId);
        }
        qw.orderByAsc(ScheduleSlot::getPeriod).orderByAsc(ScheduleSlot::getPhotographerId);
        return toVOList(slotMapper.selectList(qw), clientView);
    }

    public Page<SlotVO> pageAdmin(LocalDate from, LocalDate to, Long photographerId, Integer status,
                                  long page, long size) {
        LambdaQueryWrapper<ScheduleSlot> qw = new LambdaQueryWrapper<>();
        if (from != null) {
            qw.ge(ScheduleSlot::getShootDate, from);
        }
        if (to != null) {
            qw.le(ScheduleSlot::getShootDate, to);
        }
        if (photographerId != null) {
            qw.eq(ScheduleSlot::getPhotographerId, photographerId);
        }
        if (status != null) {
            qw.eq(ScheduleSlot::getStatus, status);
        }
        qw.orderByAsc(ScheduleSlot::getShootDate)
                .orderByAsc(ScheduleSlot::getPeriod)
                .orderByAsc(ScheduleSlot::getPhotographerId);

        Page<ScheduleSlot> p = slotMapper.selectPage(new Page<>(page, size), qw);
        Page<SlotVO> result = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        result.setRecords(toVOList(p.getRecords(), false));
        return result;
    }

    /** 周视图（F-ADM-05） */
    public SlotWeekVO week(LocalDate from, LocalDate to, Long photographerId) {
        if (from == null) {
            from = LocalDate.now();
        }
        if (to == null || to.isBefore(from)) {
            to = from.plusDays(6);
        }
        if (ChronoUnit.DAYS.between(from, to) > 62) {
            throw new BizException(BizCode.PARAM_ERROR, "查询范围不能超过 63 天");
        }
        LambdaQueryWrapper<ScheduleSlot> qw = new LambdaQueryWrapper<ScheduleSlot>()
                .ge(ScheduleSlot::getShootDate, from)
                .le(ScheduleSlot::getShootDate, to);
        if (photographerId != null) {
            qw.eq(ScheduleSlot::getPhotographerId, photographerId);
        }
        qw.orderByAsc(ScheduleSlot::getShootDate)
                .orderByAsc(ScheduleSlot::getPhotographerId)
                .orderByAsc(ScheduleSlot::getPeriod);

        List<SlotVO> slots = toVOList(slotMapper.selectList(qw), false);
        SlotWeekVO vo = new SlotWeekVO();
        vo.setFrom(from);
        vo.setTo(to);
        vo.setSlots(slots);

        int available = 0;
        int pending = 0;
        int confirmed = 0;
        int closed = 0;
        for (SlotVO s : slots) {
            switch (s.getDisplayState()) {
                case "AVAILABLE" -> available++;
                case "PENDING" -> pending++;
                case "CONFIRMED" -> confirmed++;
                default -> closed++;
            }
        }
        vo.setAvailableCount(available);
        vo.setPendingCount(pending);
        vo.setConfirmedCount(confirmed);
        vo.setClosedCount(closed);
        return vo;
    }

    /**
     * 日期区间内每日空闲档期数（PRD 4.2 客户端月历的半天汇总规则）。
     * 该半天只要有一位摄影师「可预约」即显示「可预约·余 N」；否则若全部为「已关闭」显示「已关闭」；其余显示「已约满」。
     */
    public List<SlotCalendarDayVO> calendar(LocalDate from, LocalDate to, Long photographerId) {
        if (from == null) {
            from = configService.bookableFrom();
        }
        if (to == null || to.isBefore(from)) {
            to = from.plusDays(configService.bookableDays() - 1L);
        }
        if (ChronoUnit.DAYS.between(from, to) > 120) {
            throw new BizException(BizCode.PARAM_ERROR, "查询范围不能超过 120 天");
        }
        LocalDate bookableFrom = configService.bookableFrom();
        LocalDate bookableTo = configService.bookableTo();

        LambdaQueryWrapper<ScheduleSlot> qw = new LambdaQueryWrapper<ScheduleSlot>()
                .ge(ScheduleSlot::getShootDate, from)
                .le(ScheduleSlot::getShootDate, to);
        if (photographerId != null) {
            qw.eq(ScheduleSlot::getPhotographerId, photographerId);
        }
        List<SlotVO> slots = toVOList(slotMapper.selectList(qw), true);

        Map<String, int[]> agg = new HashMap<>();
        Map<String, Integer> closedTotal = new HashMap<>();
        for (SlotVO s : slots) {
            String key = s.getShootDate() + "|" + s.getPeriod();
            int[] counter = agg.computeIfAbsent(key, k -> new int[2]);
            if ("AVAILABLE".equals(s.getDisplayState())) {
                counter[0]++;
            }
            counter[1]++;
            if ("CLOSED".equals(s.getDisplayState())) {
                closedTotal.merge(key, 1, Integer::sum);
            }
        }

        List<SlotCalendarDayVO> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            SlotCalendarDayVO vo = new SlotCalendarDayVO();
            vo.setDate(d);
            vo.setWeekday(d.getDayOfWeek().getValue());
            fillHalfDay(vo, d, "AM", agg, closedTotal);
            fillHalfDay(vo, d, "PM", agg, closedTotal);
            vo.setBookable(!d.isBefore(bookableFrom) && !d.isAfter(bookableTo));
            days.add(vo);
        }
        return days;
    }

    private void fillHalfDay(SlotCalendarDayVO vo, LocalDate date, String period,
                             Map<String, int[]> agg, Map<String, Integer> closedTotal) {
        String key = date + "|" + period;
        int[] counter = agg.get(key);
        String state;
        int available = 0;
        if (counter == null || counter[1] == 0) {
            state = "CLOSED";
        } else if (counter[0] > 0) {
            state = "AVAILABLE";
            available = counter[0];
        } else if (closedTotal.getOrDefault(key, 0) >= counter[1]) {
            state = "CLOSED";
        } else {
            state = "FULL";
        }
        if ("AM".equals(period)) {
            vo.setAmState(state);
            vo.setAmAvailable(available);
        } else {
            vo.setPmState(state);
            vo.setPmAvailable(available);
        }
    }

    // ------------------------------------------------------------ 写操作

    @Transactional(rollbackFor = Exception.class)
    public Long create(SlotCreateRequest req) {
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new BizException(BizCode.PARAM_ERROR, "结束时间必须晚于开始时间");
        }
        Photographer photographer = photographerMapper.selectById(req.getPhotographerId());
        if (photographer == null) {
            throw new BizException(BizCode.NOT_FOUND, "摄影师不存在");
        }
        Long dup = slotMapper.selectCount(new LambdaQueryWrapper<ScheduleSlot>()
                .eq(ScheduleSlot::getShootDate, req.getShootDate())
                .eq(ScheduleSlot::getPeriod, req.getPeriod())
                .eq(ScheduleSlot::getPhotographerId, req.getPhotographerId()));
        if (dup != null && dup > 0) {
            throw new BizException(BizCode.SLOT_DUPLICATE, "该摄影师当天该时段已存在档期");
        }
        ScheduleSlot slot = new ScheduleSlot();
        slot.setShootDate(req.getShootDate());
        slot.setPeriod(req.getPeriod());
        slot.setStartTime(req.getStartTime());
        slot.setEndTime(req.getEndTime());
        slot.setPhotographerId(req.getPhotographerId());
        slot.setStatus(0);
        slot.setVersion(0);
        slot.setRemark(SecurityUtil.clean(req.getRemark()));
        slotMapper.insert(slot);
        return slot.getId();
    }

    /** F-ADM-04 批量生成：重复组合跳过而不是整体失败（BR-ADM-01） */
    @Transactional(rollbackFor = Exception.class)
    public BatchResultVO batch(SlotBatchRequest req) {
        LocalDate today = LocalDate.now();
        if (req.getStartDate().isBefore(today)) {
            throw new BizException(BizCode.PARAM_ERROR, "开始日期不能早于今天");
        }
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new BizException(BizCode.PARAM_ERROR, "结束日期不能早于开始日期");
        }
        long span = ChronoUnit.DAYS.between(req.getStartDate(), req.getEndDate()) + 1;
        if (span > 60) {
            throw new BizException(BizCode.PARAM_ERROR, "日期跨度不能超过 60 天");
        }
        Set<String> periods = new HashSet<>();
        for (String p : req.getPeriods()) {
            if (!"AM".equals(p) && !"PM".equals(p)) {
                throw new BizException(BizCode.PARAM_ERROR, "时段只能是 AM 或 PM");
            }
            periods.add(p);
        }
        List<Long> photographerIds = req.getPhotographerIds();
        int total = (int) span * periods.size() * photographerIds.size();
        if (total > 1000) {
            throw new BizException(BizCode.PARAM_ERROR, "单次最多生成 1000 条，请缩小范围");
        }

        List<Photographer> photographers = photographerMapper.selectList(
                new LambdaQueryWrapper<Photographer>().in(Photographer::getId, photographerIds));
        if (photographers.size() != photographerIds.size()) {
            throw new BizException(BizCode.NOT_FOUND, "存在不存在的摄影师");
        }
        for (Photographer p : photographers) {
            if (p.getStatus() == null || p.getStatus() != 1) {
                throw new BizException(BizCode.PARAM_ERROR, "只能为启用状态的摄影师生成档期：" + p.getName());
            }
        }

        Set<Integer> exclude = new HashSet<>();
        if (req.getExcludeWeekdays() != null) {
            exclude.addAll(req.getExcludeWeekdays());
        }

        LocalTime amStart = req.getAmStart() != null ? req.getAmStart()
                : configService.getTime(SysConfigService.KEY_SLOT_AM_START, LocalTime.of(9, 0));
        LocalTime amEnd = req.getAmEnd() != null ? req.getAmEnd()
                : configService.getTime(SysConfigService.KEY_SLOT_AM_END, LocalTime.of(12, 0));
        LocalTime pmStart = req.getPmStart() != null ? req.getPmStart()
                : configService.getTime(SysConfigService.KEY_SLOT_PM_START, LocalTime.of(14, 0));
        LocalTime pmEnd = req.getPmEnd() != null ? req.getPmEnd()
                : configService.getTime(SysConfigService.KEY_SLOT_PM_END, LocalTime.of(17, 30));
        if (!amEnd.isAfter(amStart) || !pmEnd.isAfter(pmStart)) {
            throw new BizException(BizCode.PARAM_ERROR, "结束时间必须晚于开始时间");
        }

        Set<String> existing = new HashSet<>();
        List<ScheduleSlot> current = slotMapper.selectList(new LambdaQueryWrapper<ScheduleSlot>()
                .ge(ScheduleSlot::getShootDate, req.getStartDate())
                .le(ScheduleSlot::getShootDate, req.getEndDate())
                .in(ScheduleSlot::getPhotographerId, photographerIds));
        for (ScheduleSlot s : current) {
            existing.add(s.getShootDate() + "|" + s.getPeriod() + "|" + s.getPhotographerId());
        }

        int created = 0;
        int skipped = 0;
        for (LocalDate d = req.getStartDate(); !d.isAfter(req.getEndDate()); d = d.plusDays(1)) {
            if (exclude.contains(d.getDayOfWeek().getValue())) {
                continue;
            }
            for (String period : periods) {
                for (Long pid : photographerIds) {
                    String key = d + "|" + period + "|" + pid;
                    if (existing.contains(key)) {
                        skipped++;
                        continue;
                    }
                    ScheduleSlot slot = new ScheduleSlot();
                    slot.setShootDate(d);
                    slot.setPeriod(period);
                    slot.setPhotographerId(pid);
                    slot.setStatus(0);
                    slot.setVersion(0);
                    if ("AM".equals(period)) {
                        slot.setStartTime(amStart);
                        slot.setEndTime(amEnd);
                    } else {
                        slot.setStartTime(pmStart);
                        slot.setEndTime(pmEnd);
                    }
                    slotMapper.insert(slot);
                    existing.add(key);
                    created++;
                }
            }
        }

        BatchResultVO vo = new BatchResultVO();
        vo.setCreated(created);
        vo.setSkipped(skipped);
        return vo;
    }

    /** F-ADM-06 关闭 / 重新开放（BR-ADM-02） */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status, String remark) {
        ScheduleSlot slot = slotMapper.selectById(id);
        if (slot == null) {
            throw new BizException(BizCode.NOT_FOUND, "档期不存在");
        }
        if (status == 2) {
            if (slot.getStatus() != null && slot.getStatus() == 1) {
                throw new BizException(BizCode.SLOT_BOOKED, "档期已被预约，不能关闭，请先处理关联订单");
            }
            if (!org.springframework.util.StringUtils.hasText(remark)) {
                throw new BizException(BizCode.PARAM_ERROR, "请选择或填写关闭原因");
            }
        }
        if (status == 0 && slot.getStatus() != null && slot.getStatus() == 1) {
            throw new BizException(BizCode.SLOT_BOOKED, "档期已被预约，不能重新开放");
        }
        slot.setStatus(status);
        slot.setRemark(status == 2 ? SecurityUtil.clean(remark) : null);
        slotMapper.updateById(slot);
    }

    /** 仅从未关联过订单的空闲档期允许物理删除（PRD 4.2 第 4 条） */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ScheduleSlot slot = slotMapper.selectById(id);
        if (slot == null) {
            throw new BizException(BizCode.NOT_FOUND, "档期不存在");
        }
        if (slot.getStatus() != null && slot.getStatus() == 1) {
            throw new BizException(BizCode.SLOT_BOOKED, "档期已被预约，不能删除");
        }
        Long orders = orderMapper.selectCount(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getSlotId, id));
        if (orders != null && orders > 0) {
            throw new BizException(BizCode.SLOT_BOOKED, "该档期有历史订单，只能关闭不能删除");
        }
        slotMapper.deleteById(id);
    }

    // ------------------------------------------------------------ 导出

    public String exportCsv(LocalDate from, LocalDate to, Long photographerId) {
        LambdaQueryWrapper<ScheduleSlot> qw = new LambdaQueryWrapper<>();
        if (from != null) {
            qw.ge(ScheduleSlot::getShootDate, from);
        }
        if (to != null) {
            qw.le(ScheduleSlot::getShootDate, to);
        }
        if (photographerId != null) {
            qw.eq(ScheduleSlot::getPhotographerId, photographerId);
        }
        qw.orderByAsc(ScheduleSlot::getShootDate)
                .orderByAsc(ScheduleSlot::getPhotographerId)
                .orderByAsc(ScheduleSlot::getPeriod);

        List<SlotVO> slots = toVOList(slotMapper.selectList(qw), false);
        StringBuilder sb = new StringBuilder();
        sb.append("拍摄日期,星期,时段,时间,摄影师,显示状态,关联订单,客户,套餐,备注\n");
        for (SlotVO s : slots) {
            sb.append(csv(s.getShootDate())).append(',')
                    .append(csv(weekdayName(s.getShootDate().getDayOfWeek()))).append(',')
                    .append(csv(s.getPeriodLabel())).append(',')
                    .append(csv(s.getStartTime().format(TIME_FMT) + "-" + s.getEndTime().format(TIME_FMT))).append(',')
                    .append(csv(s.getPhotographerName())).append(',')
                    .append(csv(s.getDisplayLabel())).append(',')
                    .append(csv(s.getOrderNo())).append(',')
                    .append(csv(s.getCustomerName())).append(',')
                    .append(csv(s.getPkgName())).append(',')
                    .append(csv(s.getRemark())).append('\n');
        }
        return sb.toString();
    }

    private String csv(Object v) {
        if (v == null) {
            return "";
        }
        String s = String.valueOf(v).replace("\"", "\"\"");
        return "\"" + s + "\"";
    }

    private String weekdayName(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> "周一";
            case TUESDAY -> "周二";
            case WEDNESDAY -> "周三";
            case THURSDAY -> "周四";
            case FRIDAY -> "周五";
            case SATURDAY -> "周六";
            case SUNDAY -> "周日";
        };
    }

    // ------------------------------------------------------------ 内部

    public List<SlotVO> toVOList(List<ScheduleSlot> slots, boolean clientView) {
        if (slots.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, Photographer> photographerMap = new HashMap<>();
        for (Photographer p : photographerMapper.selectList(null)) {
            photographerMap.put(p.getId(), p);
        }
        List<Long> orderIds = new ArrayList<>();
        for (ScheduleSlot s : slots) {
            if (s.getOrderId() != null) {
                orderIds.add(s.getOrderId());
            }
        }
        Map<Long, BookingOrder> orderMap = new HashMap<>();
        if (!orderIds.isEmpty()) {
            for (BookingOrder o : orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                    .in(BookingOrder::getId, orderIds))) {
                orderMap.put(o.getId(), o);
            }
        }

        LocalDate bookableFrom = configService.bookableFrom();
        LocalDate bookableTo = configService.bookableTo();

        List<SlotVO> vos = new ArrayList<>();
        for (ScheduleSlot s : slots) {
            SlotVO vo = new SlotVO();
            vo.setId(s.getId());
            vo.setShootDate(s.getShootDate());
            vo.setPeriod(s.getPeriod());
            vo.setPeriodLabel("AM".equals(s.getPeriod()) ? "上午" : "下午");
            vo.setStartTime(s.getStartTime());
            vo.setEndTime(s.getEndTime());
            vo.setPhotographerId(s.getPhotographerId());
            Photographer p = photographerMap.get(s.getPhotographerId());
            if (p != null) {
                vo.setPhotographerName(p.getName());
                vo.setPhotographerAvatar(p.getAvatar());
                vo.setPhotographerTitle(p.getTitle());
            }
            vo.setStatus(s.getStatus());
            vo.setVersion(s.getVersion());
            vo.setRemark(s.getRemark());

            BookingOrder order = s.getOrderId() == null ? null : orderMap.get(s.getOrderId());
            if (order != null && !clientView) {
                vo.setOrderId(order.getId());
                vo.setOrderStatus(order.getStatus());
            }
            SlotDisplayState state = SlotDisplayState.of(
                    s.getStatus() == null ? 0 : s.getStatus(),
                    order == null ? null : order.getStatus(),
                    s.getShootDate(), bookableFrom, bookableTo, clientView);
            vo.setDisplayState(state.name());
            vo.setDisplayLabel(state.getLabel());

            if (!clientView && order != null) {
                vo.setOrderNo(order.getOrderNo());
                vo.setCustomerName(order.getContactName());
                vo.setCustomerPhone(order.getContactPhone());
                vo.setPkgName(order.getPkgName());
            }
            vos.add(vo);
        }
        return vos;
    }

    /** 供预约提交使用：按 id 读取档期原始行 */
    public ScheduleSlot getRaw(Long id) {
        return slotMapper.selectById(id);
    }

    /** 预约提交的条件更新：只有「空闲 + 版本号一致」才占用成功（PRD 4.2 第 2 条） */
    public int occupyOptimistic(Long slotId, int version, Long orderId) {
        return slotMapper.update(null, new UpdateWrapper<ScheduleSlot>()
                .eq("id", slotId)
                .eq("status", 0)
                .eq("version", version)
                .set("status", 1)
                .set("order_id", orderId)
                .setSql("version = version + 1"));
    }

    /** 释放档期（取消 / 驳回），开始时间已过则只解除关联 */
    public void release(Long slotId, String remark, boolean reopen) {
        UpdateWrapper<ScheduleSlot> uw = new UpdateWrapper<ScheduleSlot>()
                .eq("id", slotId)
                .set("order_id", null)
                .set("remark", remark)
                .setSql("version = version + 1");
        if (reopen) {
            uw.set("status", 0);
        } else {
            uw.set("status", 2);
        }
        slotMapper.update(null, uw);
    }
}
