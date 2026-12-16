package com.photostudio.dto;


public class OrderSelectRequest {

    @jakarta.validation.constraints.NotNull(message = "请填写选片张数")
    @jakarta.validation.constraints.Min(value = 0, message = "选片张数不能为负")
    @jakarta.validation.constraints.Max(value = 2000, message = "选片张数不超过 2000")
    private Integer selectedCount;

    @jakarta.validation.constraints.Min(value = 0, message = "加选张数不能为负")
    @jakarta.validation.constraints.Max(value = 2000, message = "加选张数不超过 2000")
    private Integer extraCount;

    @jakarta.validation.constraints.Size(max = 100, message = "加选费用说明不超过 100 字")
    private String extraFeeDesc;

    public Integer getSelectedCount() {
        return selectedCount;
    }

    public void setSelectedCount(Integer selectedCount) {
        this.selectedCount = selectedCount;
    }

    public Integer getExtraCount() {
        return extraCount;
    }

    public void setExtraCount(Integer extraCount) {
        this.extraCount = extraCount;
    }

    public String getExtraFeeDesc() {
        return extraFeeDesc;
    }

    public void setExtraFeeDesc(String extraFeeDesc) {
        this.extraFeeDesc = extraFeeDesc;
    }

}
