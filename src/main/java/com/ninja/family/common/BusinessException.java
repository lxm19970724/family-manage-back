package com.ninja.family.common;

import lombok.Getter;

/** 业务异常：携带业务码与 HTTP 状态 */
@Getter
public class BusinessException extends RuntimeException {
    private final int code;
    private final int httpStatus;

    public BusinessException(String message) {
        this(1, 400, message);
    }

    public BusinessException(int code, String message) {
        this(code, 400, message);
    }

    public BusinessException(int code, int httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    /** 套餐到期专用：前端据此提示"请联系续费" */
    public static BusinessException subscriptionExpired() {
        return new BusinessException(4021, 403, "套餐已到期，请联系家族续费后登录");
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException(4030, 403, message);
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(4040, 404, message);
    }
}
