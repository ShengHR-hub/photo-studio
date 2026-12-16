package com.photostudio.vo;

import java.util.List;


public class PhotographerVO {

    private Long id;

    private String name;

    private String avatar;

    private String title;

    private String specialty;

    private String specialtyNames;

    private Integer years;

    private String intro;

    private Integer sort;

    private Integer status;

    private List<String> sampleUrls;

    private Integer futureBookedCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public String getSpecialtyNames() {
        return specialtyNames;
    }

    public void setSpecialtyNames(String specialtyNames) {
        this.specialtyNames = specialtyNames;
    }

    public Integer getYears() {
        return years;
    }

    public void setYears(Integer years) {
        this.years = years;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public List<String> getSampleUrls() {
        return sampleUrls;
    }

    public void setSampleUrls(List<String> sampleUrls) {
        this.sampleUrls = sampleUrls;
    }

    public Integer getFutureBookedCount() {
        return futureBookedCount;
    }

    public void setFutureBookedCount(Integer futureBookedCount) {
        this.futureBookedCount = futureBookedCount;
    }

}
