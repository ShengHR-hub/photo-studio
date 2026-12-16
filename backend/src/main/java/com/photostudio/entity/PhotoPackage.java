package com.photostudio.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 套餐 */
@TableName("photo_package")
public class PhotoPackage {

    @TableId(type = IdType.AUTO)
    // 主键
    private Long id;

    @TableField("category_id")
    // 所属类型 id
    private Long categoryId;

    // 套餐名称
    private String name;

    // 封面路径
    private String cover;

    // 价格（元）
    private BigDecimal price;

    // 定金（元），仅展示与线下登记参考
    private BigDecimal deposit;

    @TableField("outfit_count")
    // 服装套数
    private Integer outfitCount;

    @TableField("retouch_count")
    // 精修张数
    private Integer retouchCount;

    @TableField("negative_count")
    // 底片数量，0 表示不赠送
    private Integer negativeCount;

    @TableField("duration_desc")
    // 拍摄时长说明，如约 3 小时
    private String durationDesc;

    @TableField("max_people")
    // 适用人数
    private Integer maxPeople;

    // 服务内容
    private String content;

    // 预约须知
    private String notice;

    @TableField("is_recommend")
    // 1 首页推荐 / 0 否
    private Integer isRecommend;

    // 排序，越小越靠前
    private Integer sort;

    // 0 未上架 / 1 已上架
    private Integer status;

    @TableLogic
    // 逻辑删除标记，1 已删除
    private Integer deleted;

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

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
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
