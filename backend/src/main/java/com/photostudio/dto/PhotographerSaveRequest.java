package com.photostudio.dto;


public class PhotographerSaveRequest {

    @jakarta.validation.constraints.NotBlank(message = "请输入姓名")
    @jakarta.validation.constraints.Size(min = 2, max = 20, message = "姓名需为 2-20 个字符")
    private String name;

    @jakarta.validation.constraints.NotBlank(message = "请上传头像")
    @jakarta.validation.constraints.Size(max = 255, message = "头像路径过长")
    private String avatar;

    @jakarta.validation.constraints.Size(max = 20, message = "头衔不超过 20 字")
    private String title;

    @jakarta.validation.constraints.Size(max = 100, message = "擅长类型过长")
    private String specialty;

    @jakarta.validation.constraints.Min(value = 0, message = "从业年限需为 0-50")
    @jakarta.validation.constraints.Max(value = 50, message = "从业年限需为 0-50")
    private Integer years;

    @jakarta.validation.constraints.Size(max = 500, message = "简介不超过 500 字")
    private String intro;

    @jakarta.validation.constraints.Min(value = 0, message = "排序号不能为负")
    private Integer sort;

    @jakarta.validation.constraints.Min(value = 0, message = "状态不合法")
    @jakarta.validation.constraints.Max(value = 1, message = "状态不合法")
    private Integer status;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public Integer getYears() {
        return years;
    }

    public void setYears(Integer years) {
        this.years = years;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

}
