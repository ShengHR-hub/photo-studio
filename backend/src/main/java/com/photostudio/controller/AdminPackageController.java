package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.dto.PackageSaveRequest;
import com.photostudio.dto.PackageStatusRequest;
import com.photostudio.service.PackageService;
import com.photostudio.vo.PackageDetailVO;
import com.photostudio.vo.PackageVO;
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

@RestController
@RequestMapping("/api/admin/packages")
public class AdminPackageController {

    private final PackageService packageService;

    public AdminPackageController(PackageService packageService) {
        this.packageService = packageService;
    }

    @GetMapping
    public Result<Page<PackageVO>> page(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Long categoryId,
                                        @RequestParam(required = false) Integer status,
                                        @RequestParam(defaultValue = "1") Long page,
                                        @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(packageService.pageAdmin(keyword, categoryId, status,
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/{id}")
    public Result<PackageDetailVO> detail(@PathVariable Long id) {
        return Result.ok(packageService.detail(id, false));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody PackageSaveRequest req) {
        return Result.ok(packageService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody PackageSaveRequest req) {
        packageService.update(id, req);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody PackageStatusRequest req) {
        packageService.updateStatus(id, req.getStatus());
        return Result.ok();
    }

    @PutMapping("/{id}/recommend")
    public Result<Void> updateRecommend(@PathVariable Long id, @Valid @RequestBody PackageStatusRequest req) {
        packageService.updateRecommend(id, req.getStatus());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        packageService.delete(id);
        return Result.ok();
    }
}
