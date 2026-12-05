# TaskHub —— Spring Boot 4 后台示例系统 · 设计文档

> 文档版本：v1.4 ｜ 编写日期：2026-12-05 ｜ 状态：**设计已落地，代码可运行并已推送 GitHub，已在 MySQL 8.4.9 与真实 GitHub API 上完成实测**
> 目标读者：想系统学一遍 Java 后端的企业后台示例工程
> 仓库地址：https://github.com/ZhSMM/taskhub

---

## 0.1 实现落地记录（设计与代码的差异说明）

工程已按本文档实现并验证通过（**103 个主源文件 + 7 个测试类，43 项测试全绿，44 项接口冒烟测试全过**，
GitHub Actions CI 已通过，**并已在真实 MySQL 8.4.9 与真实 GitHub API 上完成部署与集成验证**）。
实现过程中有 10 处与初稿不同，记录在此，避免「文档说一套、代码做一套」：

| 项 | 初稿设计 | 实际实现 | 原因 |
|---|---|---|---|
| Jackson 配置 | 计划新增 `config/JacksonConfig.java` | **未引入** | Jackson 3 的默认行为已满足需求（ISO-8601 时间、忽略未知字段），少一个配置类少一份心智负担 |
| `@EnableJpaAuditing` | 写在启动类上 | 独立为 `config/JpaAuditingConfig.java` | 写在启动类上会导致 `@WebMvcTest` 切片测试被迫加载 JPA 元模型，报 "JPA metamodel must not be empty" |
| 接口文档 | 计划用 springdoc-openapi | 已引入 `springdoc-openapi-starter-webmvc-ui` 3.2.1 | 验证过与 Boot 4.2 兼容，`/swagger-ui.html` 与 `/v3/api-docs` 均可用 |
| 建表 SQL | MySQL 方言（列内联 `COMMENT`） | 改成 **H2 / MySQL 通用写法** | H2 不认 MySQL 的列内联 COMMENT；索引用独立的 `CREATE INDEX` 语句 |
| 验证方式 | 计划写接口测试 | 增加 `scripts/smoke-test.ps1`（**44 项**） | 补一层「真实 HTTP 调用」验证，覆盖启动脚本之外的整条链路 |
| 常用框架 | 未纳入设计范围 | **新增 `modules/toolkit` 模块**，演示 7 个主流框架 | 见下方第 12 节 |
| CI 工具链 | 计划在 CI 里跑 `./mvnw` | 改用 runner 预装的 `mvn` | runner 镜像上的 `wget` 下载 Maven 发行版会静默失败；本地仍用 `./mvnw` |
| Lombok | 未提及 | **仍然不引入**，只在文档里讲清用法与取舍 | Lombok 靠注解处理器改写字节码，代码在 IDE 里「看不见」，对入门不友好 |
| **Flyway 依赖** | 以为 `spring-boot-starter-flyway` 就够 | **补加 `org.flywaydb:flyway-mysql`** | Flyway 10+ 把各数据库支持拆成独立模块；缺它连 MySQL 启动直接报 `Unsupported Database: MySQL 8.4`。**H2 跑不出来，只有真连 MySQL 才暴露**——见下方第 17 节 |
| **外部系统集成** | 未纳入设计范围 | **新增 `modules/github` 模块**，对接 GitHub REST + GraphQL + Webhook | 真实后台系统迟早要对接外部平台，这是最经典的例子；见下方第 18 节 |

此外新增了初稿没有的两项能力：**统一 traceId**（`common/web/TraceIdFilter.java` + MDC）
和**乐观锁冲突的 409 映射**（`GlobalExceptionHandler`）。

---

## 0. 一句话结论

用 **Spring Boot 4.2.0 + Java 21 + Maven + Spring MVC + Spring Data JPA + Spring Security 7(JWT) + Flyway + H2/MySQL** 做一个**单体分层架构**的「任务工单管理后台」，约 45 个 Java 文件，把企业后台开发里 90% 的通用能力（认证鉴权、CRUD、分页、校验、统一异常、审计日志、测试、可观测）一次性串起来，每个文件都带入门级中文注释。

---

## 1. 为什么选 Spring Boot（选型依据）

### 1.1 框架地位

Spring Boot 是 Java 后端事实上的主流框架：Spring 生态覆盖了从 Web 层到数据层的完整链路，国内绝大多数企业后台（电商、金融、OA、中后台管理系统）都建立在 Spring 生态之上，招聘要求里出现频率最高。相比 Quarkus / Micronaut / Helidon 这些新框架，Spring Boot 的优势是**资料最多、生态最全、企业落地最广**——对一个学习工程来说，这比"启动快 0.5 秒"重要得多。

### 1.2 版本现状（2026-12-03 核对官方来源）

| 版本线 | 最新版本 | 发布时间 | 开源支持截止 | 说明 |
|---|---|---|---|---|
| 4.2 | **4.2.0** | 2026-11-19 | 2027-12-31 | 当前最新 GA，本项目选用 |
| 4.1 | 4.1.3 | 2026-06-10 | 2027-07-31 | 仍在支持 |
| 4.0 | 4.0.10 | 2025-11-20 | 2026-12-31 | 仍在支持，即将结束 |
| 3.5 | 3.5.16 | 2025-05-22 | 已于 2026-06-30 结束 | 网上教程最多，但已无官方安全更新 |

