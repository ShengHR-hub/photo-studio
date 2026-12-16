package com.photostudio.dto;


public class BannerSaveRequest {

    @jakarta.validation.constraints.Size(max = 50, message = "标题不超过 50 字")
    private String title;

    @jakarta.validation.constraints.NotBlank(message = "请上传轮播图")
    @jakarta.validation.constraints.Size(max = 255, message = "图片路径过长")
    private String image;

    @jakarta.validation.constraints.NotBlank(message = "请选择跳转类型")
    private String linkType;

    @jakarta.validation.constraints.Size(max = 255, message = "跳转目标过长")
    private String linkValue;

    @jakarta.validation.constraints.Min(value = 0, message = "排序号不能为负")
    private Integer sort;

    @jakarta.validation.constraints.Min(value = 0, message = "状态不合法")
    @jakarta.validation.constraints.Max(value = 1, message = "状态不合法")
    private Integer status;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public String getLinkType() {
        return linkType;
    }

    public void setLinkType(String linkType) {
        this.linkType = linkType;
    }

    public String getLinkValue() {
        return linkValue;
    }

    public void setLinkValue(String linkValue) {
        this.linkValue = linkValue;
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
