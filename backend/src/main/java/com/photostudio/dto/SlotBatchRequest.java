package com.photostudio.dto;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;


public class SlotBatchRequest {

    @jakarta.validation.constraints.NotNull(message = "请选择开始日期")
    private LocalDate startDate;

    @jakarta.validation.constraints.NotNull(message = "请选择结束日期")
    private LocalDate endDate;

    @jakarta.validation.constraints.NotEmpty(message = "请至少选择一个时段")
    private List<String> periods;

    private LocalTime amStart;

    private LocalTime amEnd;

    private LocalTime pmStart;

    private LocalTime pmEnd;

    @jakarta.validation.constraints.NotEmpty(message = "请至少选择一位摄影师")
    private List<Long> photographerIds;

    private List<Integer> excludeWeekdays;

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public List<String> getPeriods() {
        return periods;
    }

    public void setPeriods(List<String> periods) {
        this.periods = periods;
    }

    public LocalTime getAmStart() {
        return amStart;
    }

    public void setAmStart(LocalTime amStart) {
        this.amStart = amStart;
    }

    public LocalTime getAmEnd() {
        return amEnd;
    }

    public void setAmEnd(LocalTime amEnd) {
        this.amEnd = amEnd;
    }

    public LocalTime getPmStart() {
        return pmStart;
    }

    public void setPmStart(LocalTime pmStart) {
        this.pmStart = pmStart;
    }

    public LocalTime getPmEnd() {
        return pmEnd;
    }

    public void setPmEnd(LocalTime pmEnd) {
        this.pmEnd = pmEnd;
    }

    public List<Long> getPhotographerIds() {
        return photographerIds;
    }

    public void setPhotographerIds(List<Long> photographerIds) {
        this.photographerIds = photographerIds;
    }

    public List<Integer> getExcludeWeekdays() {
        return excludeWeekdays;
    }

    public void setExcludeWeekdays(List<Integer> excludeWeekdays) {
        this.excludeWeekdays = excludeWeekdays;
    }

}
