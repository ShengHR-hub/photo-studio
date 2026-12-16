package com.photostudio.dto;

import java.math.BigDecimal;


public class PackageSaveRequest {

    @jakarta.validation.constraints.NotNull(message = "请选择套餐类型")
    private Long categoryId;

    @jakarta.validation.constraints.NotBlank(message = "请输入套餐名称")
    @jakarta.validation.constraints.Size(min = 2, max = 30, message = "套餐名称需为 2-30 个字符")
    private String name;

    @jakarta.validation.constraints.NotBlank(message = "请上传封面图")
    @jakarta.validation.constraints.Size(max = 255, message = "封面路径过长")
    private String cover;

    @jakarta.validation.constraints.NotNull(message = "请输入价格")
    @jakarta.validation.constraints.DecimalMin(value = "0.01", message = "价格需在 0.01-99999.99 元之间")
    @jakarta.validation.constraints.DecimalMax(value = "99999.99", message = "价格需在 0.01-99999.99 元之间")
    @jakarta.validation.constraints.Digits(integer = 5, fraction = 2, message = "价格最多保留两位小数")
    private BigDecimal price;

    @jakarta.validation.constraints.DecimalMin(value = "0.00", message = "定金不能为负")
    @jakarta.validation.constraints.Digits(integer = 5, fraction = 2, message = "定金最多保留两位小数")
    private BigDecimal deposit;

    @jakarta.validation.constraints.NotNull(message = "请输入服装套数")
    @jakarta.validation.constraints.Min(value = 1, message = "服装套数需为 1-20")
    @jakarta.validation.constraints.Max(value = 20, message = "服装套数需为 1-20")
    private Integer outfitCount;

    @jakarta.validation.constraints.NotNull(message = "请输入精修张数")
    @jakarta.validation.constraints.Min(value = 1, message = "精修张数需为 1-200")
    @jakarta.validation.constraints.Max(value = 200, message = "精修张数需为 1-200")
    private Integer retouchCount;

    @jakarta.validation.constraints.Min(value = 0, message = "底片数量需为 0-2000")
    @jakarta.validation.constraints.Max(value = 2000, message = "底片数量需为 0-2000")
    private Integer negativeCount;

    @jakarta.validation.constraints.Size(max = 30, message = "拍摄时长说明不超过 30 字")
    private String durationDesc;

    @jakarta.validation.constraints.NotNull(message = "请输入适用人数")
    @jakarta.validation.constraints.Min(value = 1, message = "适用人数需为 1-10")
    @jakarta.validation.constraints.Max(value = 10, message = "适用人数需为 1-10")
    private Integer maxPeople;

    @jakarta.validation.constraints.NotBlank(message = "请填写服务内容")
    @jakarta.validation.constraints.Size(max = 2000, message = "服务内容不超过 2000 字")
    private String content;

    @jakarta.validation.constraints.Size(max = 500, message = "预约须知不超过 500 字")
    private String notice;

    @jakarta.validation.constraints.Min(value = 0, message = "参数不合法")
    @jakarta.validation.constraints.Max(value = 1, message = "参数不合法")
    private Integer isRecommend;

    @jakarta.validation.constraints.Min(value = 0, message = "排序号不能为负")
    private Integer sort;

    @jakarta.validation.constraints.Min(value = 0, message = "状态不合法")
    @jakarta.validation.constraints.Max(value = 1, message = "状态不合法")
    private Integer status;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getDeposit() {
        return deposit;
    }

    public void setDeposit(BigDecimal deposit) {
        this.deposit = deposit;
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

    public String getDurationDesc() {
        return durationDesc;
    }

    public void setDurationDesc(String durationDesc) {
        this.durationDesc = durationDesc;
    }

    public Integer getMaxPeople() {
        return maxPeople;
    }

    public void setMaxPeople(Integer maxPeople) {
        this.maxPeople = maxPeople;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getNotice() {
        return notice;
    }

    public void setNotice(String notice) {
        this.notice = notice;
    }

    public Integer getIsRecommend() {
        return isRecommend;
    }

    public void setIsRecommend(Integer isRecommend) {
        this.isRecommend = isRecommend;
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
