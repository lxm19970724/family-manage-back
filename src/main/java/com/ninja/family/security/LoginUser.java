package com.ninja.family.security;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 当前登录主体，存于 ThreadLocal */
@Data
@AllArgsConstructor
public class LoginUser {
    private String account;
    private String name;
    private String role;
    private String tenantId;
    private String memberId;
}
