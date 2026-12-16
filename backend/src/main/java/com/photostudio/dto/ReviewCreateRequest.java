package com.photostudio.dto;


public class ReviewCreateRequest {

    @jakarta.validation.constraints.NotNull(message = "请为拍摄打分")
    @jakarta.validation.constraints.Min(value = 1, message = "评分范围 1-5")
    @jakarta.validation.constraints.Max(value = 5, message = "评分范围 1-5")
    private Integer shootScore;

    @jakarta.validation.constraints.NotNull(message = "请为交付服务打分")
    @jakarta.validation.constraints.Min(value = 1, message = "评分范围 1-5")
    @jakarta.validation.constraints.Max(value = 5, message = "评分范围 1-5")
    private Integer serviceScore;

    @jakarta.validation.constraints.NotBlank(message = "请填写评价内容")
    @jakarta.validation.constraints.Size(min = 10, max = 500, message = "评价内容需为 10-500 字")
    private String content;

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

}
