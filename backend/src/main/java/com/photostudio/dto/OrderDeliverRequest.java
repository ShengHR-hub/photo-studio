package com.photostudio.dto;


public class OrderDeliverRequest {

    @jakarta.validation.constraints.NotBlank(message = "请选择交付方式")
    private String deliveryType;

    @jakarta.validation.constraints.Size(max = 255, message = "链接不超过 255 字符")
    private String deliveryLink;

    @jakarta.validation.constraints.Size(max = 10, message = "提取码不超过 10 位")
    private String deliveryCode;

    @jakarta.validation.constraints.Size(max = 30, message = "快递公司不超过 30 字")
    private String expressCompany;

    @jakarta.validation.constraints.Size(max = 30, message = "快递单号不超过 30 字")
    private String expressNo;

    @jakarta.validation.constraints.Size(max = 200, message = "交付备注不超过 200 字")
    private String deliveryRemark;

    public String getDeliveryType() {
        return deliveryType;
    }

    public void setDeliveryType(String deliveryType) {
        this.deliveryType = deliveryType;
    }

    public String getDeliveryLink() {
        return deliveryLink;
    }

    public void setDeliveryLink(String deliveryLink) {
        this.deliveryLink = deliveryLink;
    }

    public String getDeliveryCode() {
        return deliveryCode;
    }

    public void setDeliveryCode(String deliveryCode) {
        this.deliveryCode = deliveryCode;
    }

    public String getExpressCompany() {
        return expressCompany;
    }

    public void setExpressCompany(String expressCompany) {
        this.expressCompany = expressCompany;
    }

    public String getExpressNo() {
        return expressNo;
    }

    public void setExpressNo(String expressNo) {
        this.expressNo = expressNo;
    }

    public String getDeliveryRemark() {
        return deliveryRemark;
    }

    public void setDeliveryRemark(String deliveryRemark) {
        this.deliveryRemark = deliveryRemark;
    }

}
