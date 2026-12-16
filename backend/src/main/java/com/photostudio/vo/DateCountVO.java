package com.photostudio.vo;

import java.time.LocalDate;


public class DateCountVO {

    private LocalDate date;

    private Long count;

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }

}
