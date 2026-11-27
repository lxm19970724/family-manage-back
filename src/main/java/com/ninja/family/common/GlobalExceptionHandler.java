package com.ninja.family.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<R<Void>> business(BusinessException e, HttpServletRequest req) {
        log.warn("业务异常 {} {} -> code={} msg={}", req.getMethod(), req.getRequestURI(), e.getCode(), e.getMessage());
        return ResponseEntity.status(e.getHttpStatus()).body(R.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<R<Void>> validation(Exception e) {
        String msg = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException v && v.getBindingResult().getFieldError() != null) {
            msg = v.getBindingResult().getFieldError().getDefaultMessage();
        }
        return ResponseEntity.badRequest().body(R.fail(4000, msg));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Void>> unexpected(Exception e, HttpServletRequest req) {
        log.error("未处理异常 {} {}", req.getMethod(), req.getRequestURI(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(R.fail(5000, "服务内部错误"));
    }
}
