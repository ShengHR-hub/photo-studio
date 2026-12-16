package com.photostudio.common;

import java.time.LocalDate;

/**
 * 档期的界面显示状态（PRD 4.2 表4-2）。
 * 存储只有三态（0 空闲 / 1 已占用 / 2 停用），显示状态由存储状态、占用订单状态和日期共同决定。
 */
public enum SlotDisplayState {

    AVAILABLE("可预约"),
    PENDING("待审核"),
    CONFIRMED("已确认"),
    FULL("已约满"),
    CLOSED("已关闭");

    private final String label;

    SlotDisplayState(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * @param storedStatus  存储状态 0/1/2
     * @param orderStatus   占用订单的状态，档期空闲时传 null
     * @param shootDate     拍摄日期
     * @param bookableFrom  可预约窗口起（含），通常为明天
     * @param bookableTo    可预约窗口止（含）
     * @param clientView    true 客户端视角（不暴露待审核/已确认），false 管理端视角
     */
    public static SlotDisplayState of(int storedStatus, Integer orderStatus, LocalDate shootDate,
                                      LocalDate bookableFrom, LocalDate bookableTo, boolean clientView) {
        if (storedStatus == 2) {
            return CLOSED;
        }
        if (storedStatus == 1) {
            if (orderStatus != null && orderStatus == 10) {
                return clientView ? FULL : PENDING;
            }
            if (orderStatus != null && orderStatus == 20) {
                return clientView ? FULL : CONFIRMED;
            }
            // 已被已拍摄/已交付等历史订单占用，或占用订单已终结
            return CLOSED;
        }
        if (shootDate.isBefore(bookableFrom) || shootDate.isAfter(bookableTo)) {
            return CLOSED;
        }
        return AVAILABLE;
    }
}
