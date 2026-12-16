package com.photostudio.dto;


public class OrderRescheduleRequest {

    @jakarta.validation.constraints.NotNull(message = "请选择新档期")
    private Long slotId;

    @jakarta.validation.constraints.Size(max = 200, message = "改期说明不超过 200 字")
    private String remark;

    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

}
