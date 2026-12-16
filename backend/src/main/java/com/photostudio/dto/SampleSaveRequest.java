package com.photostudio.dto;


public class SampleSaveRequest {

    @jakarta.validation.constraints.NotBlank(message = "请上传样片图片")
    @jakarta.validation.constraints.Size(max = 255, message = "图片路径过长")
    private String url;

    @jakarta.validation.constraints.Size(max = 30, message = "标题不超过 30 字")
    private String title;

    @jakarta.validation.constraints.Min(value = 0, message = "参数不合法")
    @jakarta.validation.constraints.Max(value = 1, message = "参数不合法")
    private Integer isFeatured;

    @jakarta.validation.constraints.Min(value = 0, message = "排序号不能为负")
    private Integer sort;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getIsFeatured() {
        return isFeatured;
    }

    public void setIsFeatured(Integer isFeatured) {
        this.isFeatured = isFeatured;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

}
