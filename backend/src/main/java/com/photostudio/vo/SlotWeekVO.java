package com.photostudio.vo;

import java.time.LocalDate;
import java.util.List;

/** 档期周视图（F-ADM-05） */
public class SlotWeekVO {

    private LocalDate from;
    private LocalDate to;
    private List<PhotographerVO> photographers;
    private List<SlotVO> slots;
    private Integer availableCount;
    private Integer pendingCount;
    private Integer confirmedCount;
    private Integer closedCount;

    public LocalDate getFrom() {
        return from;
    }

    public void setFrom(LocalDate from) {
        this.from = from;
    }

    public LocalDate getTo() {
        return to;
    }

    public void setTo(LocalDate to) {
        this.to = to;
    }

    public List<PhotographerVO> getPhotographers() {
        return photographers;
    }

    public void setPhotographers(List<PhotographerVO> photographers) {
        this.photographers = photographers;
    }

    public List<SlotVO> getSlots() {
        return slots;
    }

    public void setSlots(List<SlotVO> slots) {
        this.slots = slots;
    }

    public Integer getAvailableCount() {
        return availableCount;
    }

    public void setAvailableCount(Integer availableCount) {
        this.availableCount = availableCount;
    }

    public Integer getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(Integer pendingCount) {
        this.pendingCount = pendingCount;
    }

    public Integer getConfirmedCount() {
        return confirmedCount;
    }

    public void setConfirmedCount(Integer confirmedCount) {
        this.confirmedCount = confirmedCount;
    }

    public Integer getClosedCount() {
        return closedCount;
    }

    public void setClosedCount(Integer closedCount) {
        this.closedCount = closedCount;
    }
}
