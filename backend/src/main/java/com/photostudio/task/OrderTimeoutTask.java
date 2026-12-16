package com.photostudio.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photostudio.entity.BookingOrder;
import com.photostudio.entity.ScheduleSlot;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.mapper.ScheduleSlotMapper;
import com.photostudio.service.NotificationService;
import com.photostudio.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** F-BK-10 / T4：每 10 分钟把档期开始时间已过但仍为「待审核」的订单自动取消并释放档期 */
@Component
public class OrderTimeoutTask {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutTask.class);

    private final BookingOrderMapper orderMapper;
    private final ScheduleSlotMapper slotMapper;
    private final OrderService orderService;
    private final NotificationService notificationService;

    public OrderTimeoutTask(BookingOrderMapper orderMapper,
                            ScheduleSlotMapper slotMapper,
                            OrderService orderService,
                            NotificationService notificationService) {
        this.orderMapper = orderMapper;
        this.slotMapper = slotMapper;
        this.orderService = orderService;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelay = 600000L, initialDelay = 60000L)
    public void autoCancelExpired() {
        List<BookingOrder> pending = orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getStatus, 10));
        int cancelled = 0;
        for (BookingOrder order : pending) {
            try {
                ScheduleSlot slot = slotMapper.selectById(order.getSlotId());
                if (slot == null) {
                    continue;
                }
                if (orderService.slotStart(slot).isAfter(LocalDateTime.now())) {
                    continue;
                }
                orderService.changeStatus(order.getId(), OrderService.EVENT_AUTO_CANCEL,
                        null, "SYSTEM", "超时未审核，系统自动取消", uw -> {
                            uw.set("cancel_reason", "超时未审核，系统自动取消");
                            uw.set("cancel_by_role", "SYSTEM");
                            uw.set("cancel_time", LocalDateTime.now());
                        });
                notificationService.send(order.getUserId(), "预约已自动取消",
                        "订单 " + order.getOrderNo() + " 因超时未审核已自动取消，档期已释放。", order.getId());
                cancelled++;
            } catch (Exception e) {
                log.warn("自动取消订单失败 orderId={} : {}", order.getId(), e.getMessage());
            }
        }
        if (cancelled > 0) {
            log.info("超时自动取消完成，共取消 {} 单", cancelled);
        }
    }
}
