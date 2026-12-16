package com.photostudio.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PRD 表4-3 状态定义与表4-4 状态转换表（T1–T10）的单元测试。
 */
class OrderStatusTest {

    @DisplayName("表4-4：T1–T10 全部合法转换")
    @ParameterizedTest(name = "T{index}: {0} -> {1}")
    @CsvSource({
            "10, 20",   // T1 审核通过
            "10, 90",   // T2 驳回
            "10, 91",   // T3 客户取消
            "10, 91",   // T4 超时自动取消
            "20, 91",   // T5 客户取消
            "20, 91",   // T6 管理员取消
            "20, 30",   // T7 标记已拍摄
            "30, 40",   // T8 登记选片完成
            "40, 50",   // T9 登记交付
            "50, 60"    // T10 提交评价
    })
    void legalTransitions(int from, int to) {
        assertTrue(OrderStatus.canTransit(from, to), from + " -> " + to + " 应为合法转换");
    }

    @DisplayName("表4-4 未列出的组合一律非法")
    @ParameterizedTest(name = "{0} -> {1} 非法")
    @CsvSource({
            "30, 20",   // 不能从已拍摄回退到已确认
            "20, 10",   // 不能回退到待审核
            "40, 30",
            "50, 40",
            "60, 50",   // 终态不可再变
            "90, 20",   // 已驳回不能重新审核
            "91, 60",   // 已取消不能评价
            "20, 90",   // 已确认不能直接驳回
            "10, 30",   // 不能跳过审核
            "10, 40",
            "10, 50",
            "10, 60",
            "20, 40",
            "20, 50",
            "30, 50",
            "30, 60",
            "40, 60",
            "99, 20"
    })
    void illegalTransitions(int from, int to) {
        assertFalse(OrderStatus.canTransit(from, to), from + " -> " + to + " 应为非法转换");
    }

    @Test
    @DisplayName("终态 60/90/91 不允许任何出边")
    void terminalStates() {
        for (int to : new int[]{10, 20, 30, 40, 50, 60, 90, 91}) {
            assertFalse(OrderStatus.canTransit(60, to));
            assertFalse(OrderStatus.canTransit(90, to));
            assertFalse(OrderStatus.canTransit(91, to));
        }
    }

    @Test
    @DisplayName("表4-3：占用档期的状态为 10/20/30/40/50/60")
    void occupiesSlot() {
        for (int code : new int[]{10, 20, 30, 40, 50, 60}) {
            assertTrue(OrderStatus.occupiesSlot(code), code + " 应占用档期");
        }
        assertFalse(OrderStatus.occupiesSlot(90));
        assertFalse(OrderStatus.occupiesSlot(91));
    }

    @Test
    @DisplayName("Q7：有效订单只算待审核与已确认")
    void countsAsActive() {
        assertTrue(OrderStatus.countsAsActive(10));
        assertTrue(OrderStatus.countsAsActive(20));
        for (int code : new int[]{30, 40, 50, 60, 90, 91}) {
            assertFalse(OrderStatus.countsAsActive(code));
        }
    }

    @Test
    @DisplayName("表4-3：状态名称")
    void labels() {
        assertEquals("待审核", OrderStatus.labelOf(10));
        assertEquals("已确认", OrderStatus.labelOf(20));
        assertEquals("已拍摄", OrderStatus.labelOf(30));
        assertEquals("选片完成", OrderStatus.labelOf(40));
        assertEquals("已交付", OrderStatus.labelOf(50));
        assertEquals("已评价", OrderStatus.labelOf(60));
        assertEquals("已驳回", OrderStatus.labelOf(90));
        assertEquals("已取消", OrderStatus.labelOf(91));
        assertEquals("未知状态", OrderStatus.labelOf(7));
    }
}
