package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.common.UserContext;
import com.photostudio.dto.BookingCreateRequest;
import com.photostudio.dto.OrderCancelRequest;
import com.photostudio.dto.ReviewCreateRequest;
import com.photostudio.service.BookingService;
import com.photostudio.service.OrderService;
import com.photostudio.service.ReviewService;
import com.photostudio.vo.OrderDetailVO;
import com.photostudio.vo.OrderVO;
import com.photostudio.vo.ReviewVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client/orders")
public class ClientOrderController {

    private final BookingService bookingService;
    private final OrderService orderService;
    private final ReviewService reviewService;

    public ClientOrderController(BookingService bookingService,
                                 OrderService orderService,
                                 ReviewService reviewService) {
        this.bookingService = bookingService;
        this.orderService = orderService;
        this.reviewService = reviewService;
    }

    @PostMapping
    public Result<OrderVO> submit(@Valid @RequestBody BookingCreateRequest req) {
        return Result.ok(bookingService.submit(UserContext.userId(), req));
    }

    @GetMapping
    public Result<Page<OrderVO>> myOrders(@RequestParam(required = false) String tab,
                                          @RequestParam(defaultValue = "1") Long page,
                                          @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(orderService.pageByUser(UserContext.userId(), tab,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, UserContext.userId(), false));
    }

    @PutMapping("/{id}/cancel")
    public Result<OrderVO> cancel(@PathVariable Long id, @Valid @RequestBody(required = false) OrderCancelRequest req) {
        return Result.ok(orderService.cancelByCustomer(id, UserContext.userId(),
                req == null ? null : req.getReason()));
    }

    @PostMapping("/{id}/review")
    public Result<ReviewVO> review(@PathVariable Long id, @Valid @RequestBody ReviewCreateRequest req) {
        return Result.ok(reviewService.submit(UserContext.userId(), id, req));
    }
}
