package com.photostudio.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** 预约订单 */
@TableName("booking_order")
public class BookingOrder {

    @TableId(type = IdType.AUTO)
    // 主键
    private Long id;

    @TableField("order_no")
    // 订单号，唯一
    private String orderNo;

    @TableField("user_id")
    // 下单账号 id，可空（线下建档客户）
    private Long userId;

    @TableField("profile_id")
    // 客户档案 id
    private Long profileId;

    @TableField("package_id")
    // 套餐 id
    private Long packageId;

    @TableField("pkg_name")
    // 套餐名称快照
    private String pkgName;

    @TableField("pkg_category")
    // 套餐类型名称快照
    private String pkgCategory;

    @TableField("pkg_price")
    // 套餐价格快照
    private BigDecimal pkgPrice;

    @TableField("pkg_deposit")
    // 定金快照
    private BigDecimal pkgDeposit;

    @TableField("outfit_count")
    // 服装套数快照
    private Integer outfitCount;

    @TableField("retouch_count")
    // 精修张数快照
    private Integer retouchCount;

    @TableField("negative_count")
    // 底片数量快照
    private Integer negativeCount;

    @TableField("slot_id")
    // 档期 id
    private Long slotId;

    @TableField("photographer_id")
    // 摄影师 id
    private Long photographerId;

    @TableField("shoot_date")
    // 拍摄日期快照
    private LocalDate shootDate;

    // 时段快照 AM / PM
    private String period;

    @TableField("start_time")
    // 开始时间快照
    private LocalTime startTime;

    @TableField("end_time")
    // 结束时间快照
    private LocalTime endTime;

    @TableField("photographer_name")
    // 摄影师姓名快照
    private String photographerName;

    @TableField("contact_name")
    // 联系人姓名
    private String contactName;

    @TableField("contact_phone")
    // 联系人手机号
    private String contactPhone;

    @TableField("people_count")
    // 拍摄人数
    private Integer peopleCount;

    @TableField("customer_remark")
    // 客户备注
    private String customerRemark;

    // 10 待审核 / 20 已确认 / 30 已拍摄 / 40 选片完成 / 50 已交付 / 60 已评价 / 90 已驳回 / 91 已取消
    private Integer status;

    @TableField("audit_by")
    // 审核人 id
    private Long auditBy;

    @TableField("audit_time")
    // 审核时间
    private LocalDateTime auditTime;

    @TableField("audit_remark")
    // 审核备注
    private String auditRemark;

    @TableField("reject_reason")
    // 驳回原因
    private String rejectReason;

    @TableField("cancel_reason")
    // 取消原因
    private String cancelReason;

    @TableField("cancel_by_role")
    // 取消方 CUSTOMER / ADMIN / SYSTEM
    private String cancelByRole;

    @TableField("cancel_time")
    // 取消时间
    private LocalDateTime cancelTime;

    @TableField("selected_count")
    // 选片张数
    private Integer selectedCount;

    @TableField("extra_count")
    // 加选张数
    private Integer extraCount;

    @TableField("extra_fee_desc")
    // 加选费用说明
    private String extraFeeDesc;

    @TableField("delivery_type")
    // 网盘 / 到店领取 / 快递
    private String deliveryType;

    @TableField("delivery_link")
    // 网盘链接
    private String deliveryLink;

    @TableField("delivery_code")
    // 提取码
    private String deliveryCode;

    @TableField("express_company")
    // 快递公司
    private String expressCompany;

    @TableField("express_no")
    // 快递单号
    private String expressNo;

    @TableField("delivery_remark")
    // 交付备注
    private String deliveryRemark;

    @TableField("delivery_time")
    // 交付时间
    private LocalDateTime deliveryTime;

    @TableField("deposit_status")
    // 0 未收 / 1 已收 / 2 已退
    private Integer depositStatus;

    @TableField("deposit_amount")
    // 定金金额
    private BigDecimal depositAmount;

    @TableField("deposit_remark")
    // 定金备注
    private String depositRemark;

    @TableField("create_time")
    // 下单时间
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getProfileId() {
        return profileId;
    }

    public void setProfileId(Long profileId) {
        this.profileId = profileId;
    }

    public Long getPackageId() {
        return packageId;
    }

    public void setPackageId(Long packageId) {
        this.packageId = packageId;
    }

    public String getPkgName() {
        return pkgName;
    }

    public void setPkgName(String pkgName) {
        this.pkgName = pkgName;
    }

    public String getPkgCategory() {
        return pkgCategory;
    }

    public void setPkgCategory(String pkgCategory) {
        this.pkgCategory = pkgCategory;
    }

    public BigDecimal getPkgPrice() {
        return pkgPrice;
    }

    public void setPkgPrice(BigDecimal pkgPrice) {
        this.pkgPrice = pkgPrice;
    }

    public BigDecimal getPkgDeposit() {
        return pkgDeposit;
    }

    public void setPkgDeposit(BigDecimal pkgDeposit) {
        this.pkgDeposit = pkgDeposit;
    }

    public Integer getOutfitCount() {
        return outfitCount;
    }

    public void setOutfitCount(Integer outfitCount) {
        this.outfitCount = outfitCount;
    }

    public Integer getRetouchCount() {
        return retouchCount;
    }

    public void setRetouchCount(Integer retouchCount) {
        this.retouchCount = retouchCount;
    }

    public Integer getNegativeCount() {
        return negativeCount;
    }

    public void setNegativeCount(Integer negativeCount) {
        this.negativeCount = negativeCount;
    }

    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public Long getPhotographerId() {
        return photographerId;
    }

    public void setPhotographerId(Long photographerId) {
        this.photographerId = photographerId;
    }

    public LocalDate getShootDate() {
        return shootDate;
    }

    public void setShootDate(LocalDate shootDate) {
        this.shootDate = shootDate;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getPhotographerName() {
        return photographerName;
    }

    public void setPhotographerName(String photographerName) {
        this.photographerName = photographerName;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Long getAuditBy() {
        return auditBy;
    }

    public void setAuditBy(Long auditBy) {
        this.auditBy = auditBy;
    }

    public LocalDateTime getAuditTime() {
        return auditTime;
    }

    public void setAuditTime(LocalDateTime auditTime) {
        this.auditTime = auditTime;
    }

    public String getAuditRemark() {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark) {
        this.auditRemark = auditRemark;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public void setRejectReason(String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }

    public String getCancelByRole() {
        return cancelByRole;
    }

    public void setCancelByRole(String cancelByRole) {
        this.cancelByRole = cancelByRole;
    }

    public LocalDateTime getCancelTime() {
        return cancelTime;
    }

    public void setCancelTime(LocalDateTime cancelTime) {
        this.cancelTime = cancelTime;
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

    public LocalDateTime getDeliveryTime() {
        return deliveryTime;
    }

    public void setDeliveryTime(LocalDateTime deliveryTime) {
        this.deliveryTime = deliveryTime;
    }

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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
