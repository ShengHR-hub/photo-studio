package com.photostudio.dto;


public class ConfigItemRequest {

    @jakarta.validation.constraints.NotBlank(message = "参数键不能为空")
    private String cfgKey;

    @jakarta.validation.constraints.NotNull(message = "参数值不能为空")
    private String cfgValue;

    public String getCfgKey() {
        return cfgKey;
    }

    public void setCfgKey(String cfgKey) {
        this.cfgKey = cfgKey;
    }

    public String getCfgValue() {
        return cfgValue;
    }

    public void setCfgValue(String cfgValue) {
        this.cfgValue = cfgValue;
    }

}
