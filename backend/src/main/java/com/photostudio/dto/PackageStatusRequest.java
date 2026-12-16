package com.photostudio.dto;


public class PackageStatusRequest {

    @jakarta.validation.constraints.NotNull(message = "请指定状态")
    @jakarta.validation.constraints.Min(value = 0, message = "状态不合法")
    @jakarta.validation.constraints.Max(value = 1, message = "状态不合法")
    private Integer status;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

}