> 结论：**用 4.2.0**。代价是网上大量教程还停留在 3.x，第 12 节专门列了 Boot 4 的差异清单，避免你照着老教程踩坑。

官方系统要求（Spring Boot 4.2.0）：Java 17+（最高兼容 Java 27）、Spring Framework 7.1.0+、Maven 3.6.3+ 或 Gradle 8.14+ / 9.x、内嵌 Tomcat 11 或 Jetty 12.1（Undertow 已被移除）。

### 1.3 本机环境核对结果（已实测）

| 项目 | 本机情况 | 结论 |
|---|---|---|
| `java -version`（PATH） | 17.0.13 LTS | 满足最低要求，但**建议显式切到 JDK 21** |
| Maven | 3.9.16（跑在 JDK 21 上） | ✅ 合格，选 Maven |
| Gradle | 8.13 | ❌ 低于 Spring Boot 4 要求的 8.14，**不用 Gradle** |
| 构建方式 | Maven | 理由同上 + 国内教程/企业更普遍 |

> 实施时会在项目根目录放 `mvnw`（Maven Wrapper），并把 `JAVA_HOME` 指向 `C:\Users\19114\DevTools\jdk-21`。

---

## 2. 技术栈清单

| 组件 | 选型 | 为什么这样选 | 可替换项 |
|---|---|---|---|
| 基础框架 | Spring Boot 4.2.0 | 主流、资料多、生态全 | — |
| 语言 | Java 21 (LTS) | Boot 4 推荐，支持虚拟线程、record、switch 模式匹配 | 17 亦可 |
| 构建 | Maven 3.9+ | 本机 Gradle 版本不达标；企业最通用 | Gradle 8.14+ |
| Web | `spring-boot-starter-webmvc` | Spring MVC + 内嵌 Tomcat 11 + JSON | WebFlux |
| JSON | Jackson 3（`tools.jackson.*`） | Boot 4 默认，已是长期方向 | — |
| 持久层 | Spring Data JPA + Hibernate 6 | 领域模型映射、Repository 省 SQL，适合学分层 | MyBatis-Plus |
| 数据库 | 开发：H2 内存库；生产：MySQL 8 | 零依赖即可跑；给出 MySQL profile | PostgreSQL |
| 表结构管理 | Flyway（`spring-boot-starter-flyway`） | 版本化 SQL，可回滚、团队可协作 | Liquibase |
| 迁移/安全 | Spring Security 7 + JWT（jjwt 0.12） | 后台系统必须登录鉴权；JWT 无状态易扩展 | Session / Spring Security 6 |
| 参数校验 | `spring-boot-starter-validation`（Jakarta Validation） | `@NotBlank`/`@Size` 声明式校验 | 手工校验 |
| 接口文档 | springdoc-openapi（Swagger UI） | 在线调试 + 自动生成文档 | — |
| 监控 | `spring-boot-starter-actuator` | 健康检查、指标 | — |
| 测试 | `spring-boot-starter-test` + `spring-boot-starter-webmvc-test` | JUnit 5 + Mockito + MockMvc | — |
| JSON 转换 | 手写 Converter（不引 MapStruct） | 看得见每一步，适合入门 | MapStruct |

**不引入 Lombok**：Lombok 的注解在 IDE 里是"看不见的代码"，对刚学 Java 的人反而增加理解成本。本工程全部使用**构造器注入 + record DTO**，依赖显式可见。

---

## 3. 业务需求与功能边界

**TaskHub = 任务工单管理后台**，是一个足够小又足够全的练习场。

| 模块 | 功能 | 教学点 |
|---|---|---|
| 认证 | 登录、登出、当前用户、刷新 Token | Security 过滤链、JWT、密码加密 |
| 用户 | 用户 CRUD、分页查询、改密码、启停用 | JPA 实体、逻辑删除、审计字段 |
| 角色 | 角色 CRUD、给用户分配角色 | 多对多关联、方法级权限 `@PreAuthorize` |
| 任务 | 工单 CRUD、状态流转、优先级、指派、评论 | 状态机、乐观锁、条件查询、事务 |
| 操作日志 | 记录谁在什么时候做了什么 | AOP 切面、请求上下文 |
| 系统 | 健康检查、接口文档 | Actuator、OpenAPI |

**明确不做**（避免学习工程过载）：微服务拆分、消息队列、Redis 缓存、分布式事务、前端页面、复杂权限模型（只做 RBAC 两级）、文件上传。

---

## 4. 整体架构

### 4.1 分层架构

```
┌─────────────────────────────────────────────────────────┐
│  接口层 Controller    ← HTTP 入口，只做「取参 / 调 Service / 转 DTO」 │
├─────────────────────────────────────────────────────────┤
│  业务层 Service       ← 业务规则、事务边界、权限校验、组装 VO   │
├─────────────────────────────────────────────────────────┤
│  数据层 Repository    ← Spring Data JPA 接口，继承 JpaRepository│
│  实体层 Entity        ← 与表结构映射的 POJO                    │
└─────────────────────────────────────────────────────────┘
                    ↕ 转换
     Request DTO ──→ Entity ──→ Response VO
     （入参）      （领域）     （出参）
```

**三条铁律（学习期最容易犯的错）**：

