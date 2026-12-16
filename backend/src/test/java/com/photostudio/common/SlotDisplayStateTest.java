package com.photostudio.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * PRD 4.2 表4-2 档期显示状态映射的单元测试。
 */
class SlotDisplayStateTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 3, 1);
    private static final LocalDate FROM = TODAY.plusDays(1);   // 明天起
    private static final LocalDate TO = TODAY.plusDays(30);

    @Test
    @DisplayName("status=0 且在可预约窗口内 → 可预约")
    void freeAndInWindow() {
        assertEquals(SlotDisplayState.AVAILABLE,
                SlotDisplayState.of(0, null, TODAY.plusDays(5), FROM, TO, false));
    }

    @Test
    @DisplayName("status=0 但已过期 → 已关闭（过期未约）")
    void freeButPast() {
        assertEquals(SlotDisplayState.CLOSED,
                SlotDisplayState.of(0, null, TODAY, FROM, TO, false));
        assertEquals(SlotDisplayState.CLOSED,
                SlotDisplayState.of(0, null, TODAY.minusDays(3), FROM, TO, false));
    }

    @Test
    @DisplayName("status=0 但超出 30 天窗口 → 已关闭")
    void freeButBeyondWindow() {
        assertEquals(SlotDisplayState.CLOSED,
                SlotDisplayState.of(0, null, TO.plusDays(1), FROM, TO, false));
    }

    @Test
    @DisplayName("窗口边界：明天与第 30 天都算在窗口内")
    void windowBoundaries() {
        assertEquals(SlotDisplayState.AVAILABLE, SlotDisplayState.of(0, null, FROM, FROM, TO, false));
        assertEquals(SlotDisplayState.AVAILABLE, SlotDisplayState.of(0, null, TO, FROM, TO, false));
    }

    @Test
    @DisplayName("status=2 停用 → 已关闭")
    void disabled() {
        assertEquals(SlotDisplayState.CLOSED,
                SlotDisplayState.of(2, null, TODAY.plusDays(5), FROM, TO, false));
    }

    @Test
    @DisplayName("status=1 且订单 10：管理端待审核，客户端已约满（Q17）")
    void pendingOrder() {
        assertEquals(SlotDisplayState.PENDING,
                SlotDisplayState.of(1, 10, TODAY.plusDays(5), FROM, TO, false));
        assertEquals(SlotDisplayState.FULL,
                SlotDisplayState.of(1, 10, TODAY.plusDays(5), FROM, TO, true));
    }

    @Test
    @DisplayName("status=1 且订单 20：管理端已确认，客户端已约满（Q17）")
    void confirmedOrder() {
        assertEquals(SlotDisplayState.CONFIRMED,
                SlotDisplayState.of(1, 20, TODAY.plusDays(5), FROM, TO, false));
        assertEquals(SlotDisplayState.FULL,
                SlotDisplayState.of(1, 20, TODAY.plusDays(5), FROM, TO, true));
    }

    @Test
    @DisplayName("status=1 且订单已终结（90/91）→ 已关闭")
    void terminalOrder() {
        assertEquals(SlotDisplayState.CLOSED,
                SlotDisplayState.of(1, 90, TODAY.plusDays(5), FROM, TO, false));
        assertEquals(SlotDisplayState.CLOSED,
                SlotDisplayState.of(1, 91, TODAY.plusDays(5), FROM, TO, false));
    }

    @Test
    @DisplayName("status=1 且订单为历史状态（30~60）→ 已关闭，不再开放预约")
    void historicalOrder() {
        for (int status : new int[]{30, 40, 50, 60}) {
            assertEquals(SlotDisplayState.CLOSED,
                    SlotDisplayState.of(1, status, TODAY.plusDays(5), FROM, TO, false));
        }
    }

    @Test
    @DisplayName("显示状态不单独存储：同一存储状态在不同订单状态下显示不同")
    void displayNotStored() {
        int stored = 1;
        assertEquals(SlotDisplayState.PENDING, SlotDisplayState.of(stored, 10, FROM, FROM, TO, false));
        assertEquals(SlotDisplayState.CONFIRMED, SlotDisplayState.of(stored, 20, FROM, FROM, TO, false));
        assertEquals(SlotDisplayState.CLOSED, SlotDisplayState.of(stored, 60, FROM, FROM, TO, false));
    }
}
