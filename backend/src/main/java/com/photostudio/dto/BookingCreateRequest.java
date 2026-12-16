package com.photostudio.dto;


public class BookingCreateRequest {

    @jakarta.validation.constraints.NotNull(message = "请选择套餐")
    private Long packageId;

    @jakarta.validation.constraints.NotNull(message = "请选择档期")
    private Long slotId;

    @jakarta.validation.constraints.NotBlank(message = "请填写联系人姓名")
    @jakarta.validation.constraints.Size(min = 2, max = 20, message = "联系人姓名需为 2-20 个字符")
    private String contactName;

    @jakarta.validation.constraints.NotBlank(message = "请填写联系电话")
    @jakarta.validation.constraints.Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的 11 位手机号")
    private String contactPhone;

    @jakarta.validation.constraints.NotNull(message = "请填写拍摄人数")
    @jakarta.validation.constraints.Min(value = 1, message = "拍摄人数至少 1 人")
    @jakarta.validation.constraints.Max(value = 10, message = "拍摄人数最多 10 人")
    private Integer peopleCount;

    @jakarta.validation.constraints.Size(max = 200, message = "备注不超过 200 字")
    private String customerRemark;

    @jakarta.validation.constraints.AssertTrue(message = "请先阅读并同意预约须知")
    private Boolean agreeNotice;

    public Long getPackageId() {
        return packageId;
    }

    public void setPackageId(Long packageId) {
        this.packageId = packageId;
    }

    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public Integer getPeopleCount() {
        return peopleCount;
    }

    public void setPeopleCount(Integer peopleCount) {
        this.peopleCount = peopleCount;
    }

    public String getCustomerRemark() {
        return customerRemark;
    }

    public void setCustomerRemark(String customerRemark) {
        this.customerRemark = customerRemark;
    }

    public Boolean getAgreeNotice() {
        return agreeNotice;
    }

    public void setAgreeNotice(Boolean agreeNotice) {
        this.agreeNotice = agreeNotice;
    }

}
