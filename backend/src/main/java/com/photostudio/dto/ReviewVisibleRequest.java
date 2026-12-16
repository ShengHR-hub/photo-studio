package com.photostudio.dto;


public class ReviewVisibleRequest {

    @jakarta.validation.constraints.NotNull(message = "请指定可见状态")
    @jakarta.validation.constraints.Min(value = 0, message = "参数不合法")
    @jakarta.validation.constraints.Max(value = 1, message = "参数不合法")
    private Integer visible;

    @jakarta.validation.constraints.Size(max = 200, message = "隐藏原因不超过 200 字")
    private String hideReason;

    public Integer getVisible() {
        return visible;
    }

    public void setVisible(Integer visible) {
        this.visible = visible;
    }

    public String getHideReason() {
        return hideReason;
    }

    public void setHideReason(String hideReason) {
        this.hideReason = hideReason;
    }

}