1. Controller 不写业务、不碰 Entity，只做参数接收和响应组装；
2. Service 不出现 HTTP 概念（不返回 `ResponseEntity`，不抛 HTTP 异常），只抛业务异常；
3. Entity 不直接返回给前端（会泄露 password_hash 等内部字段），必须转成 VO。

### 4.2 一次请求的完整流转

```
客户端
  │  POST /api/auth/login  {"username":"admin","password":"123456"}
  ▼
JwtAuthenticationFilter（放行登录接口，其余解析 Token）
  ▼
UsernamePasswordAuthenticationFilter（校验 BCrypt 密码）
  ▼
AuthenticationManager → AuthenticationProvider → UserDetailsService
  ▼
成功 → 生成 JWT 写入响应体；失败 → AuthenticationException → 统一异常处理
  ▼
Controller → Service(@Transactional) → Repository → H2/MySQL
  ▼
统一响应包装 Result<T> → JSON
```

---

## 5. 包结构与文件清单

```
taskhub/
├── pom.xml
├── mvnw / mvnw.cmd
├── .gitignore
├── README.md                        # 运行方式 + 接口清单 + 常见报错
├── docs/
│   ├── DESIGN.md                    # 本设计文档
│   ├── BEGINNER.md                  # 入门指南：概念解释 + 自测题
│   └── design.html                  # 可视化设计页
└── src/main/java/com/example/taskhub/
    ├── TaskHubApplication.java      # 启动类
    ├── common/                      # 通用能力（与业务无关）
    │   ├── api/Result.java          # 统一响应包装
    │   ├── api/PageResult.java      # 统一分页包装
    │   ├── api/ErrorCode.java       # 错误码枚举
    │   ├── exception/BizException.java
    │   ├── exception/GlobalExceptionHandler.java
    │   └── util/TraceIdHolder.java  # 链路追踪 ID
    ├── config/
    │   ├── SecurityConfig.java      # SecurityFilterChain
    │   ├── JacksonConfig.java       # Jackson 3 序列化配置
    │   ├── WebMvcConfig.java        # CORS 等
    │   └── OpenApiConfig.java
    ├── security/
    │   ├── JwtTokenProvider.java    # 签发/解析 Token
    │   ├── JwtAuthenticationFilter.java
    │   ├── RestAuthenticationEntryPoint.java  # 401
    │   ├── RestAccessDeniedHandler.java       # 403
    │   ├── AppUserDetails.java
    │   └── AppUserDetailsService.java
    ├── modules/
    │   ├── auth/    controller / service / dto
    │   ├── user/    entity / repository / service / controller / dto
    │   ├── role/    entity / repository / service / controller / dto
    │   ├── task/    entity / repository / service / controller / dto
    │   ├── comment/ entity / repository / service / controller / dto
    │   └── audit/   entity / repository / service / aspect / controller
    └── entity/
        ├── BaseEntity.java          # id/创建时间/更新时间/版本号/逻辑删除
        └── ...
└── src/main/resources/
    ├── application.yml              # 主配置
    ├── application-dev.yml          # 开发（H2）
    ├── application-prod.yml         # 生产（MySQL）
    ├── db/migration/V1__init.sql    # Flyway 建表脚本
    └── data.sql                     # 初始化演示数据
```

> 分包方式采用**按业务模块分包**（`modules/task/...` 内含该模块的 controller/service/repository/dto），而不是按技术分层横切（`controller/`、`service/` 各一个巨型目录）。前者是现在的主流做法，模块内聚、不会让 `service` 包膨胀成上百个文件。

---

## 6. 数据模型

### 6.1 ER 关系

```
sys_user ──┬──< sys_user_role >── sys_role
           │         (多对多)
           ├──< biz_task (creator_id / assignee_id)
           ├──< biz_task_comment
           └──< sys_audit_log

biz_task ──< biz_task_comment
```

### 6.2 表定义要点

| 表 | 关键字段 | 说明 |
|---|---|---|
| `sys_user` | id, username(唯一), password_hash, nickname, email, status, last_login_at, deleted, version | 密码只存 BCrypt 哈希；逻辑删除用 `deleted` 标记 |
| `sys_role` | id, code(唯一), name, description | code 用于 `@PreAuthorize("hasRole('ADMIN')")` |
| `sys_user_role` | user_id, role_id | 联合唯一索引，标准多对多中间表 |
| `biz_task` | id, title, content, status, priority, assignee_id, creator_id, due_at, finished_at, deleted, version | `status` 用枚举；`version` 做乐观锁 |
| `biz_task_comment` | id, task_id, user_id, content, deleted | 任务下的一对多评论 |
| `sys_audit_log` | id, user_id, username, module, operation, method, uri, params, ip, result, duration_ms | 只写不改 |

**公共字段（BaseEntity 抽到所有主表）**：`id`(自增)、`created_at`、`updated_at`、`version`(乐观锁版本号)、`deleted`(逻辑删除标记)。

### 6.3 索引与约束

- `sys_user.username` 唯一索引 —— 登录查用户走索引；
- `biz_task(assignee_id, status)` 联合索引 —— 我的任务列表是最高频查询；
- `sys_user_role(user_id, role_id)` 唯一联合索引 —— 防重复授权；
- 所有查询默认带 `deleted = false` 条件 —— 由 `@Where`/`@SQLRestriction` 统一处理，业务代码不用每次手写。

---

## 7. API 设计

统一前缀 `/api`，统一响应体 `Result<T>`，分页参数 `page`(从 1 开始) + `size`。

