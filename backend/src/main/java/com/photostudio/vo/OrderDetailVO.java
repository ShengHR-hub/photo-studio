package com.photostudio.vo;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;


public class OrderDetailVO {

    private OrderVO order;

    private List<OrderLogVO> logs;

    private ReviewVO review;

    private String auditRemark;

    private LocalDateTime auditTime;

    private String auditByName;

    private Integer selectedCount;

    private Integer extraCount;

    private String extraFeeDesc;

    private String deliveryLink;

    private String deliveryCode;

    private String expressCompany;

    private String expressNo;

    private String deliveryRemark;

    private String depositRemark;

    private Integer customerOrderCount;

    private String customerStyleTags;

    private String customerSpecialNote;

    private List<NoteVO> customerNotes;

    public OrderVO getOrder() {
        return order;
    }

    public void setOrder(OrderVO order) {
        this.order = order;
    }

    public List<OrderLogVO> getLogs() {
        return logs;
    }

    public void setLogs(List<OrderLogVO> logs) {
        this.logs = logs;
    }

    public ReviewVO getReview() {
        return review;
    }

    public void setReview(ReviewVO review) {
        this.review = review;
    }

    public String getAuditRemark() {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark) {
        this.auditRemark = auditRemark;
    }

    public LocalDateTime getAuditTime() {
        return auditTime;
    }

    public void setAuditTime(LocalDateTime auditTime) {
        this.auditTime = auditTime;
    }

    public String getAuditByName() {
        return auditByName;
    }

    public void setAuditByName(String auditByName) {
        this.auditByName = auditByName;
    }

    public Integer getSelectedCount() {
        return selectedCount;
    }

    public void setSelectedCount(Integer selectedCount) {
        this.selectedCount = selectedCount;
    }

    public Integer getExtraCount() {
        return extraCount;
    }

    public void setExtraCount(Integer extraCount) {
        this.extraCount = extraCount;
    }

    public String getExtraFeeDesc() {
        return extraFeeDesc;
    }

    public void setExtraFeeDesc(String extraFeeDesc) {
        this.extraFeeDesc = extraFeeDesc;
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

    public String getDepositRemark() {
        return depositRemark;
    }

    public void setDepositRemark(String depositRemark) {
        this.depositRemark = depositRemark;
    }

    public Integer getCustomerOrderCount() {
        return customerOrderCount;
    }

    public void setCustomerOrderCount(Integer customerOrderCount) {
        this.customerOrderCount = customerOrderCount;
    }

    public String getCustomerStyleTags() {
        return customerStyleTags;
    }

    public void setCustomerStyleTags(String customerStyleTags) {
        this.customerStyleTags = customerStyleTags;
    }

    public String getCustomerSpecialNote() {
        return customerSpecialNote;
    }

    public void setCustomerSpecialNote(String customerSpecialNote) {
        this.customerSpecialNote = customerSpecialNote;
    }

    public List<NoteVO> getCustomerNotes() {
        return customerNotes;
    }

    public void setCustomerNotes(List<NoteVO> customerNotes) {
        this.customerNotes = customerNotes;
    }

}
