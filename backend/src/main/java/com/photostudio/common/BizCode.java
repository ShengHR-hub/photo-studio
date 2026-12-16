package com.photostudio.common;

/**
 * 业务码（PRD 附录 A.2）。
 * 40909 之后为本项目在 A.2 之外补充的码，用于前端区分具体提示，写入 README。
 */
public enum BizCode {

    SUCCESS(0, "成功"),
    PARAM_ERROR(400, "参数校验失败"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限或账号已禁用"),
    NOT_FOUND(404, "资源不存在"),
    SLOT_OCCUPIED(40901, "档期已被占用"),
    ORDER_STATUS_CHANGED(40902, "订单状态已变化"),
    PACKAGE_OFF_SHELF(40903, "套餐已下架"),
    SLOT_OUT_OF_RANGE(40904, "档期不在可预约范围"),
    ACTIVE_ORDER_LIMIT(40905, "有效订单数达到上限"),
    ORDER_REVIEWED(40906, "订单已评价"),
    SHOOT_TIME_NOT_REACHED(40907, "未到拍摄时间"),
    SLOT_BOOKED(40908, "档期已被预约，不能关闭或删除"),
    USERNAME_EXISTS(40909, "该账号已被注册"),
    OLD_PASSWORD_WRONG(40910, "原密码不正确"),
    CANCEL_NOT_ALLOWED(40911, "当前订单不可取消"),
    SLOT_DUPLICATE(40912, "档期已存在"),
    PACKAGE_NAME_DUPLICATE(40913, "同一类型下套餐名称重复"),
    CATEGORY_IN_USE(40914, "该类型下仍有套餐"),
    PHOTOGRAPHER_IN_USE(40915, "该摄影师仍有未完成的档期"),
    FILE_TYPE_NOT_ALLOWED(40916, "文件类型不合法"),
    ERROR(500, "系统繁忙，请稍后再试");

    private final int code;
    private final String msg;

    BizCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
