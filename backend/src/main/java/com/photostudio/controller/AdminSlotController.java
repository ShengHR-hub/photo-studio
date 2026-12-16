package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.CsvResponse;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.dto.SlotBatchRequest;
import com.photostudio.dto.SlotCreateRequest;
import com.photostudio.dto.SlotStatusRequest;
import com.photostudio.service.PhotographerService;
import com.photostudio.service.SlotService;
import com.photostudio.vo.BatchResultVO;
import com.photostudio.vo.SlotVO;
import com.photostudio.vo.SlotWeekVO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/slots")
public class AdminSlotController {

    private final SlotService slotService;
    private final PhotographerService photographerService;

    public AdminSlotController(SlotService slotService, PhotographerService photographerService) {
        this.slotService = slotService;
        this.photographerService = photographerService;
    }

    @GetMapping
    public Result<Page<SlotVO>> page(@RequestParam(required = false) LocalDate from,
                                     @RequestParam(required = false) LocalDate to,
                                     @RequestParam(required = false) Long photographerId,
                                     @RequestParam(required = false) Integer status,
                                     @RequestParam(defaultValue = "1") Long page,
                                     @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(slotService.pageAdmin(from, to, photographerId, status,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/week")
    public Result<SlotWeekVO> week(@RequestParam(required = false) LocalDate from,
                                   @RequestParam(required = false) LocalDate to,
                                   @RequestParam(required = false) Long photographerId) {
        SlotWeekVO vo = slotService.week(from, to, photographerId);
        vo.setPhotographers(photographerService.list(false));
        return Result.ok(vo);
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody SlotCreateRequest req) {
        return Result.ok(slotService.create(req));
    }

    @PostMapping("/batch")
    public Result<BatchResultVO> batch(@Valid @RequestBody SlotBatchRequest req) {
        return Result.ok(slotService.batch(req));
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody SlotStatusRequest req) {
        slotService.updateStatus(id, req.getStatus(), req.getRemark());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        slotService.delete(id);
        return Result.ok();
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) LocalDate from,
                                         @RequestParam(required = false) LocalDate to,
                                         @RequestParam(required = false) Long photographerId) {
        return CsvResponse.of("slots.csv", slotService.exportCsv(from, to, photographerId));
    }
}