### 7.1 认证 `/api/auth`

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | `/api/auth/login` | 登录，返回 Token | 公开 |
| POST | `/api/auth/logout` | 登出（写黑名单/审计） | 需要 |
| GET | `/api/auth/me` | 当前登录用户信息 | 需要 |

### 7.2 用户 `/api/users`

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/users` | 创建用户（返回初始密码，仅此一次） |
| GET | `/api/users/{id}` | 用户详情 |
| GET | `/api/users` | 分页列表，支持 `keyword`/`status` 过滤 |
| PUT | `/api/users/{id}` | 更新资料 |
| PUT | `/api/users/{id}/password` | 修改密码 |
| PUT | `/api/users/{id}/status` | 启用/禁用 |
| PUT | `/api/users/{id}/roles` | 分配角色 |
| DELETE | `/api/users/{id}` | 逻辑删除 |

### 7.3 角色 `/api/roles`

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/roles` | 新增角色 |
| GET | `/api/roles` | 角色列表 |
| GET | `/api/roles/{id}` | 角色详情 |
| PUT | `/api/roles/{id}` | 修改角色 |
| DELETE | `/api/roles/{id}` | 删除角色（有用户占用时拒绝） |

### 7.4 任务 `/api/tasks`

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/tasks` | 创建任务 |
| GET | `/api/tasks/{id}` | 任务详情 |
| GET | `/api/tasks` | 分页 + 过滤：`status`/`priority`/`assigneeId`/`keyword`/`from`/`to` |
| PUT | `/api/tasks/{id}` | 更新任务 |
| PATCH | `/api/tasks/{id}/status` | 状态流转（带状态机校验） |
| PUT | `/api/tasks/{id}/assignee` | 指派/转派 |
| DELETE | `/api/tasks/{id}` | 逻辑删除 |
| POST | `/api/tasks/{id}/comments` | 新增评论 |
| GET | `/api/tasks/{id}/comments` | 评论列表 |

### 7.5 日志与系统

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/audit-logs` | 操作日志分页查询（仅管理员） |
| GET | `/actuator/health` | 健康检查 |
| GET | `/swagger-ui.html` | 接口文档 |

**请求/响应示例**：

```jsonc
// POST /api/auth/login  请求
{ "username": "admin", "password": "123456" }

// 响应
{
  "code": 0,
  "message": "ok",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 7200,
    "user": { "id": 1, "username": "admin", "nickname": "超级管理员", "roles": ["ADMIN"] }
  },
  "timestamp": "2026-12-03T22:50:00",
  "traceId": "3f2a9c1b"
}
```

---

## 8. 统一响应与错误码规范

### 8.1 响应结构

```jsonc
{
  "code": 0,          // 0 表示成功，非 0 表示业务/系统错误
  "message": "ok",    // 给前端看的提示
  "data": { },        // 业务数据，失败时为 null
  "timestamp": "2026-12-03T22:50:00",
  "traceId": "3f2a9c1b"  // 便于按一次请求排查日志
}
```

### 8.2 错误码分段

| 段位 | 含义 | 示例 |
|---|---|---|
| `0` | 成功 | — |
| `400xx` | 参数校验失败 | `40001` 参数不合法 |
| `401xx` | 未认证 / 登录失败 | `40101` 用户名或密码错误 |
| `403xx` | 无权限 | `40301` 无权访问该资源 |
| `404xx` | 资源不存在 | `40401` 用户不存在 |
| `409xx` | 状态冲突 | `40901` 用户名已存在 |
| `500xx` | 服务端异常 | `50000` 系统内部错误 |

### 8.3 异常处理分层

| 异常 | 处理器 | 返回 |
|---|---|---|
| `BizException` | `@RestControllerAdvice` | 业务错误码 + message |
| `MethodArgumentNotValidException` | 同上 | 400 + 字段级错误信息 |
| `ConstraintViolationException` | 同上 | 400 |
| `AccessDeniedException` | `RestAccessDeniedHandler` | 403 |
| `AuthenticationException` | `RestAuthenticationEntryPoint` | 401 |
| 其它 `Exception` | 同上（兜底） | 500 + traceId，**不泄露堆栈** |

---

## 9. 关键实现要点

| 主题 | 做法 | 理由 |
|---|---|---|
| 依赖注入 | 构造器注入（`final` 字段 + Lombok-free） | 依赖显式可见、可被单元测试直接 new 出来 |
| 事务 | `@Transactional` 标在 Service 方法上 | 事务边界 = 业务边界；注意**同类内部自调用会失效**（Spring 代理机制） |
| 逻辑删除 | 实体加 `deleted` 字段 + `@SQLRestriction("deleted = false")` | 误删可恢复；所有查询自动过滤 |
| 乐观锁 | `@Version` 字段 | 防止并发覆盖；冲突时抛 `OptimisticLockingFailureException` → 转 409 |
| 分页 | `Pageable` + `Page<T>`，自己转成 `PageResult<T>` | 避免把 Spring 的分页对象直接暴露给前端 |
| 校验 | DTO 上 `@NotBlank`/`@Size`/`@Min`，Controller 上 `@Valid` | 声明式，入参非法直接 400，不进 Service |
| 枚举 | `TaskStatus`、`Priority` 用 Java enum + `@Enumerated(EnumType.STRING)` | 数据库存字符串，可读且类型安全 |
| 时间 | `LocalDateTime` + `Jackson` 统一 `yyyy-MM-dd HH:mm:ss` | 避免时区/格式坑 |
| 密码 | `BCryptPasswordEncoder` | 永远不要明文或 MD5/SHA1 |
| 审计字段 | `@CreatedDate`/`@LastModifiedDate` + `@EnableJpaAuditing` | 自动填充，不靠人肉 |
| 日志 | AOP 切面记录 `@OperationLog` 注解标注的方法 | 业务代码零侵入 |
| 请求追踪 | 过滤器生成 traceId 放进 MDC 和响应体 | 出问题能一键捞出整条链路 |
| 虚拟线程 | `spring.threads.virtual.enabled=true` | Boot 4 + JDK 21 的现代玩法，需同时观察数据库连接池大小 |

