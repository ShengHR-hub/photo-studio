package com.photostudio.controller;

import com.photostudio.common.Result;
import com.photostudio.dto.ConfigUpdateRequest;
import com.photostudio.entity.SysConfig;
import com.photostudio.service.SysConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 系统参数（F-ADM-12） */
@RestController
@RequestMapping("/api/admin/settings")
public class AdminSettingController {

    private final SysConfigService configService;

    public AdminSettingController(SysConfigService configService) {
        this.configService = configService;
    }

    @GetMapping
    public Result<List<SysConfig>> list() {
        return Result.ok(configService.list());
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody ConfigUpdateRequest req) {
        configService.update(req.getItems());
        return Result.ok();
    }
}
