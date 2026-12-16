package com.photostudio.vo;

import java.math.BigDecimal;
import java.util.List;


public class PackageDetailVO {

    private PackageVO pkg;

    private String content;

    private String notice;

    private List<SampleVO> samples;

    private BigDecimal avgScore;

    private Integer reviewCount;

    private List<ReviewVO> reviews;

    public PackageVO getPkg() {
        return pkg;
    }

    public void setPkg(PackageVO pkg) {
        this.pkg = pkg;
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

    public List<SampleVO> getSamples() {
        return samples;
    }

    public void setSamples(List<SampleVO> samples) {
        this.samples = samples;
    }

    public BigDecimal getAvgScore() {
        return avgScore;
    }

    public void setAvgScore(BigDecimal avgScore) {
        this.avgScore = avgScore;
    }

    public Integer getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Integer reviewCount) {
        this.reviewCount = reviewCount;
    }

    public List<ReviewVO> getReviews() {
        return reviews;
    }

    public void setReviews(List<ReviewVO> reviews) {
        this.reviews = reviews;
    }

}
