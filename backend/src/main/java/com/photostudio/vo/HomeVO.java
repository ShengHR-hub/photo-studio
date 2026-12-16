package com.photostudio.vo;

import java.util.List;


public class HomeVO {

    private OrderVO ongoingOrder;

    private List<CategoryVO> categories;

    private List<PackageVO> recommended;

    private List<SampleVO> featuredSamples;

    private List<PhotographerVO> photographers;

    private List<SlotCalendarDayVO> upcomingSlots;

    private ShopInfoVO shop;

    private Integer unreadCount;

    public OrderVO getOngoingOrder() {
        return ongoingOrder;
    }

    public void setOngoingOrder(OrderVO ongoingOrder) {
        this.ongoingOrder = ongoingOrder;
    }

    public List<CategoryVO> getCategories() {
        return categories;
    }

    public void setCategories(List<CategoryVO> categories) {
        this.categories = categories;
    }

    public List<PackageVO> getRecommended() {
        return recommended;
    }

    public void setRecommended(List<PackageVO> recommended) {
        this.recommended = recommended;
    }

    public List<SampleVO> getFeaturedSamples() {
        return featuredSamples;
    }

    public void setFeaturedSamples(List<SampleVO> featuredSamples) {
        this.featuredSamples = featuredSamples;
    }

    public List<PhotographerVO> getPhotographers() {
        return photographers;
    }

    public void setPhotographers(List<PhotographerVO> photographers) {
        this.photographers = photographers;
    }

    public List<SlotCalendarDayVO> getUpcomingSlots() {
        return upcomingSlots;
    }

    public void setUpcomingSlots(List<SlotCalendarDayVO> upcomingSlots) {
        this.upcomingSlots = upcomingSlots;
    }

    public ShopInfoVO getShop() {
        return shop;
    }

    public void setShop(ShopInfoVO shop) {
        this.shop = shop;
    }

    public Integer getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(Integer unreadCount) {
        this.unreadCount = unreadCount;
    }

}
