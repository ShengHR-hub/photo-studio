package com.photostudio.dto;


public class SlotStatusRequest {

    @jakarta.validation.constraints.NotNull(message = "请指定状态")
    @jakarta.validation.constraints.Min(value = 0, message = "状态不合法")
    @jakarta.validation.constraints.Max(value = 2, message = "状态不合法")
    private Integer status;

    @jakarta.validation.constraints.Size(max = 100, message = "原因不超过 100 字")
    private String remark;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

}
