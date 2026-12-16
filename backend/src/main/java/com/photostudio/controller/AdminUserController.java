package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.Result;
import com.photostudio.common.UserContext;
import com.photostudio.dto.UserStatusRequest;
import com.photostudio.service.UserManageService;
import com.photostudio.vo.TempPasswordVO;
import com.photostudio.vo.UserVO;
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
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserManageService userManageService;

    public AdminUserController(UserManageService userManageService) {
        this.userManageService = userManageService;
    }

    @GetMapping
    public Result<Page<UserVO>> page(@RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) Integer status,
                                     @RequestParam(defaultValue = "1") long page,
                                     @RequestParam(defaultValue = "10") long size) {
        return Result.ok(userManageService.page(keyword, status, clamp(page), clamp(size)));
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest req) {
        userManageService.updateStatus(UserContext.userId(), id, req.getStatus());
        return Result.ok();
    }

    @PostMapping("/{id}/reset-password")
    public Result<TempPasswordVO> resetPassword(@PathVariable Long id) {
        return Result.ok(userManageService.resetPassword(id));
    }

    private long clamp(long v) {
        return Math.max(1, Math.min(v, 50));
    }
}
