package com.photostudio.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photostudio.common.PageParams;
import com.photostudio.common.Result;
import com.photostudio.dto.ReviewReplyRequest;
import com.photostudio.dto.ReviewVisibleRequest;
import com.photostudio.service.ReviewService;
import com.photostudio.vo.ReviewVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reviews")
public class AdminReviewController {

    private final ReviewService reviewService;

    public AdminReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public Result<Page<ReviewVO>> page(@RequestParam(required = false) Long packageId,
                                       @RequestParam(required = false) Integer minScore,
                                       @RequestParam(required = false) Integer visible,
                                       @RequestParam(defaultValue = "1") Long page,
                                       @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(reviewService.pageAdmin(packageId, minScore, visible,
                PageParams.page(page), PageParams.size(size)));
    }

    @PutMapping("/{id}/visible")
    public Result<Void> visible(@PathVariable Long id, @Valid @RequestBody ReviewVisibleRequest req) {
        reviewService.updateVisible(id, req.getVisible(), req.getHideReason());
        return Result.ok();
    }

    @PutMapping("/{id}/reply")
    public Result<Void> reply(@PathVariable Long id, @Valid @RequestBody ReviewReplyRequest req) {
        reviewService.reply(id, req.getReply());
        return Result.ok();
    }
}
