package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.common.UserContext;
import com.photostudio.service.NotificationService;
import com.photostudio.vo.NotificationVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/client/messages")
public class ClientMessageController {

    private final NotificationService notificationService;

    public ClientMessageController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Result<Page<NotificationVO>> list(@RequestParam(defaultValue = "1") Long page,
                                             @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(notificationService.pageByUser(UserContext.userId(),
                PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount() {
        return Result.ok(Map.of("unreadCount", notificationService.unreadCount(UserContext.userId())));
    }

    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(UserContext.userId(), id);
        return Result.ok();
    }

    @PutMapping("/read-all")
    public Result<Void> markAllRead() {
        notificationService.markAllRead(UserContext.userId());
        return Result.ok();
    }
}
