package com.photostudio.dto;


public class ChangePasswordRequest {

    @jakarta.validation.constraints.NotBlank(message = "请输入原密码")
    private String oldPassword;

    @jakarta.validation.constraints.NotBlank(message = "请输入新密码")
    @jakarta.validation.constraints.Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,20}$", message = "密码需为 8-20 位且同时包含字母和数字")
    private String newPassword;

    @jakarta.validation.constraints.NotBlank(message = "请再次输入新密码")
    private String confirmPassword;

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

}
