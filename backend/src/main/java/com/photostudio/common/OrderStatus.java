package com.photostudio.common;

import java.util.Map;
import java.util.Set;

/**
 * 订单状态机（PRD 5.4）。
 * 允许的迁移：10→20/90/91，20→30/91，30→40，40→50，50→60；60/90/91 为终态。
 */
public enum OrderStatus {

    PENDING(10, "待审核"),
    CONFIRMED(20, "已确认"),
    SHOT(30, "已拍摄"),
    SELECTED(40, "选片完成"),
    DELIVERED(50, "已交付"),
    REVIEWED(60, "已评价"),
    REJECTED(90, "已驳回"),
    CANCELLED(91, "已取消");

    private static final Map<Integer, Set<Integer>> TRANSITIONS = Map.of(
            10, Set.of(20, 90, 91),
            20, Set.of(30, 91),
            30, Set.of(40),
            40, Set.of(50),
            50, Set.of(60),
            60, Set.of(),
            90, Set.of(),
            91, Set.of()
    );

    private final int code;
    private final String label;

    OrderStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static boolean canTransit(int from, int to) {
        return TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    public static String labelOf(int code) {
        for (OrderStatus s : values()) {
            if (s.code == code) {
                return s.label;
            }
        }
        return "未知状态";
    }

    /** 占用档期的有效订单状态 */
    public static boolean occupiesSlot(int code) {
        return code == 10 || code == 20 || code == 30 || code == 40 || code == 50 || code == 60;
    }

    /** 计入 Q7「有效订单数」的状态：待审核 + 已确认 */
    public static boolean countsAsActive(int code) {
        return code == 10 || code == 20;
    }
}
