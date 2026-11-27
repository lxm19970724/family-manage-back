# ninja3-family-manage 后端

家族管理系统后端（业务域）。对应前端 `F:/workItem/ninja3-family-manage`。

## 架构定位

- **服务平台后台**（`F:/javaProject/dream-gatherer-service-platform-backage`）是「身份与订阅的权威源」：账号密码、套餐、到期日、续费流水。
- **本后端是家族业务域**：成员、变动、深渊战报、积分、兑换、公告动态、审计，按 `tenantId` 严格隔离。
- 本库 `t_tenant.plan/seats/expire_at/status` 是服务平台的**冗余快照**，真值在平台。`SubscriptionGuard` 在每次请求判定到期，登录时也判定；生产环境开启 `platform.subscription-check` 后应改为向平台实时复核。

## 技术栈

Spring Boot 3.3.5 / JDK 21 / MyBatis-Plus 3.5.7 / MySQL 8 / jjwt 0.12.6。端口 **8081**，数据库 `ninja3_family`。

## 快速启动

```bash
# 1. 建库建表（MySQL root 密码以 application.yml 为准）
mysql -uroot -p < src/main/resources/db/schema.sql

# 2. 启动（首次启动自动写入演示种子数据，幂等）
mvnw.cmd spring-boot:run
# 或 java -jar target/ninja3-family-manage-0.0.1-SNAPSHOT.jar
```

首次启动写入种子：1 个家族 T001、100 名成员、5 个登录账号、1 份 100 行深渊战报、积分规则、兑换商品、公告动态。登录演示密码统一为 `Xy@2026#seed`。

演示账号（对应前端 LOGIN_ROLE_SEEDS）：

| 账号 | 角色 | 落地页 |
|---|---|---|
| 429108139 | admin（租户管理员） | /admin-home |
| 715805542 | leader（族长） | /dashboard |
| 610466469 | elder（长老） | /dashboard |
| 200116265 | member（成员） | /my-overview |
| dev@xingyuan | admin（平台分发账号，积分/兑换被拦截） | /admin-home |

## 到期拦截（关键业务）

- 登录时 `AuthService.login` 调 `SubscriptionGuard.assertActive`：`status∈{expired,locked}` 或 `expireAt < 今天` → 返回 `HTTP 403 / code 4021 / "套餐已到期，请联系家族续费后登录"`。
- 每个 `/api/**` 请求经 `AuthInterceptor` 再次判定，会话中途到期也会被拦。
- 前端据 `code 4021` 显示续费提示并跳转 `/subscription`。

## 权限模型

后端 `security/AccessControl` 与前端 `stores/session.ts` 的 `ACCESS` 矩阵严格一致；`PermissionService` 在写接口上做权威判定：

- 角色→页面矩阵；
- 积分/兑换页（`POINT_PAGES`）需家族显式授权（`tenant_config.point_roles`）；
- 平台分发账号（`distributed_accounts`）一律禁止积分/兑换，无论角色。

权限配置实时从库读取，不固化在 JWT。

## 接口一览（基线路径 `/api`，统一响应 `{code,data,message}`，code=0 成功）

认证：
- `POST /auth/login` `{account,password}` → `{token,...}`（免鉴权）
- `GET /auth/me`、`POST /auth/logout`、`GET /auth/health`（health 免鉴权）

成员：
- `GET /members?q=&role=&status=&pointsDesc=&page=&size=`
- `GET /members/{id}`、`GET /me`（当前成员完整档案）
- `POST /members/{id}/appoint` `{role,operator}`
- `POST /members/{id}/title` `{title,operator}`
- `POST /members/import-diff` `{addNames[],removeIds[],operator}`（100 人上限服务端强校验）

变动/导入/审计/权限：
- `GET /changes?type=&keyword=`、`GET /imports?type=`
- `GET /audit?role=&keyword=`、`GET /permissions/matrix`

深渊：
- `GET /abyss/reports/latest`、`GET /abyss/settlements/{week}`
- `POST /abyss/settle` `{week,operator,createMissing}`（唯一索引 + 事务保证幂等）

积分：
- `GET /point-rules`、`PATCH /point-rules/{id}` `{enabled}`
- `GET /points/ledger?keyword=&page=&size=`
- `POST /points/adjust` `{memberIds[],amount,reason,operator}`
- `POST /points/ledger/check`

兑换：
- `GET/POST /reward-items`、`PUT /reward-items/{id}`、`PATCH /reward-items/{id}/status`、`DELETE /reward-items/{id}`
- `GET /redemptions?status=&keyword=&page=&size=`
- `POST /redemptions/{id}/review` `{action:approve|reject|fulfill,operator}`（状态机守卫 + 冻结/扣减事务）
- `POST /redeem` `{memberId,itemId,contact,note}`、`GET /me/redemptions?status=`

内容：
- `GET /announcements?status=&kind=&page=&size=`、`POST /announcements`、`PATCH /announcements/{id}/pin`
- `GET /moments?page=&size=`、`POST /moments/{id}/moderate` `{approved}`
- `POST /me/moments` `{text}`、`POST /me/moments/{id}/like`、`POST /me/moments/{id}/comments` `{text}`

租户/订阅/设置：
- `GET /tenant`、`GET /tenant/config`、`PATCH /tenant` `{name,leader,motto}`
- `PATCH /tenant/permissions` `{pointRoles[],distributedAccounts[]}`
- `POST /tenant/titles` `{name,color,description}`、`DELETE /tenant/titles/{id}`
- `GET /tenant/subscription`、`POST /tenant/subscription/renew` `{plan,months}`

聚合：
- `GET /dashboard`、`GET /admin/dashboard`、`GET /me/overview`

地区：
- `GET /region/tree`（免鉴权）、`PUT /me/region` `{province,city,district}`

## 前端对接说明

前端当前是纯 mock（`src/mock` + `useDemo()`）。对接时：把 `src/services/*.ts` 的函数体替换为 `fetch('/api/...', {headers:{Authorization:'Bearer '+token}})`，响应取 `data` 字段；`login` 用 `/auth/login` 返回的 `token/role/homePath` 写入 `session`；所有页面 `find(account)/find by UID` 改为统一读 `GET /me`。字段命名差异：`description↔desc`、`nameDisplay`、`limitCount↔limit`、`rowCount↔rows`、`apt timeline` 等已在实体层对齐，个别差异见 `README` 接口段。

## 验证记录

- `mvn -DskipTests compile` / `package`：通过。
- 启动 + 种子数据：100 成员 / 5 账号 / 1 战报 / 1 规则 / 4 商品。
- 登录成功、`/api/me`、dashboard、members 分页、rules、rewards、战报 100 行：均返回 code=0。
- 套餐到期：改为过去日期后登录返回 `4021`；恢复后成功。
- 战报结算：首次成功发积分，二次返回"已结算"（幂等）。
- 分发账号 dev@xingyuan 访问积分：HTTP 403。
