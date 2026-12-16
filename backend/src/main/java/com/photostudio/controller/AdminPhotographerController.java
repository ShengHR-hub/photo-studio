package com.photostudio.controller;

import com.photostudio.common.Result;
import com.photostudio.dto.PhotographerSaveRequest;
import com.photostudio.dto.UserStatusRequest;
import com.photostudio.service.PhotographerService;
import com.photostudio.vo.OrderVO;
import com.photostudio.vo.PhotographerVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/photographers")
public class AdminPhotographerController {

    private final PhotographerService photographerService;

    public AdminPhotographerController(PhotographerService photographerService) {
        this.photographerService = photographerService;
    }

    @GetMapping
    public Result<List<PhotographerVO>> list() {
        return Result.ok(photographerService.list(false));
    }

    /** BR-ADM-03：停用前先看是否还有未来被占用的档期 */
    @GetMapping("/{id}/disable-impact")
    public Result<List<OrderVO>> disableImpact(@PathVariable Long id) {
        return Result.ok(photographerService.disableImpact(id));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody PhotographerSaveRequest req) {
        return Result.ok(photographerService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody PhotographerSaveRequest req) {
        photographerService.update(id, req);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest req) {
        photographerService.updateStatus(id, req.getStatus());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        photographerService.delete(id);
        return Result.ok();
    }
}
