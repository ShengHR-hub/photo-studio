package com.photostudio.dto;


public class ClientProfileUpdateRequest {

    @jakarta.validation.constraints.Size(max = 32, message = "昵称不超过 32 个字符")
    private String nickname;

    @jakarta.validation.constraints.Size(max = 255, message = "头像路径过长")
    private String avatar;

    @jakarta.validation.constraints.Size(min = 2, max = 20, message = "姓名需为 2-20 个字符")
    private String name;

    @jakarta.validation.constraints.Min(value = 0, message = "性别不合法")
    @jakarta.validation.constraints.Max(value = 2, message = "性别不合法")
    private Integer gender;

    @jakarta.validation.constraints.Size(max = 30, message = "微信号不超过 30 字符")
    private String wechat;

    @jakarta.validation.constraints.Size(max = 200, message = "偏好标签过长")
    private String styleTags;

    @jakarta.validation.constraints.Size(max = 200, message = "常拍类型过长")
    private String shootTypes;

    @jakarta.validation.constraints.Size(max = 200, message = "特殊说明不超过 200 字")
    private String specialNote;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

}
