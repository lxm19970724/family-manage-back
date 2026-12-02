package com.ninja.family.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

public class AuthDtos {
    @Data
    public static class LoginReq {
        @NotBlank(message = "账号不能为空")
        private String account;
        @NotBlank(message = "密码不能为空")
        private String password;
        private Boolean remember;
    }

    @Data
    public static class LoginVO {
        private String token;
        private String account;
        private String name;
        /** 家族名称：侧栏/顶栏展示用，取租户快照名 */
        private String familyName;
        private String role;
        /** 统一身份展示值（族长/副族长/长老/豪杰/精英/新锐/成员），为空时前端按 role 兜底 */
        private String identity;
        private String tenantId;
        private String memberId;
        /** 成员头像：preset:N 或 /api/files/avatars/...，空=默认渐变头像 */
        private String avatar;
        private String homePath;
        private String plan;
        private String expireAt;
        /** 省/市/区三级是否已录入完整 */
        private Boolean regionCompleted;
        /** 是否为分发平台账号（豁免地区强制录入） */
        private Boolean distributedAccount;
        /** 是否必须录入地区后才能使用系统（后端权威判定） */
        private Boolean regionRequired;
    }

    @Data
    public static class MeVO {
        private String account;
        private String name;
        /** 家族名称：侧栏/顶栏展示用，取租户快照名 */
        private String familyName;
        private String role;
        private String identity;
        private String tenantId;
        private String memberId;
        private String status;
        /** 成员头像：preset:N 或 /api/files/avatars/...，空=默认渐变头像 */
        private String avatar;
        /** 省/市/区三级是否已录入完整 */
        private Boolean regionCompleted;
        /** 是否为分发平台账号（豁免地区强制录入） */
        private Boolean distributedAccount;
        /** 是否必须录入地区后才能使用系统（后端权威判定） */
        private Boolean regionRequired;
    }
}
