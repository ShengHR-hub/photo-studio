package com.photostudio.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/** 订单状态日志 */
@TableName("order_status_log")
public class OrderStatusLog {

    @TableId(type = IdType.AUTO)
    // 主键
    private Long id;

    @TableField("order_id")
    // 订单 id
    private Long orderId;

    @TableField("from_status")
    // 变更前状态，提交时为空
    private Integer fromStatus;

    @TableField("to_status")
    // 变更后状态
    private Integer toStatus;

    // SUBMIT / APPROVE / REJECT / CANCEL / AUTO_CANCEL / SHOOT / SELECT / DELIVER / REVIEW / RESCHEDULE
    private String event;

    @TableField("operator_id")
    // 操作人 id，系统操作为空
    private Long operatorId;

    @TableField("operator_role")
    // CUSTOMER / ADMIN / SYSTEM
    private String operatorRole;

    // 说明，订单时间轴显示
    private String remark;

    @TableField("create_time")
    // 发生时间
    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Integer getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(Integer fromStatus) {
        this.fromStatus = fromStatus;
    }

    public Integer getToStatus() {
        return toStatus;
    }

    public void setToStatus(Integer toStatus) {
        this.toStatus = toStatus;
    }

    public String getEvent() {
        return event;
    }

    public void setEvent(String event) {
        this.event = event;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorRole() {
        return operatorRole;
    }

    public void setOperatorRole(String operatorRole) {
        this.operatorRole = operatorRole;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