---

## 10. 安全设计

1. **密码存储**：BCrypt（自带盐），永不记录明文日志；
2. **认证**：`/api/auth/login` 之外全部需要 `Authorization: Bearer <token>`；
3. **JWT**：HS256，密钥放配置（生产用环境变量注入），有效期 2 小时，过期返回 401；
4. **授权**：URL 级用 `requestMatchers()` 区分公开/受保护接口；方法级用 `@PreAuthorize("hasRole('ADMIN')")`；
5. **CORS**：只允许配置的白名单来源，禁止 `*` + 凭证；
6. **信息泄露**：生产环境 `server.error.include-message=never`，异常只返回 traceId；
7. **Actuator**：只暴露 `health` 和 `info`，其余端点默认不开放。

---

## 11. 分阶段实施路线（每一步都能跑起来）

| 步骤 | 目标 | 新增内容 | 验证方式 | 核心知识点 |
|---|---|---|---|---|
| **Step 0** | 跑起来 | pom.xml、启动类、`application.yml` | `mvn spring-boot:run` → 访问 `/api/ping` | 项目结构、启动流程、配置文件 |
| **Step 1** | 规范层 | Result / PageResult / ErrorCode / 全局异常 | 故意传错参数看统一错误结构 | 分层、统一返回、异常处理 |
| **Step 2** | 数据层 | BaseEntity、Flyway 脚本、H2 建表 | H2 控制台查表 | JPA 实体映射、Flyway |
| **Step 3** | 用户模块 | 用户/角色实体、Repository、Service、Controller、DTO/VO | curl 完成注册+分页查询 | CRUD、分页、校验、转换 |
| **Step 4** | 登录鉴权 | SecurityConfig、JWT 工具、过滤器、异常处理器 | 登录拿 Token → 带 Token 访问 | Security 过滤链、JWT |
| **Step 5** | 任务模块 | 任务实体、状态机、乐观锁、指派、评论 | 状态流转 + 并发改同一任务 | 状态机、事务、乐观锁 |
| **Step 6** | 审计日志 | AOP 切面、日志表、日志查询接口 | 调任意写接口后查日志 | AOP、MDC |
| **Step 7** | 工程化 | 测试、OpenAPI、Actuator、Dockerfile、README | `mvn test` 全绿 | 测试切片、接口文档、可观测 |

> 每个 Step 结束时都会跑一次完整构建并留下可验证的结果，不做"最后一次性补齐"。

---

## 12. Spring Boot 4 避坑清单（照着老教程写必踩）

> 这一节是本工程最重要的部分之一：网上 90% 的 Spring 教程停在 Boot 3.x，直接照抄会编译失败。

| # | 坑 | Boot 3.x 写法 | Boot 4.x 正确写法 |
|---|---|---|---|
| 1 | **Jackson 3 包名变了** | `com.fasterxml.jackson.databind.ObjectMapper` | `tools.jackson.databind.ObjectMapper` / `tools.jackson.databind.json.JsonMapper` |
| 2 | 注解包名**没**变 | `com.fasterxml.jackson.annotation.*` | 同左，继续用 `com.fasterxml.jackson.annotation.*` |
| 3 | 定制器改名 | `Jackson2ObjectMapperBuilderCustomizer` | `JsonMapperBuilderCustomizer` |
| 4 | 组件注解改名 | `@JsonComponent` | `@JacksonComponent` |
| 5 | **Web starter 改名** | `spring-boot-starter-web` | `spring-boot-starter-webmvc`（旧名仍可用但已弃用） |
| 6 | 测试 starter 拆分 | `spring-boot-starter-test` 统管 | 新增 `spring-boot-starter-webmvc-test` 等按技术拆分的 test starter |
| 7 | **MockBean 被移除** | `@MockBean` / `@SpyBean` | `@MockitoBean` / `@MockitoSpyBean` |
| 8 | MockMvc 不再自动装配 | `@SpringBootTest` 自带 MockMvc | 必须加 `@AutoConfigureMockMvc`（或改用 `RestTestClient`） |
| 9 | Undertow 没了 | `spring-boot-starter-undertow` | 只有 Tomcat 11 / Jetty 12.1 |
| 10 | AOP starter 改名 | `spring-boot-starter-aop` | `spring-boot-starter-aspectj` |
| 11 | 依赖版本管理 | `io.spring.dependency-management` 插件 | 由 parent POM 的 BOM 统一托管，无需插件 |
| 12 | Gradle 要求 | Gradle 7.x/8.x | Gradle 8.14+ 或 9.x（本机 8.13 不达标） |
| 13 | 健康探针 | 默认关闭 | `liveness`/`readiness` 默认开启 |
| 14 | 可选依赖 | 会打进 fat jar | 默认排除，需显式声明 |

