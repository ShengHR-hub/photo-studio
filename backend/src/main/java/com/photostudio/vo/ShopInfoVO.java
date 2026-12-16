package com.photostudio.vo;


public class ShopInfoVO {

    private String name;

    private String phone;

    private String address;

    private Integer glassEnabled;

    private Integer bookableDays;

    private Integer cancelLimitHours;

    private Integer maxActiveOrders;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Integer getGlassEnabled() {
        return glassEnabled;
    }

    public void setGlassEnabled(Integer glassEnabled) {
        this.glassEnabled = glassEnabled;
    }

    public Integer getBookableDays() {
        return bookableDays;
    }

    public void setBookableDays(Integer bookableDays) {
        this.bookableDays = bookableDays;
    }

    public Integer getCancelLimitHours() {
        return cancelLimitHours;
    }

    public void setCancelLimitHours(Integer cancelLimitHours) {
        this.cancelLimitHours = cancelLimitHours;
    }

    public Integer getMaxActiveOrders() {
        return maxActiveOrders;
    }

    public void setMaxActiveOrders(Integer maxActiveOrders) {
        this.maxActiveOrders = maxActiveOrders;
    }

}
