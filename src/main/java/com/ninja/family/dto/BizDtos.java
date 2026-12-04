package com.ninja.family.dto;

import lombok.Data;
import java.util.List;

public class BizDtos {

    @Data
    public static class Result {
        private boolean ok = true;
        private String message;
        private Object data;
        public static Result of(boolean ok, String message) {
            Result r = new Result(); r.ok = ok; r.message = message; return r;
        }
    }

    @Data
    public static class AppointReq {
        private String role;
        private String operator;
    }

    @Data
    public static class TitleReq {
        private String title;
        private String operator;
    }

    @Data
    public static class ImportDiffReq {
        /** 新增成员：既兼容纯名字字符串，也接受 Excel 解析出的完整字段对象 */
        private List<Object> addNames;
        private List<String> removeIds;
        /** Excel 全表 UID（含已存在行），后端据此权威判定退出/恢复；为空时回退 removeIds */
        private List<String> allUids;
        private String operator;
        private String fileName;

        /** Excel「成员表」解析出的成员行；字段均可缺省，缺省时后端合成 */
        @Data
        public static class MemberImportRow {
            private String uid;          // Excel「UID」
            private String name;         // Excel「昵称」
            private String nameDisplay;  // 展示名
            private String role;         // 职位
            private String job;          // 职业
            private Integer level;       // 等级
            private String join;         // 加入时间 yyyy-MM-dd
            private String title;        // 称号
            private String team;         // 队伍
            private String province;
            private String city;
            private String district;
        }
    }

    @Data
    public static class AbyssImportReq {
        private String title;
        private String week;
        private String date;
        private String file;
        private String uploadedBy;
        private List<com.ninja.family.entity.AbyssReport.AbyssRow> rows;
    }

    /** 家族管理为战报行设置出勤报备标记（请假 / 未请假 / 取消标记） */
    @Data
    public static class LeaveMarkReq {
        private String uid;
        /** leave=已请假 / unexcused=未请假 / 空或 none=清除标记 */
        private String mark;
        private String operator;
    }

    @Data
    public static class SettleReq {
        private String week;
        /** 指定结算的战报 ID；为空时兼容旧逻辑取最近一期 */
        private String reportId;
        private String operator;
        private Boolean createMissing;
    }

    /** 家族管理维护加减分规则（新建/编辑，id 为空即新建） */
    @Data
    public static class PointRuleReq {
        private String id;
        private String name;
        private String description;
        private String type;
        private String cond;
        private String formula;
        private Integer points;
        private Integer cap;
        private Integer priority;
        private Boolean enabled;
        private Integer threshold;
        private List<com.ninja.family.entity.PointRule.Tier> tiers;
        private com.ninja.family.entity.PointRule.OverRule over;
    }

    @Data
    public static class AdjustPointsReq {
        private List<String> memberIds;
        private Integer amount;
        private String reason;
        private String operator;
    }

    @Data
    public static class RuleToggleReq {
        private Boolean enabled;
    }

    @Data
    public static class RewardItemReq {
        private String name;
        private String description;
        private Integer cost;
        private Integer stock;
        private Integer limitCount;
        private String status;
        private String glyph;
        private String g1;
        private String g2;
    }

    @Data
    public static class RedeemReq {
        private String memberId;
        private String itemId;
        private String contact;
        private String note;
    }

    @Data
    public static class ReviewReq {
        private String action;
        private String operator;
        private String reviewNote; // 审核说明/驳回原因
    }

    @Data
    public static class AnnouncementReq {
        private String title;
        private String content;
        private Boolean pinned;
        private String kind;
        /** 可见队伍ID：空=全家族；非空=仅该队成员与管理端可见 */
        private String teamId;
    }

    @Data
    public static class PinReq {
        private Boolean pinned;
    }

    @Data
    public static class ModerateReq {
        private Boolean approved;
    }

    @Data
    public static class MomentReq {
        private String text;
        /** 图片地址（本站 /api/files/moments/ 路径），最多 9 张；可与文本同时存在，也可仅图片 */
        private List<String> images;
    }

    @Data
    public static class CommentReq {
        private String text;
    }

    @Data
    public static class RegionReq {
        private String province;
        private String city;
        private String district;
        /** 地区选择器（入库行政区元数据）直接给出的 6 位 adcode；为空时回退按文本解析 */
        private String regionCode;
    }

    @Data
    public static class AvatarReq {
        /** 空字符串 = 恢复默认头像；preset:N = 内置预设；/api/files/avatars/... = 上传图片 */
        private String avatar;
    }

    @Data
    public static class SubscriptionReq {
        private String plan;
        private Integer months;
        /** 时长单位：day（天）/ month（月），默认 month */
        private String termUnit;
    }

    @Data
    public static class TenantSettingsReq {
        private String name;
        private String shortName;
        private String leader;
        private String avatar;
    }

    @Data
    public static class PermissionsReq {
        private List<String> pointRoles;
        private List<String> distributedAccounts;
    }

    @Data
    public static class AdminStatusReq {
        private String status;
    }

    /** 管理端新增/编辑加分项 */
    @Data
    public static class PointApplyItemReq {
        private String name;
        private String description;
        private Integer points;
        private String status;
        private Integer sortOrder;
    }

    /** 成员提交加分申请 */
    @Data
    public static class PointApplyReq {
        private String itemId;
        private String reason;
        /** 附件图片 URL（最多 3 张，来自 /me/point-applications/images 上传） */
        private java.util.List<String> attachments;
    }

    /** 管理端审核加分申请 */
    @Data
    public static class PointApplyReviewReq {
        private String action;   // approve / reject
        private String operator;
        private String reviewNote; // 审核说明/驳回原因
    }

    /** 管理端新增/编辑减分项 */
    @Data
    public static class PointDeductItemReq {
        private String name;
        private String description;
        private Integer points;
        private String status;
        private Integer sortOrder;
    }

    /** 管理员登记扣分（无需成员申请） */
    @Data
    public static class PointDeductReq {
        private String memberId;
        private String itemId;
        private String reason;
        private String operator;
    }

    /** 成员提交扣分申诉 */
    @Data
    public static class PointAppealReq {
        private String reason;
    }

    /** 管理员审核扣分申诉 */
    @Data
    public static class PointAppealReviewReq {
        private String action;   // approve=返还积分 / reject=维持扣分
        private String note;
        private String operator;
    }

    /** 成员对「管理员手动减分」流水发起申诉 */
    @Data
    public static class LedgerAppealReq {
        private String reason;
        private List<String> attachments;
    }

    /** 管理员审核手动减分流水的申诉 */
    @Data
    public static class LedgerAppealReviewReq {
        private String action;   // approve=返还积分 / reject=维持扣分
        private String note;
        private String operator;
    }

    /** 深渊排班：新增/编辑队伍 */
    @Data
    public static class TeamReq {
        private String name;
        private String note;
    }

    /** 深渊排班：批量分配成员到某队（成员按 id 传入，重叠队员自动从原队伍移除） */
    @Data
    public static class TeamAssignReq {
        private List<String> memberIds;
    }

    /** 深渊排班：设置队长 */
    @Data
    public static class TeamCaptainReq {
        private String memberId;
        /** 队长变动公告：前端预填默认文案、家族管理可修改；为空则用后端默认文案 */
        private String noticeTitle;
        private String noticeContent;
    }
}