---

## 13. 测试与可观测

**测试策略（三层，逐层加成本）**

| 层次 | 工具 | 覆盖什么 | 示例 |
|---|---|---|---|
| 单元测试 | JUnit 5 + Mockito + AssertJ | Service 业务分支、异常分支 | 建任务时标题为空 → 抛 BizException |
| 切片测试 | `@WebMvcTest` + MockMvc | Controller 参数绑定、校验、状态码 | POST /api/tasks 缺字段 → 400 |
| 集成测试 | `@SpringBootTest` + H2 | 全链路：Controller→Service→DB | 登录拿 Token → 创建任务 → 查询列表能看到 |

> Boot 4 下切片注解要显式配置（如 `@WebMvcTest` + `@AutoConfigureMockMvc`），具体写法在 Step 7 会给完整示例。

**可观测性**：`/actuator/health` 健康检查、`/actuator/metrics` 指标、`/actuator/loggers` 动态调整日志级别、日志中统一带 `traceId`。

---

## 14. 交付物清单与验收标准

**交付物**

1. `taskhub/` 完整可运行工程（Maven，附 `mvnw`）
2. `README.md`：环境要求、启动步骤、接口清单、常见报错处理
3. `docs/BEGINNER.md`：入门指南——每个核心概念（IoC/DI、注解、事务、代理、JPA、JWT、过滤器链）用"它解决什么问题"的方式解释 + 自测题
4. `docs/DESIGN.md`（本文件）
5. `docs/design.html` 可视化设计页
6. `.gitignore`（排除 `target/`、IDE 配置、`.env`）

**验收标准（实测结果）**

- [x] `mvn clean test` 全部通过 —— **43 项测试全绿**（单元 30 + 切片 4 + 集成 5 + GraphQL 4）
- [x] `mvn spring-boot:run` / `java -jar` 启动后，Swagger UI 可访问且所有接口可点通
- [x] 未登录访问受保护接口返回 401 且 JSON 结构符合规范
- [x] 传错参数返回统一错误码与可读提示，不出现堆栈
- [x] 任务状态流转非法时返回 409 且说明原因
- [x] 并发更新同一任务触发乐观锁异常并被正确转成 409
- [x] 每个 Java 文件都有文件头注释说明"在架构中的位置"和"用到的 API"
- [x] `scripts/smoke-test.ps1` **44 项真实 HTTP 冒烟测试全部通过**
- [x] GitHub Actions CI 在 main 分支上通过（Ubuntu + JDK 21）
- [x] **在真实 MySQL 8.4.9 上部署验证通过**（Flyway V1~V3 从零建表、38 项冒烟测试全过、prod 冷启动 9.3s）
- [x] **在真实 GitHub API 上集成验证通过**（REST / GraphQL / PUSH / PULL / Webhook 五条链路全部跑通）
- [x] Webhook 签名校验：错误签名返回 HTTP 403，被篡改的请求体无法通过校验
- [x] 同步不绕过业务规则：状态机不允许的流转被拦下并说明原因，不硬改数据

---

## 15. 已确认的选型

实现前的三个分支，最终全部采纳推荐项：

1. **业务主题**：**TaskHub 任务工单** —— 状态机 + 指派 + 评论 + 行级权限，业务复杂度刚好覆盖后台通用能力
2. **持久层**：**Spring Data JPA 为主**（`modules/user`、`modules/task`、`modules/audit`），
   另在 `modules/toolkit` 用 **MyBatis-Plus** 做同题对比演示
3. **版本线**：**Spring Boot 4.2.0** —— 当前最新 GA，对口企业现状

---

## 16. 常用框架实战模块（modules/toolkit）

初稿只设计了主体模块。落地时额外加了一个 `toolkit` 模块，
把国内实际项目里最常见的框架各演示一遍，方便横向对比：

| 框架 | 版本 | 解决什么问题 | 演示接口 |
|---|---|---|---|
| MyBatis-Plus | 3.5.19（Boot 4 专用 starter） | ORM 增强：条件构造器 / 分页 / 自动填充 / 乐观锁 / 逻辑删除 | `/api/toolkit/mybatis-plus/*` |
| Spring Cache + Caffeine | 随 Boot 4.2.0 | 本地内存缓存 | `/api/toolkit/cache/*` |
| Spring Data Redis | 随 Boot 4.2.0 | 分布式缓存与存储 | `/api/toolkit/redis/*` |
| MapStruct | 1.6.3 | 编译期生成 Entity→VO 转换代码 | `/api/toolkit/mapstruct/*` |
| Hutool | 5.8.48 | 日期 / 字符串 / 加密 / 脱敏工具集 | `/api/toolkit/hutool` |
| EasyExcel | 4.0.3 | Excel 导入导出 | `/api/toolkit/excel/*` |
| @Scheduled + @Async | Spring 内置 | 定时任务与异步线程池 | `/api/toolkit/scheduler/*` |

**实现中踩到的三个版本坑**（已写进 README 与 BEGINNER.md）：

