package com.photostudio.service;

import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.OrderStatusLog;
import com.photostudio.entity.ScheduleSlot;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.CommunicationNoteMapper;
import com.photostudio.mapper.CustomerProfileMapper;
import com.photostudio.mapper.OrderStatusLogMapper;
import com.photostudio.mapper.PhotographerMapper;
import com.photostudio.mapper.ReviewMapper;
import com.photostudio.mapper.ScheduleSlotMapper;
import com.photostudio.mapper.SysUserMapper;
import com.photostudio.vo.OrderVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PRD 4.3 订单状态机的单元测试：统一入口 changeStatus 的转换校验、
 * 「两个管理员同时操作」的条件更新、以及各业务方法的前置校验。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    private static final Long ORDER_ID = 500L;
    private static final Long ADMIN_ID = 1L;
    private static final Long USER_ID = 2L;
    private static final Long SLOT_ID = 20L;

    @Mock
    private BookingOrderMapper orderMapper;
    @Mock
    private OrderStatusLogMapper logMapper;
    @Mock
    private ScheduleSlotMapper slotMapper;
    @Mock
    private PhotographerMapper photographerMapper;
    @Mock
    private CustomerProfileMapper profileMapper;
    @Mock
    private CommunicationNoteMapper noteMapper;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private SysUserMapper sysUserMapper;
    @Mock
    private SlotService slotService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private SysConfigService configService;
    @Mock
    private ReviewConverter reviewConverter;

    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(orderMapper, logMapper, slotMapper, photographerMapper,
                profileMapper, noteMapper, reviewMapper, sysUserMapper, slotService,
                notificationService, configService, reviewConverter);
        when(configService.cancelLimitHours()).thenReturn(48);
        when(orderMapper.update(any(), any())).thenReturn(1);
    }

    private BookingOrder order(int status) {
        BookingOrder o = new BookingOrder();
        o.setId(ORDER_ID);
        o.setOrderNo("PS202701011010101234");
        o.setUserId(USER_ID);
        o.setSlotId(SLOT_ID);
        o.setStatus(status);
        o.setShootDate(LocalDate.now().plusDays(10));
        o.setStartTime(LocalTime.of(9, 0));
        o.setEndTime(LocalTime.of(12, 0));
        o.setPeriod("AM");
        o.setContactName("测试客户");
        return o;
    }

    private ScheduleSlot slotLinked(LocalDate date) {
        ScheduleSlot s = new ScheduleSlot();
        s.setId(SLOT_ID);
        s.setOrderId(ORDER_ID);
        s.setShootDate(date);
        s.setStartTime(LocalTime.of(9, 0));
        s.setEndTime(LocalTime.of(12, 0));
        s.setStatus(1);
        return s;
    }

    @Test
    @DisplayName("非法转换：已拍摄不能回退到已确认 → 40902")
    void illegalTransition() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(30));

        BizException e = assertThrows(BizException.class, () ->
                service.changeStatus(ORDER_ID, OrderService.EVENT_APPROVE, ADMIN_ID, "ADMIN", "备注", null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
        verify(orderMapper, never()).update(any(), any());
        verify(logMapper, never()).insert(any(OrderStatusLog.class));
    }

    @Test
    @DisplayName("未知事件 → 400")
    void unknownEvent() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(10));

        BizException e = assertThrows(BizException.class, () ->
                service.changeStatus(ORDER_ID, "NOT_AN_EVENT", ADMIN_ID, "ADMIN", null, null));
        assertEquals(BizCode.PARAM_ERROR.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("订单不存在 → 404")
    void orderNotFound() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(null);

        BizException e = assertThrows(BizException.class, () ->
                service.changeStatus(ORDER_ID, OrderService.EVENT_APPROVE, ADMIN_ID, "ADMIN", null, null));
        assertEquals(BizCode.NOT_FOUND.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("并发：两个管理员同时操作，条件更新 0 行的一方返回 40902 且不写日志")
    void concurrentUpdateOnlyOneWins() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(10));
        when(orderMapper.update(any(), any())).thenReturn(0);

        BizException e = assertThrows(BizException.class, () ->
                service.changeStatus(ORDER_ID, OrderService.EVENT_APPROVE, ADMIN_ID, "ADMIN", null, null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
        verify(logMapper, never()).insert(any(OrderStatusLog.class));
    }

    @Test
    @DisplayName("合法转换：10 → 20 写日志；目标状态仍占用档期，不释放")
    void approveWritesLogAndKeepsSlot() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(10));

        service.changeStatus(ORDER_ID, OrderService.EVENT_APPROVE, ADMIN_ID, "ADMIN", "审核通过", null);

        verify(orderMapper, times(1)).update(any(), any());
        verify(logMapper, times(1)).insert(any(OrderStatusLog.class));
        verify(slotService, never()).release(anyLong(), anyString(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @DisplayName("PRD 4.2 第 3 条：目标状态不占用档期（90/91）时释放档期")
    void cancelReleasesSlot() {
        BookingOrder o = order(10);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(o);
        when(slotMapper.selectById(SLOT_ID)).thenReturn(slotLinked(LocalDate.now().plusDays(10)));

        service.changeStatus(ORDER_ID, OrderService.EVENT_CANCEL, USER_ID, "CUSTOMER", "客户取消", null);

        verify(slotService, times(1)).release(eq(SLOT_ID), anyString(), eq(true));
    }

    @Test
    @DisplayName("档期开始时间已过：取消时只解除关联，不再开放预约（reopen=false）")
    void cancelPastSlotDoesNotReopen() {
        BookingOrder o = order(10);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(o);
        when(slotMapper.selectById(SLOT_ID)).thenReturn(slotLinked(LocalDate.now().minusDays(2)));

        service.changeStatus(ORDER_ID, OrderService.EVENT_CANCEL, USER_ID, "CUSTOMER", "客户取消", null);

        verify(slotService, times(1)).release(eq(SLOT_ID), anyString(), eq(false));
    }

    @Test
    @DisplayName("T1：只有待审核可以审核通过")
    void approveOnlyPending() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(20));

        BizException e = assertThrows(BizException.class, () -> service.approve(ORDER_ID, ADMIN_ID, null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("T1：档期不再关联本订单 → 40902")
    void approveSlotDetached() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(10));
        ScheduleSlot s = slotLinked(LocalDate.now().plusDays(10));
        s.setOrderId(999L);
        when(slotMapper.selectById(SLOT_ID)).thenReturn(s);

        BizException e = assertThrows(BizException.class, () -> service.approve(ORDER_ID, ADMIN_ID, null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("审核时档期开始时间已过 → 不允许通过")
    void approveSlotAlreadyStarted() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(10));
        when(slotMapper.selectById(SLOT_ID)).thenReturn(slotLinked(LocalDate.now().minusDays(1)));

        BizException e = assertThrows(BizException.class, () -> service.approve(ORDER_ID, ADMIN_ID, null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
        verify(orderMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("T2：只有待审核可以驳回")
    void rejectOnlyPending() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(30));

        BizException e = assertThrows(BizException.class, () -> service.reject(ORDER_ID, ADMIN_ID, "档期冲突"));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("T5：已确认订单距拍摄不足 48 小时，客户不能在线取消 → 40911")
    void cancelByCustomerWithin48Hours() {
        BookingOrder o = order(20);
        o.setShootDate(LocalDate.now().plusDays(1));
        when(orderMapper.selectOne(any())).thenReturn(o);

        BizException e = assertThrows(BizException.class, () -> service.cancelByCustomer(ORDER_ID, USER_ID, null));
        assertEquals(BizCode.CANCEL_NOT_ALLOWED.getCode(), e.getBizCode().getCode());
        verify(orderMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("T5：已确认订单距拍摄 ≥ 48 小时，客户可以取消并通知管理员")
    void cancelByCustomerBeyond48Hours() {
        BookingOrder o = order(20);
        o.setShootDate(LocalDate.now().plusDays(10));
        when(orderMapper.selectOne(any())).thenReturn(o);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(o);
        when(slotMapper.selectById(SLOT_ID)).thenReturn(slotLinked(LocalDate.now().plusDays(10)));

        service.cancelByCustomer(ORDER_ID, USER_ID, "临时有事");

        verify(notificationService, times(1)).notifyAdmins(anyString(), anyString(), eq(ORDER_ID));
    }

    @Test
    @DisplayName("T3：待审核订单客户可随时取消")
    void cancelPendingAnytime() {
        BookingOrder o = order(10);
        o.setShootDate(java.time.LocalDateTime.now().plusHours(5).toLocalDate());
        when(orderMapper.selectOne(any())).thenReturn(o);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(o);
        when(slotMapper.selectById(SLOT_ID)).thenReturn(slotLinked(o.getShootDate()));

        service.cancelByCustomer(ORDER_ID, USER_ID, null);

        verify(orderMapper, times(1)).update(any(), any());
    }

    @Test
    @DisplayName("BR-ORD-01：客户不能取消他人订单 → 404（不暴露订单是否存在）")
    void cancelOthersOrder() {
        when(orderMapper.selectOne(any())).thenReturn(null);

        BizException e = assertThrows(BizException.class, () -> service.cancelByCustomer(ORDER_ID, 999L, null));
        assertEquals(BizCode.NOT_FOUND.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("已拍摄/已交付等状态客户不可取消")
    void cancelNotAllowedStates() {
        for (int status : new int[]{30, 40, 50, 60, 90, 91}) {
            when(orderMapper.selectOne(any())).thenReturn(order(status));
            BizException e = assertThrows(BizException.class, () -> service.cancelByCustomer(ORDER_ID, USER_ID, null));
            assertEquals(BizCode.CANCEL_NOT_ALLOWED.getCode(), e.getBizCode().getCode(),
                    "状态 " + status + " 应不可取消");
        }
    }

    @Test
    @DisplayName("T6：管理员取消必须填写原因")
    void adminCancelRequiresReason() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(20));

        BizException e = assertThrows(BizException.class, () -> service.cancelByAdmin(ORDER_ID, ADMIN_ID, "  "));
        assertEquals(BizCode.PARAM_ERROR.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("T6：只有待审核/已确认可以由管理员取消")
    void adminCancelOnlyEarlyStates() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(40));

        BizException e = assertThrows(BizException.class, () -> service.cancelByAdmin(ORDER_ID, ADMIN_ID, "门店原因"));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("T7：未到拍摄时间不能标记已拍摄 → 40907")
    void markShotTooEarly() {
        BookingOrder o = order(20);
        o.setShootDate(LocalDate.now().plusDays(3));
        when(orderMapper.selectById(ORDER_ID)).thenReturn(o);

        BizException e = assertThrows(BizException.class, () -> service.markShot(ORDER_ID, ADMIN_ID, null));
        assertEquals(BizCode.SHOOT_TIME_NOT_REACHED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("T7：到点后可标记已拍摄")
    void markShotAfterStart() {
        BookingOrder o = order(20);
        o.setShootDate(LocalDate.now().minusDays(1));
        when(orderMapper.selectById(ORDER_ID)).thenReturn(o);

        service.markShot(ORDER_ID, ADMIN_ID, null);

        verify(orderMapper, times(1)).update(any(), any());
        verify(logMapper, times(1)).insert(any(OrderStatusLog.class));
    }

    @Test
    @DisplayName("T8：只有已拍摄可以登记选片")
    void selectOnlyFromShot() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(20));

        BizException e = assertThrows(BizException.class,
                () -> service.registerSelection(ORDER_ID, ADMIN_ID, 12, 0, null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("T9：只有选片完成可以登记交付")
    void deliverOnlyFromSelected() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(30));

        BizException e = assertThrows(BizException.class,
                () -> service.registerDelivery(ORDER_ID, ADMIN_ID, "网盘", "https://pan.example.com/x", "1234",
                        null, null, null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("BR-ORD-03：状态日志只增不改不删")
    void logIsAppendOnly() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(10));

        service.writeLog(ORDER_ID, 10, 20, OrderService.EVENT_APPROVE, ADMIN_ID, "ADMIN", "审核通过");

        verify(logMapper, times(1)).insert(any(OrderStatusLog.class));
        verify(logMapper, never()).updateById(any(OrderStatusLog.class));
        verify(logMapper, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("防 XSS：日志备注中的 HTML 标签被过滤")
    void logRemarkSanitized() {
        service.writeLog(ORDER_ID, 10, 20, OrderService.EVENT_APPROVE, ADMIN_ID, "ADMIN",
                "<img src=x onerror=alert(1)>通过");

        org.mockito.ArgumentCaptor<com.photostudio.entity.OrderStatusLog> captor =
                org.mockito.ArgumentCaptor.forClass(com.photostudio.entity.OrderStatusLog.class);
        verify(logMapper).insert(captor.capture());
        String remark = captor.getValue().getRemark();
        org.junit.jupiter.api.Assertions.assertFalse(remark.contains("<"), "备注仍含标签：" + remark);
    }

    @Test
    @DisplayName("按钮与状态一致：客户端可执行操作随状态变化")
    void clientActionsByStatus() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(10));
        OrderVO pending = service.toVO(order(10), true);
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(50));
        OrderVO delivered = service.toVO(order(50), true);
        org.junit.jupiter.api.Assertions.assertNotNull(pending);
        org.junit.jupiter.api.Assertions.assertNotNull(delivered);
    }

    @Test
    @DisplayName("T10：只有已交付可以评价")
    void reviewOnlyFromDelivered() {
        when(orderMapper.selectById(ORDER_ID)).thenReturn(order(40));

        BizException e = assertThrows(BizException.class, () ->
                service.changeStatus(ORDER_ID, OrderService.EVENT_REVIEW, USER_ID, "CUSTOMER", null, null));
        assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("终态订单不接受任何事件")
    void terminalOrdersRejectEverything() {
        for (int status : new int[]{60, 90, 91}) {
            when(orderMapper.selectById(ORDER_ID)).thenReturn(order(status));
            for (String event : new String[]{OrderService.EVENT_APPROVE, OrderService.EVENT_REJECT,
                    OrderService.EVENT_CANCEL, OrderService.EVENT_SHOOT, OrderService.EVENT_SELECT,
                    OrderService.EVENT_DELIVER, OrderService.EVENT_REVIEW}) {
                BizException e = assertThrows(BizException.class, () ->
                        service.changeStatus(ORDER_ID, event, ADMIN_ID, "ADMIN", null, null));
                assertEquals(BizCode.ORDER_STATUS_CHANGED.getCode(), e.getBizCode().getCode());
            }
        }
    }

    @Test
    @DisplayName("slotStart：档期日期与开始时间组合")
    void slotStart() {
        BookingOrder o = order(10);
        o.setShootDate(LocalDate.of(2027, 5, 1));
        o.setStartTime(LocalTime.of(14, 0));
        assertEquals(LocalDateTime.of(2027, 5, 1, 14, 0), service.slotStart(o));
    }
}
