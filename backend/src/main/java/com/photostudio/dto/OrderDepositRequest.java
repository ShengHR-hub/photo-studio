package com.photostudio.dto;

import java.math.BigDecimal;


public class OrderDepositRequest {

    @jakarta.validation.constraints.NotNull(message = "请选择定金状态")
    @jakarta.validation.constraints.Min(value = 0, message = "定金状态不合法")
    @jakarta.validation.constraints.Max(value = 2, message = "定金状态不合法")
    private Integer depositStatus;

    @jakarta.validation.constraints.DecimalMin(value = "0.00", message = "定金金额不能为负")
    private BigDecimal depositAmount;

    @jakarta.validation.constraints.Size(max = 100, message = "定金备注不超过 100 字")
    private String depositRemark;

    public Integer getDepositStatus() {
        return depositStatus;
    }

    public void setDepositStatus(Integer depositStatus) {
        this.depositStatus = depositStatus;
    }

    public BigDecimal getDepositAmount() {
        return depositAmount;
    }

    public void setDepositAmount(BigDecimal depositAmount) {
        this.depositAmount = depositAmount;
    }

    public String getDepositRemark() {
        return depositRemark;
    }

    public void setDepositRemark(String depositRemark) {
        this.depositRemark = depositRemark;
    }

}