1. MyBatis-Plus 在 Boot 4 下必须用 `mybatis-plus-spring-boot4-starter`，老坐标自动配置不生效；
2. MyBatis-Plus **3.5.9 起**把基于 JSqlParser 的分页插件拆到独立模块
   `mybatis-plus-jsqlparser`，缺这个依赖 `PaginationInnerInterceptor` 类根本不存在；
3. Redis 只要在 classpath 上，Spring Boot 就会**优先**用它做缓存管理器，
   本地没装 Redis 时必须显式写 `spring.cache.type: caffeine`。

---

### 附：想改 X 就动哪里

| 想改的东西 | 改哪个文件 |
|---|---|
| 数据库连接、端口、日志级别 | `application.yml` / `application-dev.yml` |
| 建表结构 | `src/main/resources/db/migration/V*.sql` |
| 演示账号与数据 | `config/DataSeeder.java` |
| 统一响应格式 | `common/api/Result.java` |
| 错误码 | `common/api/ErrorCode.java` |
| 异常怎么转成响应 | `common/exception/GlobalExceptionHandler.java` |
| 登录规则、免登录路径 | `config/SecurityConfig.java` |
| Token 密钥与有效期 | `application.yml` + `security/JwtTokenProvider.java` |
| 新增一个业务模块 | 照 `modules/task/` 复制一套 controller/service/repository/dto |
| 接口路径 | 各 Controller 的 `@RequestMapping` / `@GetMapping` |
| 分页大小上限 | `common/api/PageResult.java` 或 `WebMvcConfig` 的 `Pageable` 解析 |
| 依赖版本 | `pom.xml`（版本统一交给 Spring Boot 父 POM 的 BOM 管理） |

---

## 17. MySQL 8 真实部署验证（新增章节）

设计文档里写过「生产用 MySQL 8」，但**光写不算数**。本节记录一次真实的部署验证：
本机装 MySQL Community Server **8.4.9**（8.4 是当前 LTS 分支），
把工程连上去跑完整套验证。

### 17.1 验证环境

| 项 | 值 |
|---|---|
| 数据库 | MySQL Community Server 8.4.9，端口 3307 |
| 字符集 / 排序规则 | `utf8mb4` / `utf8mb4_0900_ai_ci` |
| 存储引擎 | InnoDB |
| 部署方式 | 官方 MSI「管理安装」（`msiexec /a`）解压成绿色版，**不注册 Windows 服务** |
| 应用 | `java -jar`，`SPRING_PROFILES_ACTIVE=prod` |

### 17.2 验证结果

| 验证项 | 结果 |
|---|---|
| Flyway 从零建表 | V1、V2 迁移成功，`flyway_schema_history` 记录完整 |
| 迁移幂等性 | 二次启动输出 `Schema 'taskhub' is up to date. No migration necessary.` |
| `prod` 冷启动 | 成功（9.3 秒） |
| `prod` 缺 `JWT_SECRET` | 按设计拒绝启动（`Could not resolve placeholder 'JWT_SECRET'`） |
| `prod` 不建演示账号 | 确认（`DataSeeder` 带 `@Profile("dev")`） |
| 44 项 HTTP 冒烟测试 | **44 通过 / 0 失败** |
| 43 项测试 | 全绿（不受数据库影响） |
| Actuator | `"db": {"details": {"database": "MySQL"}, "status": "UP"}` |
| 逻辑删除 | `deleted=1` 落库，接口查询 404 |
| 乐观锁 | `version` 0 → 5 |
| 中文存储 | `张三` = 2 字符 / 6 字节，utf8mb4 无乱码 |

### 17.3 暴露出的设计缺陷：Flyway 缺 `flyway-mysql`

**这是本次验证唯一的真实缺陷，也是「本地全绿、上线炸锅」的教科书案例。**

现象：连真 MySQL 启动直接失败。

```
org.flywaydb.core.api.FlywayException: Unsupported Database: MySQL 8.4
```

根因：Flyway 10 起把「各数据库的支持」拆成了独立模块。
`spring-boot-starter-flyway` 只传递 `flyway-core`（通用逻辑），
**MySQL 的 `DatabaseType` 实现住在 `flyway-mysql` 里**。
H2 / HSQLDB / Derby 仍内置于 `flyway-core`，所以本地开发与 20 项测试完全测不出来。

修复（`pom.xml`）：

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-mysql</artifactId>
</dependency>
```

版本由 Spring Boot 父 POM 的 `flyway-bom` 统一管理（与 `flyway-core` 严格同版本 12.11.0），
**不要手写版本号**，否则将来升级 Boot 会漏掉同步。

### 17.4 由此得到的设计约束

> **凡是「按数据库类型分支」的第三方能力，都必须在真实目标数据库上验证一次。**

H2 能跑通 ≠ MySQL 能跑通。本工程里同类风险点还有：
`spring.jpa.database-platform`（Hibernate 方言）、逻辑删除的方言差异、
分页插件的 SQL 方言、MySQL 的 `utf8mb4` 与时间精度。这些都已在本章的实测中覆盖。

### 17.5 配套文档

完整的可复制粘贴步骤见 [`README.md` 第十章](../README.md#十mysql-8-真实部署验证实测)：
含绿色版 MySQL 的下载 / 校验 / 解压 / 初始化 / 启动命令、`my.ini` 模板、
建库建号 SQL、prod 环境变量清单、生产环境手工建管理员的 SQL、部署检查清单。

---

## 18. GitHub 集成模块（modules/github）

### 18.1 要解决什么问题

真实的企业后台系统，迟早要对接外部平台。GitHub 是最经典的例子：
把内部工单同步成 GitHub Issue、把仓库活跃度做进后台看板、
接收 GitHub 的事件回调（Webhook）。这一节记录该模块的设计与实测结论。

### 18.2 分层结构

```
modules/github/
├── config/GithubProperties.java      # @ConfigurationProperties(prefix = "github")
├── config/GithubClientConfig.java    # 两个 RestClient：REST（snake_case）/ GraphQL（camelCase）
├── controller/GithubController.java  # 14 个接口
├── dto/                              # 14 个 record，全部只读
├── entity/GithubIssueLink.java       # 任务↔Issue 关联关系
├── repository/GithubIssueLinkRepository.java
└── service/
    ├── GithubApiService.java         # REST 调用 + 错误翻译
    ├── GithubGraphqlService.java     # GraphQL 查询
    ├── GithubDashboardService.java   # 看板聚合
    ├── GithubIssueSyncService.java   # 双向同步
    └── GithubWebhookService.java     # 签名校验 + 事件处理
