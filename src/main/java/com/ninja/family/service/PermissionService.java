package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.common.BusinessException;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.TenantConfigMapper;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.LoginUser;
import com.ninja.family.security.VisitorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 后端权威权限判定：角色矩阵 + 家族积分权限 + 分发账号拦截。等价于前端 can()。 */
@Service
@RequiredArgsConstructor
public class PermissionService {
    private final TenantConfigMapper configMapper;

    /** 判定当前登录人是否有某页面权限；无权限抛 403 */
    public void require(String pageId) {
        LoginUser user = VisitorContext.current();
        if (user == null) throw new BusinessException(4010, 401, "未登录");
        if (!can(user, pageId)) throw BusinessException.forbidden("当前角色无权访问：" + pageId);
    }

    public boolean can(LoginUser user, String pageId) {
        if (!AccessControl.can(user.getRole(), pageId)) return false;
        if (AccessControl.isPointRelatedPage(pageId)) {
            TenantConfig cfg = configMapper.selectOne(
                    Wrappers.lambdaQuery(TenantConfig.class).eq(TenantConfig::getTenantId, user.getTenantId()));
            List<String> distributed = cfg == null ? null : cfg.getDistributedAccounts();
            // 平台分发账号一律不碰积分/兑换（权限不变）
            if (distributed != null && distributed.contains(user.getAccount())) return false;
            // 兑换/成员侧页面仍需家族显式授权；积分管理页对家族管理角色默认开放
            if (AccessControl.isPointPage(pageId) && AccessControl.POINT_CONFIG_ROLES.contains(user.getRole())) {
                List<String> pointRoles = cfg == null ? null : cfg.getPointRoles();
                return pointRoles != null && pointRoles.contains(user.getRole());
            }
        }
        return true;
    }
}
