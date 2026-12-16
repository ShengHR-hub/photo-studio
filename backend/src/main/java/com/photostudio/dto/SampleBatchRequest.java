package com.photostudio.dto;

import java.util.List;


public class SampleBatchRequest {

    @jakarta.validation.constraints.NotEmpty(message = "请至少上传一张样片")
    @jakarta.validation.Valid
    private List<SampleSaveRequest> items;

    public List<SampleSaveRequest> getItems() {
        return items;
    }

    public void setItems(List<SampleSaveRequest> items) {
        this.items = items;
    }

}
