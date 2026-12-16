package com.photostudio.dto;

import java.util.List;


public class SampleSortRequest {

    @jakarta.validation.constraints.NotEmpty(message = "请提供排序后的样片 id 列表")
    private List<Long> ids;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

}
