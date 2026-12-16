package com.photostudio.dto;

import java.util.List;


public class ConfigUpdateRequest {

    @jakarta.validation.constraints.NotEmpty(message = "请提供要保存的参数")
    @jakarta.validation.Valid
    private List<ConfigItemRequest> items;

    public List<ConfigItemRequest> getItems() {
        return items;
    }

    public void setItems(List<ConfigItemRequest> items) {
        this.items = items;
    }

}
