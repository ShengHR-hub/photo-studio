package com.photostudio.dto;

import java.util.List;


public class BatchApproveRequest {

    @jakarta.validation.constraints.NotEmpty(message = "请先选择要审核的预约")
    private List<Long> orderIds;

    public List<Long> getOrderIds() {
        return orderIds;
    }

    public void setOrderIds(List<Long> orderIds) {
        this.orderIds = orderIds;
    }

}
