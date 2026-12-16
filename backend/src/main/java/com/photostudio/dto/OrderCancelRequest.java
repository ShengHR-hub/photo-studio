package com.photostudio.dto;


public class OrderCancelRequest {

    @jakarta.validation.constraints.Size(max = 200, message = "取消原因不超过 200 字")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

}
