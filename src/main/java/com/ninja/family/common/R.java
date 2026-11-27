package com.ninja.family.common;

import lombok.Data;
import java.io.Serializable;

/** 统一响应体：与前端 MockResult { code, data, message } 对齐，code=0 成功 */
@Data
public class R<T> implements Serializable {
    private int code;
    private T data;
    private String message;

    public static <T> R<T> ok(T data) {
        R<T> r = new R<>();
        r.code = 0;
        r.data = data;
        r.message = "ok";
        return r;
    }

    public static <T> R<T> ok() {
        return ok(null);
    }

    public static <T> R<T> fail(int code, String message) {
        R<T> r = new R<>();
        r.code = code;
        r.message = message;
        return r;
    }

    /** 业务失败用 code=1，与前端 MockResult 一致；HTTP 状态由异常处理器映射 */
    public static <T> R<T> fail(String message) {
        return fail(1, message);
    }
}
