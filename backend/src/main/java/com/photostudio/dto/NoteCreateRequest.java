package com.photostudio.dto;


public class NoteCreateRequest {

    private Long orderId;

    @jakarta.validation.constraints.NotNull(message = "请选择沟通方式")
    @jakarta.validation.constraints.Min(value = 1, message = "沟通方式不合法")
    @jakarta.validation.constraints.Max(value = 4, message = "沟通方式不合法")
    private Integer channel;

    @jakarta.validation.constraints.NotBlank(message = "请填写沟通内容")
    @jakarta.validation.constraints.Size(min = 5, max = 500, message = "沟通内容需为 5-500 字")
    private String content;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Integer getChannel() {
        return channel;
    }

    public void setChannel(Integer channel) {
        this.channel = channel;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

}
