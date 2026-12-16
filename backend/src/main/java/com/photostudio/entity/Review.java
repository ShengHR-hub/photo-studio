package com.photostudio.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/** 订单评价 */
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    // 主键
    private Long id;

    @TableField("order_id")
    // 订单 id，一单一评
    private Long orderId;

    @TableField("user_id")
    // 评价人账号 id，冗余便于统计
    private Long userId;

    @TableField("package_id")
    // 套餐 id，冗余便于统计
    private Long packageId;

    @TableField("photographer_id")
    // 摄影师 id，冗余便于统计
    private Long photographerId;

    @TableField("shoot_score")
    // 拍摄评分 1-5
    private Integer shootScore;

    @TableField("service_score")
    // 服务评分 1-5
    private Integer serviceScore;

    // 评价内容
    private String content;

    @TableField("is_visible")
    // 1 可见 / 0 已隐藏
    private Integer isVisible;

    @TableField("hide_reason")
    // 隐藏原因
    private String hideReason;

    // 管理员回复（P2）
    private String reply;

    @TableField("reply_time")
    // 回复时间
    private LocalDateTime replyTime;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getPackageId() {
        return packageId;
    }

    public void setPackageId(Long packageId) {
        this.packageId = packageId;
    }

    public Long getPhotographerId() {
        return photographerId;
    }

    public void setPhotographerId(Long photographerId) {
        this.photographerId = photographerId;
    }

    public Integer getShootScore() {
        return shootScore;
    }

    public void setShootScore(Integer shootScore) {
        this.shootScore = shootScore;
    }

    public Integer getServiceScore() {
        return serviceScore;
    }

    public void setServiceScore(Integer serviceScore) {
        this.serviceScore = serviceScore;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getIsVisible() {
        return isVisible;
    }

    public void setIsVisible(Integer isVisible) {
        this.isVisible = isVisible;
    }

    public String getHideReason() {
        return hideReason;
    }

    public void setHideReason(String hideReason) {
        this.hideReason = hideReason;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public LocalDateTime getReplyTime() {
        return replyTime;
    }

    public void setReplyTime(LocalDateTime replyTime) {
        this.replyTime = replyTime;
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
