package com.photostudio.service;

import com.photostudio.common.BizCode;
import com.photostudio.common.BizException;
import com.photostudio.config.AppProperties;
import com.photostudio.dto.BookingCreateRequest;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.CustomerProfile;
import com.photostudio.entity.PhotoPackage;
import com.photostudio.entity.Photographer;
import com.photostudio.entity.ScheduleSlot;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.CustomerProfileMapper;
import com.photostudio.mapper.PackageCategoryMapper;
import com.photostudio.mapper.PhotoPackageMapper;
import com.photostudio.mapper.PhotographerMapper;
import com.photostudio.mapper.ScheduleSlotMapper;
import com.photostudio.vo.OrderVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PRD 4.2 第 2 条「档期占用（并发控制）」与 5.3 节业务规则的单元测试。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingServiceTest {

    private static final Long USER_ID = 100L;
    private static final Long PKG_ID = 1L;
    private static final Long SLOT_ID = 20L;

    @Mock
    private BookingOrderMapper orderMapper;
    @Mock
    private ScheduleSlotMapper slotMapper;
    @Mock
    private PhotoPackageMapper packageMapper;
    @Mock
    private PackageCategoryMapper categoryMapper;
    @Mock
    private PhotographerMapper photographerMapper;
    @Mock
    private CustomerProfileMapper profileMapper;
    @Mock
    private OrderService orderService;
    @Mock
    private SlotService slotService;
    @Mock
    private SysConfigService configService;
    @Mock
    private NotificationService notificationService;

    private AppProperties properties;
    private BookingService service;

    private final LocalDate bookableFrom = LocalDate.now().plusDays(1);
    private final LocalDate bookableTo = LocalDate.now().plusDays(30);

    @BeforeEach
    void setUp() {
        properties = new AppProperties();
        properties.getJwt().setSecret("0123456789abcdef0123456789abcdef0123456789");
        service = new BookingService(orderMapper, slotMapper, packageMapper, categoryMapper,
                photographerMapper, profileMapper, orderService, slotService, configService,
                notificationService, properties);

        when(configService.maxActiveOrders()).thenReturn(3);
        when(configService.bookableFrom()).thenReturn(bookableFrom);
        when(configService.bookableTo()).thenReturn(bookableTo);
        when(orderMapper.selectCount(any())).thenReturn(0L);
    }

    private BookingCreateRequest request() {
        BookingCreateRequest r = new BookingCreateRequest();
        r.setPackageId(PKG_ID);
        r.setSlotId(SLOT_ID);
        r.setContactName("测试客户");
        r.setContactPhone("13800000001");
        r.setPeopleCount(1);
        r.setAgreeNotice(true);
        return r;
    }

    private PhotoPackage onShelfPackage() {
        PhotoPackage p = new PhotoPackage();
        p.setId(PKG_ID);
        p.setCategoryId(3L);
        p.setName("清风个人写真");
        p.setPrice(new BigDecimal("399.00"));
        p.setDeposit(new BigDecimal("100.00"));
        p.setOutfitCount(2);
        p.setRetouchCount(12);
        p.setNegativeCount(30);
        p.setMaxPeople(3);
        p.setStatus(1);
        return p;
    }

    private ScheduleSlot freeSlot() {
        ScheduleSlot s = new ScheduleSlot();
        s.setId(SLOT_ID);
        s.setShootDate(bookableFrom.plusDays(3));
        s.setPeriod("AM");
        s.setStartTime(LocalTime.of(9, 0));
        s.setEndTime(LocalTime.of(12, 0));
        s.setPhotographerId(7L);
        s.setStatus(0);
        s.setVersion(4);
        return s;
    }

    @Test
    @DisplayName("套餐不存在 → 404")
    void packageNotFound() {
        when(packageMapper.selectById(PKG_ID)).thenReturn(null);
        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, request()));
        assertEquals(BizCode.NOT_FOUND.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("BR-PKG-02：套餐已下架 → 40903")
    void packageOffShelf() {
        PhotoPackage p = onShelfPackage();
        p.setStatus(0);
        when(packageMapper.selectById(PKG_ID)).thenReturn(p);

        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, request()));
        assertEquals(BizCode.PACKAGE_OFF_SHELF.getCode(), e.getBizCode().getCode());
        verify(slotMapper, never()).selectById(anyLong());
    }

    @Test
    @DisplayName("拍摄人数超过套餐适用人数 → 400")
    void peopleExceedsLimit() {
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        BookingCreateRequest r = request();
        r.setPeopleCount(8);

        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, r));
        assertEquals(BizCode.PARAM_ERROR.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("BR-BK-04 / Q7：有效订单数达到上限 → 40905")
    void activeOrderLimit() {
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(orderMapper.selectCount(any())).thenReturn(3L);

        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, request()));
        assertEquals(BizCode.ACTIVE_ORDER_LIMIT.getCode(), e.getBizCode().getCode());
        verify(slotMapper, never()).selectById(anyLong());
    }

    @Test
    @DisplayName("档期不存在 → 404")
    void slotNotFound() {
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(slotMapper.selectById(SLOT_ID)).thenReturn(null);

        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, request()));
        assertEquals(BizCode.NOT_FOUND.getCode(), e.getBizCode().getCode());
    }

    @Test
    @DisplayName("档期已被占用 → 40901，且不插入订单")
    void slotAlreadyOccupied() {
        ScheduleSlot s = freeSlot();
        s.setStatus(1);
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(slotMapper.selectById(SLOT_ID)).thenReturn(s);

        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, request()));
        assertEquals(BizCode.SLOT_OCCUPIED.getCode(), e.getBizCode().getCode());
        verify(orderMapper, never()).insert(any(BookingOrder.class));
    }

    @Test
    @DisplayName("BR-BK-01：档期不在可预约窗口（已过期/超出 30 天）→ 40904")
    void slotOutOfWindow() {
        ScheduleSlot s = freeSlot();
        s.setShootDate(LocalDate.now().minusDays(1));
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(slotMapper.selectById(SLOT_ID)).thenReturn(s);

        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, request()));
        assertEquals(BizCode.SLOT_OUT_OF_RANGE.getCode(), e.getBizCode().getCode());
        verify(orderMapper, never()).insert(any(BookingOrder.class));
    }

    @Test
    @DisplayName("PRD 4.2 第 3 条：条件更新受影响行数为 0 → 40901，整体回滚")
    void conditionalUpdateZeroRows() {
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(slotMapper.selectById(SLOT_ID)).thenReturn(freeSlot());
        when(profileMapper.selectOne(any())).thenReturn(profile());
        when(photographerMapper.selectById(7L)).thenReturn(new Photographer());
        when(slotService.occupyOptimistic(eq(SLOT_ID), eq(4), any())).thenReturn(0);

        BizException e = assertThrows(BizException.class, () -> service.submit(USER_ID, request()));
        assertEquals(BizCode.SLOT_OCCUPIED.getCode(), e.getBizCode().getCode());
        verify(orderService, never()).writeLog(anyLong(), any(), any(Integer.class), any(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("正常提交：插入订单 + 条件更新占用档期 + 写日志 + 通知")
    void submitSuccess() {
        PhotoPackage pkg = onShelfPackage();
        ScheduleSlot slot = freeSlot();
        when(packageMapper.selectById(PKG_ID)).thenReturn(pkg);
        when(slotMapper.selectById(SLOT_ID)).thenReturn(slot);
        when(profileMapper.selectOne(any())).thenReturn(profile());
        when(photographerMapper.selectById(7L)).thenReturn(new Photographer());
        when(slotService.occupyOptimistic(eq(SLOT_ID), eq(4), any())).thenReturn(1);
        when(orderMapper.selectById(any())).thenAnswer(inv -> {
            BookingOrder o = new BookingOrder();
            o.setId(500L);
            o.setOrderNo("PS202701011010101234");
            o.setStatus(10);
            return o;
        });
        OrderVO vo = new OrderVO();
        when(orderService.toVO(any(), eq(true))).thenReturn(vo);

        OrderVO result = service.submit(USER_ID, request());

        assertEquals(vo, result);
        verify(orderMapper, times(1)).insert(any(BookingOrder.class));
        verify(slotService, times(1)).occupyOptimistic(eq(SLOT_ID), eq(4), any());
        verify(orderService, times(1)).writeLog(any(), any(), eq(Integer.valueOf(10)), eq(OrderService.EVENT_SUBMIT),
                eq(USER_ID), eq("CUSTOMER"), any());
        verify(notificationService, times(1)).send(eq(USER_ID), any(), any(), any());
    }

    @Test
    @DisplayName("BR-BK-07：订单号形如 PS + yyyyMMddHHmmss + 4 位随机数")
    void orderNoFormat() {
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(slotMapper.selectById(SLOT_ID)).thenReturn(freeSlot());
        when(profileMapper.selectOne(any())).thenReturn(profile());
        when(photographerMapper.selectById(7L)).thenReturn(new Photographer());
        when(slotService.occupyOptimistic(anyLong(), any(Integer.class), any())).thenReturn(1);
        when(orderMapper.selectById(any())).thenReturn(new BookingOrder());
        when(orderService.toVO(any(), eq(true))).thenReturn(new OrderVO());

        service.submit(USER_ID, request());

        org.mockito.ArgumentCaptor<BookingOrder> captor =
                org.mockito.ArgumentCaptor.forClass(BookingOrder.class);
        verify(orderMapper).insert(captor.capture());
        String no = captor.getValue().getOrderNo();
        assertEquals(20, no.length(), "订单号应为 2 + 14 + 4 = 20 位，实际 " + no);
        org.junit.jupiter.api.Assertions.assertTrue(no.matches("^PS\\d{14}\\d{4}$"), "订单号格式不符：" + no);
    }

    @Test
    @DisplayName("BR-BK-03：订单保存套餐与档期快照，后续改价不影响已有订单")
    void snapshotSaved() {
        PhotoPackage pkg = onShelfPackage();
        ScheduleSlot slot = freeSlot();
        Photographer photographer = new Photographer();
        photographer.setName("沈知白");
        when(packageMapper.selectById(PKG_ID)).thenReturn(pkg);
        when(slotMapper.selectById(SLOT_ID)).thenReturn(slot);
        when(profileMapper.selectOne(any())).thenReturn(profile());
        when(photographerMapper.selectById(7L)).thenReturn(photographer);
        when(slotService.occupyOptimistic(anyLong(), any(Integer.class), any())).thenReturn(1);
        when(orderMapper.selectById(any())).thenReturn(new BookingOrder());
        when(orderService.toVO(any(), eq(true))).thenReturn(new OrderVO());

        service.submit(USER_ID, request());

        org.mockito.ArgumentCaptor<BookingOrder> captor =
                org.mockito.ArgumentCaptor.forClass(BookingOrder.class);
        verify(orderMapper).insert(captor.capture());
        BookingOrder saved = captor.getValue();
        assertEquals("清风个人写真", saved.getPkgName());
        assertEquals(new BigDecimal("399.00"), saved.getPkgPrice());
        assertEquals(Integer.valueOf(2), saved.getOutfitCount());
        assertEquals(Integer.valueOf(12), saved.getRetouchCount());
        assertEquals(slot.getShootDate(), saved.getShootDate());
        assertEquals("AM", saved.getPeriod());
        assertEquals("沈知白", saved.getPhotographerName());
        assertEquals(Integer.valueOf(10), saved.getStatus());
    }

    @Test
    @DisplayName("悲观锁模式：读取档期时走 SELECT ... FOR UPDATE")
    void pessimisticLockMode() {
        properties.getBooking().setLockMode("for-update");
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(slotMapper.selectForUpdate(SLOT_ID)).thenReturn(freeSlot());
        when(profileMapper.selectOne(any())).thenReturn(profile());
        when(photographerMapper.selectById(7L)).thenReturn(new Photographer());
        when(slotMapper.update(any(), any())).thenReturn(1);
        when(orderMapper.selectById(any())).thenReturn(new BookingOrder());
        when(orderService.toVO(any(), eq(true))).thenReturn(new OrderVO());

        service.submit(USER_ID, request());

        verify(slotMapper, times(1)).selectForUpdate(SLOT_ID);
        verify(slotMapper, never()).selectById(SLOT_ID);
        verify(slotService, never()).occupyOptimistic(anyLong(), any(Integer.class), any());
    }

    @Test
    @DisplayName("防 XSS：联系人姓名与备注中的 HTML 标签被过滤")
    void htmlStripped() {
        when(packageMapper.selectById(PKG_ID)).thenReturn(onShelfPackage());
        when(slotMapper.selectById(SLOT_ID)).thenReturn(freeSlot());
        when(profileMapper.selectOne(any())).thenReturn(profile());
        when(photographerMapper.selectById(7L)).thenReturn(new Photographer());
        when(slotService.occupyOptimistic(anyLong(), any(Integer.class), any())).thenReturn(1);
        when(orderMapper.selectById(any())).thenReturn(new BookingOrder());
        when(orderService.toVO(any(), eq(true))).thenReturn(new OrderVO());

        BookingCreateRequest r = request();
        r.setContactName("<script>alert(1)</script>张三");
        r.setCustomerRemark("<b>备注</b>");
        service.submit(USER_ID, r);

        org.mockito.ArgumentCaptor<BookingOrder> captor =
                org.mockito.ArgumentCaptor.forClass(BookingOrder.class);
        verify(orderMapper).insert(captor.capture());
        String name = captor.getValue().getContactName();
        String remark = captor.getValue().getCustomerRemark();
        org.junit.jupiter.api.Assertions.assertFalse(name.contains("<"), "姓名仍含标签：" + name);
        org.junit.jupiter.api.Assertions.assertFalse(remark.contains("<"), "备注仍含标签：" + remark);
    }

    private CustomerProfile profile() {
        CustomerProfile p = new CustomerProfile();
        p.setId(9L);
        p.setUserId(USER_ID);
        p.setName("测试客户");
        p.setPhone("13800000001");
        return p;
    }
}
