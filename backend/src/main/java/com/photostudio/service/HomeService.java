package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.photostudio.entity.BookingOrder;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.vo.HomeVO;
import com.photostudio.vo.OrderVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/** 客户端首页聚合（BR-HOME-02：一次请求返回全部首屏数据） */
@Service
public class HomeService {

    private final CategoryService categoryService;
    private final PackageService packageService;
    private final PhotographerService photographerService;
    private final SlotService slotService;
    private final SysConfigService configService;
    private final BookingOrderMapper orderMapper;
    private final OrderService orderService;
    private final NotificationService notificationService;

    public HomeService(CategoryService categoryService,
                       PackageService packageService,
                       PhotographerService photographerService,
                       SlotService slotService,
                       SysConfigService configService,
                       BookingOrderMapper orderMapper,
                       OrderService orderService,
                       NotificationService notificationService) {
        this.categoryService = categoryService;
        this.packageService = packageService;
        this.photographerService = photographerService;
        this.slotService = slotService;
        this.configService = configService;
        this.orderMapper = orderMapper;
        this.orderService = orderService;
        this.notificationService = notificationService;
    }

    /** userId 为空时按游客视角返回（供二期展示页复用） */
    public HomeVO home(Long userId) {
        HomeVO vo = new HomeVO();
        vo.setCategories(categoryService.list(true));
        vo.setRecommended(packageService.recommended(6));
        vo.setFeaturedSamples(packageService.featuredSamples(8));
        vo.setPhotographers(photographerService.list(true));
        vo.setShop(configService.shopInfo());
        vo.setUpcomingSlots(slotService.calendar(
                configService.bookableFrom(),
                configService.bookableFrom().plusDays(6),
                null));

        if (userId != null) {
            // 表5-2：取当前客户状态 10-50 中拍摄时间最近的一条
            List<BookingOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<BookingOrder>()
                    .eq(BookingOrder::getUserId, userId)
                    .in(BookingOrder::getStatus, List.of(10, 20, 30, 40, 50))
                    .ge(BookingOrder::getShootDate, LocalDate.now().minusDays(30))
                    .orderByAsc(BookingOrder::getShootDate)
                    .orderByAsc(BookingOrder::getStartTime)
                    .last("LIMIT 1"));
            if (!orders.isEmpty()) {
                OrderVO ongoing = orderService.toVO(orders.get(0), true);
                vo.setOngoingOrder(ongoing);
            }
            vo.setUnreadCount((int) notificationService.unreadCount(userId));
        }
        return vo;
    }
}