```

### 18.3 三个关键设计决策

**决策一：任务↔Issue 用独立关联表，不在 `biz_task` 上加字段。**

| 方案 | 后果 |
|---|---|
| 在 `biz_task` 加 `github_issue_number` 字段 | task 模块从此「知道 GitHub 的存在」，与外部系统耦合 |
| **独立 `github_issue_link` 表** ✅ | task 模块零改动；将来换 Jira / 禅道只改关联表内容 |

**决策二：REST 与 GraphQL 用两个独立的 `RestClient`。**

| | REST API | GraphQL API |
|---|---|---|
| 字段风格 | snake_case（`stargazers_count`） | camelCase（`stargazerCount`） |
| 错误表达 | HTTP 4xx/5xx | HTTP 200 + 响应体 `errors` 数组 |
| 地址 | `baseUrl` + 相对路径 | 完整绝对地址（不能用 `baseUrl` + `.uri("/")`，会被重置成根目录 → 404） |
| JSON 命名策略 | `SNAKE_CASE` | 默认（camelCase） |

**决策三：同步不绕过状态机。**

GitHub 只有 open/closed 两态，任务有五态。同步时遇到状态机不允许的流转
（如 `TODO → DONE`），**不硬改**，保留原状态并在结果里说明，把决定权留给人。

### 18.4 实测结论

在真实 `ZhSMM/taskhub` 仓库上跑通：

| 验证项 | 结果 |
|---|---|
| 仓库 / 提交 / 额度接口 | 全部返回真实数据，snake_case 映射正确 |
| GraphQL 概览 | `viewer=ZhSMM`、`commitCount=5`（与实际提交数一致） |
| PUSH | 真实创建 GitHub Issue，关联记录与 DIFF 均正确 |
| PULL | 从 Issue 拉回本地，标题的 `[优先级] ` 前缀被正确剥离 |
| Webhook（错误签名） | HTTP 403 拒绝 |
| Webhook（正确签名） | 处理成功，任务按状态机规则更新 |
| Webhook（状态机不允许） | `TODO → DONE` 被拦下并记录日志，不硬改 |

### 18.5 实测中暴露的 5 个坑

| 坑 | 现象 | 根因 | 修法 |
|---|---|---|---|
| 1 | GitHub API 返回 403 | 缺 `User-Agent` 头（GitHub 强制要求） | 客户端统一加默认头 |
| 2 | GraphQL 字段全是 null | REST 用 snake_case、GraphQL 用 camelCase，套错命名策略 | 两个客户端用两个 JsonMapper |
| 3 | GraphQL 请求 404 | `baseUrl(...)` + `.uri("/")` 把路径重置回站点根目录 | GraphQL 客户端不设 baseUrl，用绝对地址 |
| 4 | `ClassCastException: LinkedHashMap cannot be cast to GraphqlOverview` | `body(Class)` 拿不到泛型信息 | 改用 `body(new ParameterizedTypeReference<...>() {})` |
| 5 | 更新 Issue 后标题被清空 | GitHub 的 PATCH 里出现 `"title": null` 会真的清空字段 | 用 `Map` 只 put 非 null 的值 |

顺带发现：**Spring Framework 7 已删除 `bodyList(Class)`**，取列表只能用
`body(new ParameterizedTypeReference<List<T>>() {})`。

### 18.6 安全设计

| 风险 | 措施 |
|---|---|
| Token 泄露 | 只走环境变量 `GITHUB_TOKEN`，任何接口都不返回它 |
| Webhook 被伪造 | HMAC-SHA256 签名校验（`X-Hub-Signature-256`），用原始字节 + 常量时间比较 |
| 普通用户乱写 | push / pull 限管理员（`@PreAuthorize("hasRole('ADMIN')")`） |
| GitHub 不带 JWT | Webhook 端点在 `SecurityConfig` 里单独 `permitAll`，靠签名而非 Token 鉴权 |

### 18.7 配套文档

完整用法（PAT 生成、环境变量、接口清单、Webhook 配置、本地调试脚本）见
[`README.md` 第十二章](../README.md#十二github-集成模块modulesgithub)；
概念解释与安全常识见 [`BEGINNER.md` 的「二·六」节](BEGINNER.md)。
