package com.photostudio.dto;


public class CategorySaveRequest {

    @jakarta.validation.constraints.NotBlank(message = "请输入类型名称")
    @jakarta.validation.constraints.Size(min = 2, max = 20, message = "类型名称需为 2-20 个字符")
    private String name;

    @jakarta.validation.constraints.Size(max = 255, message = "图标路径过长")
    private String icon;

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

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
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
