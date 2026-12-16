package com.photostudio.vo;

import java.time.LocalDate;


public class SlotCalendarDayVO {

    private LocalDate date;

    private Integer weekday;

    private String amState;

    private Integer amAvailable;

    private String pmState;

    private Integer pmAvailable;

    private Boolean bookable;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Integer getWeekday() {
        return weekday;
    }

    public void setWeekday(Integer weekday) {
        this.weekday = weekday;
    }

    public String getAmState() {
        return amState;
    }

    public void setAmState(String amState) {
        this.amState = amState;
    }

    public Integer getAmAvailable() {
        return amAvailable;
    }

    public void setAmAvailable(Integer amAvailable) {
        this.amAvailable = amAvailable;
    }

    public String getPmState() {
        return pmState;
    }

    public void setPmState(String pmState) {
        this.pmState = pmState;
    }

    public Integer getPmAvailable() {
        return pmAvailable;
    }

    public void setPmAvailable(Integer pmAvailable) {
        this.pmAvailable = pmAvailable;
    }

    public Boolean getBookable() {
        return bookable;
    }

    public void setBookable(Boolean bookable) {
        this.bookable = bookable;
    }

}
