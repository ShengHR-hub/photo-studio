package com.photostudio.controller;

import com.photostudio.common.Result;
import com.photostudio.common.UserContext;
import com.photostudio.dto.ClientProfileUpdateRequest;
import com.photostudio.service.AuthService;
import com.photostudio.service.CustomerService;
import com.photostudio.vo.CustomerProfileVO;
import com.photostudio.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client/profile")
public class ClientProfileController {

    private final CustomerService customerService;
    private final AuthService authService;

    public ClientProfileController(CustomerService customerService, AuthService authService) {
        this.customerService = customerService;
        this.authService = authService;
    }

    @GetMapping
    public Result<CustomerProfileVO> profile() {
        return Result.ok(customerService.mine(UserContext.userId()));
    }

    @GetMapping("/account")
    public Result<UserVO> account() {
        return Result.ok(authService.currentUser(UserContext.userId()));
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody ClientProfileUpdateRequest req) {
        customerService.updateMine(UserContext.userId(), req);
        return Result.ok();
    }
}
