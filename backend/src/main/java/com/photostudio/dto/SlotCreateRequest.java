package com.photostudio.dto;

import java.time.LocalDate;
import java.time.LocalTime;


public class SlotCreateRequest {

    @jakarta.validation.constraints.NotNull(message = "请选择拍摄日期")
    private LocalDate shootDate;

    @jakarta.validation.constraints.NotBlank(message = "请选择时段")
    @jakarta.validation.constraints.Pattern(regexp = "^(AM|PM)$", message = "时段只能是 AM 或 PM")
    private String period;

    @jakarta.validation.constraints.NotNull(message = "请填写开始时间")
    private LocalTime startTime;

    @jakarta.validation.constraints.NotNull(message = "请填写结束时间")
    private LocalTime endTime;

    @jakarta.validation.constraints.NotNull(message = "请选择摄影师")
    private Long photographerId;

    @jakarta.validation.constraints.Size(max = 100, message = "备注不超过 100 字")
    private String remark;

    public LocalDate getShootDate() {
        return shootDate;
    }

    public void setShootDate(LocalDate shootDate) {
        this.shootDate = shootDate;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Long getPhotographerId() {
        return photographerId;
    }

    public void setPhotographerId(Long photographerId) {
        this.photographerId = photographerId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

}
