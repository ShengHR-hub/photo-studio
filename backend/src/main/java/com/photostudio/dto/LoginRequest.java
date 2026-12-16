package com.photostudio.dto;


public class LoginRequest {

    @jakarta.validation.constraints.NotBlank(message = "请输入账号")
    private String account;

    @jakarta.validation.constraints.NotBlank(message = "请输入密码")
    private String password;

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

}
