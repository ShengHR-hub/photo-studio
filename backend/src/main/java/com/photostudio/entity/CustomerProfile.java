package com.photostudio.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/** 客户档案 */
@TableName("customer_profile")
public class CustomerProfile {

    @TableId(type = IdType.AUTO)
    // 主键
    private Long id;

    @TableField("user_id")
    // 关联账号 id，唯一，可空（线下客户）
    private Long userId;

    // 姓名
    private String name;

    // 手机号，唯一
    private String phone;

    // 0 未知 / 1 男 / 2 女
    private Integer gender;

    // 微信号
    private String wechat;

    @TableField("style_tags")
    // 偏好风格标签，逗号分隔
    private String styleTags;

    @TableField("shoot_types")
    // 常拍类型，逗号分隔
    private String shootTypes;

    @TableField("special_note")
    // 特殊说明
    private String specialNote;

    // 1 线上注册 / 2 线下录入
    private Integer source;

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

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public String getWechat() {
        return wechat;
    }

    public void setWechat(String wechat) {
        this.wechat = wechat;
    }

    public String getStyleTags() {
        return styleTags;
    }

    public void setStyleTags(String styleTags) {
        this.styleTags = styleTags;
    }

    public String getShootTypes() {
        return shootTypes;
    }

    public void setShootTypes(String shootTypes) {
        this.shootTypes = shootTypes;
    }

    public String getSpecialNote() {
        return specialNote;
    }

    public void setSpecialNote(String specialNote) {
        this.specialNote = specialNote;
    }

    public Integer getSource() {
        return source;
    }

    public void setSource(Integer source) {
        this.source = source;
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
