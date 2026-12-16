package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.CsvResponse;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.common.UserContext;
import com.photostudio.dto.BatchApproveRequest;
import com.photostudio.dto.OrderAuditRequest;
import com.photostudio.dto.OrderCancelRequest;
import com.photostudio.dto.OrderDeliverRequest;
import com.photostudio.dto.OrderDepositRequest;
import com.photostudio.dto.OrderRejectRequest;
import com.photostudio.dto.OrderRescheduleRequest;
import com.photostudio.dto.OrderSelectRequest;
import com.photostudio.dto.OrderShootRequest;
import com.photostudio.service.OrderService;
import com.photostudio.vo.OrderDetailVO;
import com.photostudio.vo.OrderVO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 订单管理 + 预约审核（F-ORD-04 ~ F-ORD-11、F-ADM-07 / F-ADM-08） */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Result<Page<OrderVO>> page(@RequestParam(required = false) String orderNo,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Integer status,
                                      @RequestParam(required = false) Long photographerId,
                                      @RequestParam(required = false) LocalDate from,
                                      @RequestParam(required = false) LocalDate to,
                                      @RequestParam(defaultValue = "1") Long page,
                                      @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(orderService.pageAdmin(orderNo, keyword, status, photographerId, from, to,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/pending")
    public Result<Page<OrderVO>> pending(@RequestParam(defaultValue = "1") Long page,
                                         @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(orderService.pageAdmin(null, null, 10, null, null, null,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String orderNo,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) Long photographerId,
                                         @RequestParam(required = false) LocalDate from,
                                         @RequestParam(required = false) LocalDate to) {
        return CsvResponse.of("orders.csv",
                orderService.exportCsv(orderNo, keyword, status, photographerId, from, to));
    }

    @GetMapping("/{id}")
    public Result<OrderDetailVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id, null, true));
    }

    @PutMapping("/{id}/approve")
    public Result<OrderVO> approve(@PathVariable Long id,
                                   @Valid @RequestBody(required = false) OrderAuditRequest req) {
        return Result.ok(orderService.approve(id, UserContext.userId(),
                req == null ? null : req.getRemark()));
    }

    @PutMapping("/{id}/reject")
    public Result<OrderVO> reject(@PathVariable Long id, @Valid @RequestBody OrderRejectRequest req) {
        return Result.ok(orderService.reject(id, UserContext.userId(), req.getReason()));
    }

    @PutMapping("/batch-approve")
    public Result<List<OrderVO>> batchApprove(@Valid @RequestBody BatchApproveRequest req) {
        List<OrderVO> vos = new ArrayList<>();
        for (Long id : req.getOrderIds()) {
            vos.add(orderService.approve(id, UserContext.userId(), null));
        }
        return Result.ok(vos);
    }

    @PutMapping("/{id}/shoot")
    public Result<OrderVO> shoot(@PathVariable Long id,
                                 @Valid @RequestBody(required = false) OrderShootRequest req) {
        return Result.ok(orderService.markShot(id, UserContext.userId(),
                req == null ? null : req.getRemark()));
    }

    @PutMapping("/{id}/select")
    public Result<OrderVO> select(@PathVariable Long id, @Valid @RequestBody OrderSelectRequest req) {
        return Result.ok(orderService.registerSelection(id, UserContext.userId(),
                req.getSelectedCount(), req.getExtraCount(), req.getExtraFeeDesc()));
    }

    @PutMapping("/{id}/deliver")
    public Result<OrderVO> deliver(@PathVariable Long id, @Valid @RequestBody OrderDeliverRequest req) {
        return Result.ok(orderService.registerDelivery(id, UserContext.userId(),
                req.getDeliveryType(), req.getDeliveryLink(), req.getDeliveryCode(),
                req.getExpressCompany(), req.getExpressNo(), req.getDeliveryRemark()));
    }

    @PutMapping("/{id}/cancel")
    public Result<OrderVO> cancel(@PathVariable Long id, @Valid @RequestBody OrderCancelRequest req) {
        return Result.ok(orderService.cancelByAdmin(id, UserContext.userId(), req.getReason()));
    }

    @PutMapping("/{id}/deposit")
    public Result<OrderVO> deposit(@PathVariable Long id, @Valid @RequestBody OrderDepositRequest req) {
        return Result.ok(orderService.registerDeposit(id, req.getDepositStatus(),
                req.getDepositAmount(), req.getDepositRemark()));
    }

    @PutMapping("/{id}/reschedule")
    public Result<OrderVO> reschedule(@PathVariable Long id, @Valid @RequestBody OrderRescheduleRequest req) {
        return Result.ok(orderService.reschedule(id, UserContext.userId(), req.getSlotId(), req.getRemark()));
    }
}
