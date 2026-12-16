package com.photostudio.dto;


public class OrderRejectRequest {

    @jakarta.validation.constraints.NotBlank(message = "请填写驳回原因")
    @jakarta.validation.constraints.Size(min = 5, max = 200, message = "驳回原因需为 5-200 字")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

}
