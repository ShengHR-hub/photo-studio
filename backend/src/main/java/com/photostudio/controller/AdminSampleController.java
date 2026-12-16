package com.photostudio.controller;

import com.photostudio.common.Result;
import com.photostudio.dto.SampleBatchRequest;
import com.photostudio.dto.SampleSaveRequest;
import com.photostudio.dto.SampleSortRequest;
import com.photostudio.dto.PackageStatusRequest;
import com.photostudio.service.PackageService;
import com.photostudio.vo.SampleVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/samples")
public class AdminSampleController {

    private final PackageService packageService;

    public AdminSampleController(PackageService packageService) {
        this.packageService = packageService;
    }

    @GetMapping
    public Result<List<SampleVO>> list(@RequestParam Long packageId) {
        return Result.ok(packageService.listSamples(packageId));
    }

    @PostMapping
    public Result<List<Long>> create(@RequestParam Long packageId,
                                     @Valid @RequestBody SampleBatchRequest req) {
        return Result.ok(packageService.addSamples(packageId, req.getItems()));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SampleSaveRequest req) {
        packageService.updateSample(id, req);
        return Result.ok();
    }

    @PutMapping("/{id}/featured")
    public Result<Void> featured(@PathVariable Long id, @Valid @RequestBody PackageStatusRequest req) {
        packageService.updateSampleFeatured(id, req.getStatus());
        return Result.ok();
    }

    @PutMapping("/{id}/cover")
    public Result<Void> cover(@PathVariable Long id) {
        packageService.setCoverFromSample(id);
        return Result.ok();
    }

    @PutMapping("/sort")
    public Result<Void> sort(@RequestParam Long packageId, @Valid @RequestBody SampleSortRequest req) {
        packageService.sortSamples(packageId, req.getIds());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        packageService.deleteSample(id);
        return Result.ok();
    }
}
