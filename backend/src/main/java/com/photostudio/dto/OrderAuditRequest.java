package com.photostudio.dto;


public class OrderAuditRequest {

    @jakarta.validation.constraints.Size(max = 200, message = "审核备注不超过 200 字")
    private String remark;

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

}
