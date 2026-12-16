package com.photostudio.dto;


public class ReviewReplyRequest {

    @jakarta.validation.constraints.NotBlank(message = "请填写回复内容")
    @jakarta.validation.constraints.Size(max = 300, message = "回复不超过 300 字")
    private String reply;

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

}
