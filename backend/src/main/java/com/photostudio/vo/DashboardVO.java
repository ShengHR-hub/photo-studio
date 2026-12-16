package com.photostudio.vo;

import java.util.List;


public class DashboardVO {

    private Long pendingCount;

    private Long weekShootCount;

    private Long waitSelectCount;

    private Long waitDeliverCount;

    private Long monthNewOrders;

    private Long monthCompletedOrders;

    private List<OrderVO> todayOrders;

    private List<OrderVO> tomorrowOrders;

    private List<OrderVO> pendingOrders;

    private List<NameCountVO> categoryShare;

    private List<DateCountVO> trend30;

    public Long getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(Long pendingCount) {
        this.pendingCount = pendingCount;
    }

    public Long getWeekShootCount() {
        return weekShootCount;
    }

    public void setWeekShootCount(Long weekShootCount) {
        this.weekShootCount = weekShootCount;
    }

    public Long getWaitSelectCount() {
        return waitSelectCount;
    }

    public void setWaitSelectCount(Long waitSelectCount) {
        this.waitSelectCount = waitSelectCount;
    }

    public Long getWaitDeliverCount() {
        return waitDeliverCount;
    }

    public void setWaitDeliverCount(Long waitDeliverCount) {
        this.waitDeliverCount = waitDeliverCount;
    }

    public Long getMonthNewOrders() {
        return monthNewOrders;
    }

    public void setMonthNewOrders(Long monthNewOrders) {
        this.monthNewOrders = monthNewOrders;
    }

    public Long getMonthCompletedOrders() {
        return monthCompletedOrders;
    }

    public void setMonthCompletedOrders(Long monthCompletedOrders) {
        this.monthCompletedOrders = monthCompletedOrders;
    }

    public List<OrderVO> getTodayOrders() {
        return todayOrders;
    }

    public void setTodayOrders(List<OrderVO> todayOrders) {
        this.todayOrders = todayOrders;
    }

    public List<OrderVO> getTomorrowOrders() {
        return tomorrowOrders;
    }

    public void setTomorrowOrders(List<OrderVO> tomorrowOrders) {
        this.tomorrowOrders = tomorrowOrders;
    }

    public List<OrderVO> getPendingOrders() {
        return pendingOrders;
    }

    public void setPendingOrders(List<OrderVO> pendingOrders) {
        this.pendingOrders = pendingOrders;
    }

    public List<NameCountVO> getCategoryShare() {
        return categoryShare;
    }

    public void setCategoryShare(List<NameCountVO> categoryShare) {
        this.categoryShare = categoryShare;
    }

    public List<DateCountVO> getTrend30() {
        return trend30;
    }

    public void setTrend30(List<DateCountVO> trend30) {
        this.trend30 = trend30;
    }

}
