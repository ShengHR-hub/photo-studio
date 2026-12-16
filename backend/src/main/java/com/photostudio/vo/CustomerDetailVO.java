package com.photostudio.vo;

import java.util.List;


public class CustomerDetailVO {

    private CustomerProfileVO profile;

    private List<OrderVO> orders;

    private List<NoteVO> notes;

    private List<ReviewVO> reviews;

    public CustomerProfileVO getProfile() {
        return profile;
    }

    public void setProfile(CustomerProfileVO profile) {
        this.profile = profile;
    }

    public List<OrderVO> getOrders() {
        return orders;
    }

    public void setOrders(List<OrderVO> orders) {
        this.orders = orders;
    }

    public List<NoteVO> getNotes() {
        return notes;
    }

    public void setNotes(List<NoteVO> notes) {
        this.notes = notes;
    }

    public List<ReviewVO> getReviews() {
        return reviews;
    }

    public void setReviews(List<ReviewVO> reviews) {
        this.reviews = reviews;
    }

}
