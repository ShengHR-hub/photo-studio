package com.photostudio.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.photostudio.entity.BookingOrder;
import com.photostudio.mapper.BookingOrderMapper;
import com.photostudio.vo.DashboardVO;
import com.photostudio.vo.DateCountVO;
import com.photostudio.vo.NameCountVO;
import com.photostudio.vo.OrderVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 工作台统计（F-ADM-01 / F-ADM-02 / F-ADM-03）。BR-ADM-05：实时查询，不做缓存。 */
@Service
public class DashboardService {

    private final BookingOrderMapper orderMapper;
    private final OrderService orderService;

    public DashboardService(BookingOrderMapper orderMapper, OrderService orderService) {
        this.orderMapper = orderMapper;
        this.orderService = orderService;
    }

    public DashboardVO stats() {
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        LocalDate weekEnd = today.plusDays(6);
        LocalDate monthStart = today.withDayOfMonth(1);

        DashboardVO vo = new DashboardVO();
        vo.setPendingCount(count(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getStatus, 10)));
        vo.setWeekShootCount(count(new LambdaQueryWrapper<BookingOrder>()
                .in(BookingOrder::getStatus, List.of(20, 30, 40, 50, 60))
                .ge(BookingOrder::getShootDate, today)
                .le(BookingOrder::getShootDate, weekEnd)));
        vo.setWaitSelectCount(count(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getStatus, 30)));
        vo.setWaitDeliverCount(count(new LambdaQueryWrapper<BookingOrder>()
                .eq(BookingOrder::getStatus, 40)));

        vo.setMonthNewOrders(count(new LambdaQueryWrapper<BookingOrder>()
                .ge(BookingOrder::getCreateTime, monthStart.atStartOfDay())));
        vo.setMonthCompletedOrders(count(new LambdaQueryWrapper<BookingOrder>()
                .in(BookingOrder::getStatus, List.of(50, 60))
                .ge(BookingOrder::getUpdateTime, monthStart.atStartOfDay())));

        vo.setTodayOrders(orderService.toVOList(orderMapper.selectList(
                shootDayQuery(today)), false));
        vo.setTomorrowOrders(orderService.toVOList(orderMapper.selectList(
                shootDayQuery(tomorrow)), false));
        vo.setPendingOrders(orderService.toVOList(orderMapper.selectList(
                new LambdaQueryWrapper<BookingOrder>()
                        .eq(BookingOrder::getStatus, 10)
                        .orderByAsc(BookingOrder::getShootDate)
                        .orderByAsc(BookingOrder::getStartTime)
                        .last("LIMIT 20")), false));

        List<NameCountVO> share = new ArrayList<>();
        for (Map<String, Object> row : orderMapper.selectMaps(new QueryWrapper<BookingOrder>()
                .select("pkg_category", "COUNT(*) AS cnt")
                .isNotNull("pkg_category")
                .groupBy("pkg_category")
                .orderByDesc("cnt"))) {
            NameCountVO item = new NameCountVO();
            item.setName(String.valueOf(row.get("pkg_category")));
            item.setCount(((Number) row.get("cnt")).longValue());
            share.add(item);
        }
        vo.setCategoryShare(share);

        List<DateCountVO> trend = new ArrayList<>();
        LocalDate from = today.minusDays(29);
        for (Map<String, Object> row : orderMapper.selectMaps(new QueryWrapper<BookingOrder>()
                .select("DATE(create_time) AS d", "COUNT(*) AS cnt")
                .ge("create_time", from.atStartOfDay())
                .groupBy("DATE(create_time)"))) {
            DateCountVO item = new DateCountVO();
            Object d = row.get("d");
            item.setDate(d instanceof java.sql.Date sd ? sd.toLocalDate() : LocalDate.parse(String.valueOf(d)));
            item.setCount(((Number) row.get("cnt")).longValue());
            trend.add(item);
        }
        vo.setTrend30(trend);
        return vo;
    }

    private LambdaQueryWrapper<BookingOrder> shootDayQuery(LocalDate date) {
        return new LambdaQueryWrapper<BookingOrder>()
                .in(BookingOrder::getStatus, List.of(10, 20, 30, 40, 50, 60))
                .eq(BookingOrder::getShootDate, date)
                .orderByAsc(BookingOrder::getStartTime);
    }

    private long count(LambdaQueryWrapper<BookingOrder> qw) {
        Long c = orderMapper.selectCount(qw);
        return c == null ? 0L : c;
    }
}
