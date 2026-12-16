package com.photostudio.controller;

import com.photostudio.common.Result;
import com.photostudio.common.UserContext;
import com.photostudio.service.HomeService;
import com.photostudio.vo.HomeVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 登录后的客户端首页（BR-HOME-02）：与公开首页相比多出进行中订单与未读消息数 */
@RestController
@RequestMapping("/api/client")
public class ClientHomeController {

    private final HomeService homeService;

    public ClientHomeController(HomeService homeService) {
        this.homeService = homeService;
    }

    @GetMapping("/home")
    public Result<HomeVO> home() {
        return Result.ok(homeService.home(UserContext.userId()));
    }
}
