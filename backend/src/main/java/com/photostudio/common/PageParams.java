package com.photostudio.common;

/** 分页参数收敛：默认每页 10 条，单页最多 50 条（PRD 9.1） */
public final class PageParams {

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    private PageParams() {
    }

    public static long page(Long page) {
        return page == null || page < 1 ? 1 : page;
    }

    public static long size(Long size) {
        if (size == null || size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }
}
