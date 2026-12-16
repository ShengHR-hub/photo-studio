package com.photostudio.dto;


public class RegisterRequest {

    @jakarta.validation.constraints.NotBlank(message = "请输入手机号")
    @jakarta.validation.constraints.Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的 11 位手机号")
    private String phone;

    @jakarta.validation.constraints.NotBlank(message = "请输入姓名")
    @jakarta.validation.constraints.Size(min = 2, max = 20, message = "姓名需为 2-20 个字符")
    private String name;

    @jakarta.validation.constraints.NotBlank(message = "请输入密码")
    @jakarta.validation.constraints.Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,20}$", message = "密码需为 8-20 位且同时包含字母和数字")
    private String password;

    @jakarta.validation.constraints.NotBlank(message = "请再次输入密码")
    private String confirmPassword;

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

}
