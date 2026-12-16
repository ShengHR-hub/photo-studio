package com.photostudio.common;

public class BizException extends RuntimeException {

    private final BizCode bizCode;

    public BizException(BizCode bizCode) {
        super(bizCode.getMsg());
        this.bizCode = bizCode;
    }

    public BizException(BizCode bizCode, String msg) {
        super(msg);
        this.bizCode = bizCode;
    }

    public BizCode getBizCode() {
        return bizCode;
    }
}
