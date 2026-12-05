# TaskHub 入门指南

> 这份文档假设你**刚接触 Java 后端**，或者写过 Java 但没写过 Spring Boot。
> 每个概念都回答三个问题：**它解决什么问题** → **在本工程哪里用到** → **对应哪个文件**。
>
> 建议阅读顺序：先跑通工程（README 第二节）→ 回来读本文 → 对着源码看。

---

## 一、必须先懂的 8 个概念

### 1. IoC 与依赖注入（DI）

**解决什么问题**：传统写法里 `new UserService(new UserRepository(...))` 意味着你得自己决定用哪个实现、
谁来创建；改一个依赖要改一串代码。DI 把「谁创建对象」交给 Spring 容器（IoC 容器），
你只管声明「我需要什么」。

**本工程哪里用到**：`UserService` 的构造器参数由 Spring 传入：

```java
public UserService(SysUserRepository userRepository,
                   SysRoleRepository roleRepository,
                   PasswordEncoder passwordEncoder) { ... }
```

**三种注入方式**：官方推荐**构造器注入**（本工程全用这种）。字段注入 `@Autowired` 会让依赖在
IDE 里看不见、单元测试没法直接 `new` 出来；`@RequiredArgsConstructor` + `final` 是等价写法。

---

### 2. 分层架构，以及「为什么 Controller 不许写业务」

**解决什么问题**：把「接收 HTTP 请求」「业务规则」「存取数据」三件事分开，
每层只干一件事，改一层不会牵连其它层。

**本工程哪里用到**：`modules/task/` 里：

```
TaskController  ← HTTP 入口：取参、@Valid 校验、调 Service、包 Result
     ↓
TaskService     ← 业务规则：状态机、权限判断、事务、组装 VO
     ↓
BizTaskRepository ← 数据访问：JPA 接口，方法名即查询
```

**三条铁律**（也是面试常问）：
1. Controller 不碰 Entity、不写 if-else 业务；
2. Service 不出现 HTTP 概念（不返回 `ResponseEntity`，只抛业务异常）；
3. Entity 不直接返回前端（否则会泄露 `password_hash`）。

**为什么 Service 不能抛 HTTP 异常**：Service 将来可能被定时任务、MQ 消费者调用，
那些场景没有 HTTP 状态码。业务层只说「用户不存在」，由 Web 层决定用 404。

---

### 3. DTO / VO / Entity 三件套

| | 是什么 | 本工程例子 | 为什么分开 |
|---|---|---|---|
| Entity | 数据库表映射 | `SysUser` | 和表结构一一对应 |
| Request DTO | 接口入参 | `CreateUserRequest` | 只放前端允许传的字段 + 校验注解 |
| Response VO | 接口出参 | `UserResponse` | 只放允许给前端看的字段 |

**关键安全点**：`SysUser` 里有 `passwordHash`。如果直接返回 Entity，密码哈希就泄露了。
所以 `UserResponse` 里根本没有这个字段。

**校验注解在 DTO 上而不是 Entity 上**：DTO 的约束是「接口约定」，会随前端需求变；
Entity 的约束是「存储约束」，应该稳定。

---

### 4. 统一响应 + 全局异常处理

**解决什么问题**：如果每个 Controller 自己拼响应，格式千差万别，前端要写 N 套解析；
异常直接抛出去，前端收到的是 Spring 默认的 `{timestamp, status, error, path}`。

**本工程哪里用到**：
- `common/api/Result.java` —— 统一信封（`code/message/data/timestamp/traceId`）；
- `common/api/ErrorCode.java` —— 错误码分段（400xx/401xx/403xx/404xx/409xx/500xx）；
- `common/exception/BizException.java` —— 业务异常；
- `common/exception/GlobalExceptionHandler.java` —— 把异常翻译成响应。

**分层处理异常**：
```
BizException              → 409 / 404 / 400 …（业务规则不满足）
MethodArgumentNotValid   → 400（参数校验失败，带字段级提示）
AccessDeniedException    → 403（登录了但没权限）
AuthenticationException  → 401（没登录）
其它 Exception            → 500（我们的 bug，只返回 traceId，不泄露堆栈）
```

**最后一条是安全底线**：永远不要把 `e.getMessage()` 或堆栈返回给前端。

---

### 5. JPA：对象和表之间的映射

**解决什么问题**：不用手写 `INSERT`，改一个字段不用同时改实体和 SQL。

**核心注解**：

| 注解 | 作用 |
|---|---|
| `@Entity` | 这是一个要映射到数据库表的类 |
| `@Table(name=...)` | 表名 |
| `@Id` / `@GeneratedValue` | 主键 / 自增 |
| `@Column(...)` | 列名、长度、是否可空、唯一 |
| `@ManyToOne` / `@OneToMany` / `@ManyToMany` | 表之间的关系 |
| `@Enumerated(EnumType.STRING)` | 枚举存字符串（可读、不会因插值错位） |
| `@Version` | 乐观锁 |
| `@SQLRestriction("deleted = false")` | 给该实体的所有查询自动加过滤条件 |
| `@CreatedDate` / `@LastModifiedDate` | 审计时间自动填充（需 `@EnableJpaAuditing`） |

**本工程哪里用到**：`entity/BaseEntity.java` 抽取了所有表共有的 5 个字段，
`SysUser`、`BizTask` 等实体继承它即可。

**Repository 模式**：`SysUserRepository extends JpaRepository<SysUser, Long>`，
方法名即查询——`findByUsername`、`existsByUsername`、`countByTaskId`。
复杂的用 `@Query` 写 JPQL（注意：JPQL 查的是**实体和字段名**，不是表名列名）。

**动态查询用 `Specification`**：条件有几个加几个，自动拼成一条 SQL，
见 `UserService#buildFilter`、`TaskService#buildFilter`。

---

### 6. 事务 `@Transactional`：什么时候用、什么时候失效

**解决什么问题**：「转账」要么两个账户都改成功，要么都不改，不能改一半。

**用在哪**：Service 方法上（不是 Controller）。事务边界 = 一次业务操作。

**三个必须知道的坑**：

1. **自调用失效**：`@Transactional` 靠 Spring 的**代理**实现。同一个类里 `this.save()` 不会走代理，
   事务不生效。要么拆成两个 Bean，要么用 `TransactionTemplate`。
   （本工程 `AuthService` 调 `UserService` 是跨 Bean 调用，所以有效。）
2. **只读查询用 `@Transactional(readOnly = true)`**：省掉脏检查，Hibernate 能做更多优化。
3. **`Propagation.REQUIRES_NEW`**：无论外层有没有事务都新开一个。
   本工程 `AuditLogService#save` 用了它——业务失败时外层回滚，但「失败操作」的日志必须留下。

---

### 7. Spring Security 过滤链 + JWT

**解决什么问题**：接口不能谁都能调；用户不该每次都输密码。

**一次请求经过哪些关卡**：

```
请求
 └→ JwtAuthenticationFilter     解析 Authorization: Bearer <token>
      ├ 有 token 且有效 → 把「当前用户 + 权限」放进 SecurityContext
      └ 无/无效 → 继续往下走
 └→ authorizeHttpRequests        按规则判断：这个 URL 要登录吗？要 ADMIN 角色吗？
      ├ 不满足 → AuthenticationEntryPoint(401) / AccessDeniedHandler(403)
      └ 满足 → 放行
 └→ Controller
```

**登录时发生了什么**：
```
AuthenticationManager.authenticate(用户名, 密码)
 └→ DaoAuthenticationProvider
      ├→ AppUserDetailsService.loadUserByUsername() 查用户（连角色一起查）
      └→ PasswordEncoder.matches(明文, 哈希)          比密码
成功 → 返回带权限的 Authentication → 我们据此签发 JWT
失败 → 抛 BadCredentialsException → 转成 401
```

**JWT 是什么**：`header.payload.signature` 三段 Base64。
**payload 只是编码不是加密**，所以绝对不能放密码。服务端用同一把密钥验签，
就知道 Token 有没有被篡改。好处是**无状态**：服务端不存会话，任何一台机器都能验。

**401 vs 403**（面试常问）：
- **401**：我不知道你是谁 → 没登录 / Token 过期 / 密码错；
- **403**：我知道你是谁，但你不能干这事 → 角色不对 / 不是这条任务的负责人。

**本工程的两层权限**：
- URL 级（粗）：`@PreAuthorize("hasRole('ADMIN')")` —— 谁才能进这个接口；
- 数据级（细）：`TaskService#assertCanOperate` —— 创建人/处理人/管理员才能改这条任务。
  这层必须在 Service，因为只有它拿得到数据。

---

### 8. AOP 切面

**解决什么问题**：「每个写操作都要记审计日志」如果写在每个方法里，既啰嗦又容易漏。

**三个词**：
- **切点（Pointcut）**：切在哪 —— 这里是「带 `@OperationLog` 注解的方法」；
- **通知（Advice）**：做什么 —— `@Around`（包住原方法，前后都能做事）；
- **连接点（Join Point）**：能被切的地方。

**本工程哪里用到**：`modules/audit/aspect/AuditLogAspect.java`。
业务代码只在方法上加一行 `@OperationLog(module = "任务", operation = "创建任务")`。

---

## 二、进阶概念速览

| 概念 | 一句话 | 本工程位置 |
|---|---|---|
| **Flyway** | 版本化的 SQL 迁移工具，改表不用手工重建库 | `db/migration/V1__init.sql` |
| **乐观锁** | 并发改同一条数据时，后提交者被拒绝（409） | `BaseEntity.version` + `@Version` |
| **逻辑删除** | 删数据只是标记 `deleted=true`，可追溯可恢复 | `BaseEntity.deleted` + `@SQLRestriction` |
| **审计字段** | 创建/更新时间自动填，不用人肉 set | `BaseEntity.createdAt/updatedAt` |
| **MDC / traceId** | 给一次请求的所有日志打上同一个 ID | `common/web/TraceIdFilter.java` |
| **虚拟线程** | Java 21 特性，一个请求一个线程，适合 IO 密集 | `spring.threads.virtual.enabled=true` |
| **CORS** | 浏览器跨域规则，由服务端响应头声明 | `config/WebMvcConfig.java` |
| **BCrypt** | 自带盐、故意很慢的密码哈希，比 MD5 安全 | `SecurityConfig#passwordEncoder` |
| **RBAC** | 用户→角色→权限的两级模型 | `sys_user` / `sys_role` / `sys_user_role` |
| **JSpecify / null 安全** | Boot 4 引入的 null 标注体系 | 编译期提示可能为 null 的地方 |

---

## 二·五、常用框架速览（modules/toolkit）

主体模块是最标准的 Spring Boot 写法。toolkit 模块把国内项目里最常见的另外几种框架
各演示一遍，每个都只用了最核心的那一个能力，方便你快速建立「这个框架是干嘛的」印象。

### MyBatis-Plus —— 让你少写 SQL

**它解决什么问题**：JPA 帮你生成 SQL，但真要写复杂统计 SQL 时大家还是回到 MyBatis。
MyBatis-Plus 在 MyBatis 上加了一层：条件构造器、分页、逻辑删除、自动填充、乐观锁
全都有现成实现。

**本工程哪里**：`modules/toolkit/mybatisplus/`
- 条件构造器：`DemoProductService#page` 里的 `LambdaQueryWrapper`
  ——「传了才加条件」，字段名用方法引用（`DemoProduct::getName`），改字段名编译期就报错；
- 分页：`MybatisPlusConfig` 里注册 `PaginationInnerInterceptor`；
- 自动填充：`DemoMetaObjectHandler` —— insert 时自动填创建时间；
- 乐观锁：`@Version` + `OptimisticLockerInnerInterceptor`。

**⚠️ 两个版本坑（网上教程基本没提）**：
1. Spring Boot 4 必须换坐标：`mybatis-plus-spring-boot4-starter`，
   老的 `mybatis-plus-spring-boot3-starter` 自动配置不生效；
2. MyBatis-Plus **3.5.9 起**，分页插件被拆到了独立模块 `mybatis-plus-jsqlparser`，
   少了这个依赖，`PaginationInnerInterceptor` 这个类根本不存在。

### Spring Cache + Caffeine —— 读多写少就缓存

**它解决什么问题**：角色、字典、配置这类数据查得多但几乎不变，每次都查库是浪费。

**本工程哪里**：`modules/toolkit/cache/RoleCacheService.java`
- `@Cacheable`：有缓存返回缓存，没有就查库并缓存；
- `@CacheEvict`：数据改了要删缓存；
- 实现用 Caffeine（纯内存），换成 Redis 只改 `spring.cache.type` 一行。

**⚠️ 坑**：Redis 也在 classpath 上时，Boot 会优先选 Redis 做缓存管理器。
本地没装 Redis 就必须显式写 `spring.cache.type: caffeine`，否则一调缓存就报错。

### Spring Data Redis —— 分布式缓存 / 存储

**本工程哪里**：`modules/toolkit/redis/RedisDemoService.java`。
本地没装 Redis 时接口会返回友好提示而不是 500（因为连接是懒加载的）。

### MapStruct —— 编译期生成对象转换

**它解决什么问题**：Entity → VO 搬字段是最容易漏的代码，漏一个前端就拿不到值。
MapStruct 在编译期生成实现类，字段对不上直接编译失败。

**本工程哪里**：`modules/toolkit/converter/UserConverter.java`。
生成结果在 `target/generated-sources/annotations/` 下，翻开看看就知道它替你写了什么。

### Hutool —— 工具方法集合

日期格式化、字符串处理、加密脱敏、随机数……JDK 里都能写，但 API 又长又难记。
Hutool 把它们收成了短方法。**本工程哪里**：`modules/toolkit/util/HutoolDemoService.java`。

### EasyExcel —— Excel 导入导出

比原生 POI 简单得多：定义一个带 `@ExcelProperty` 的行模型类，然后 `doWrite(list)`。
**本工程哪里**：`modules/toolkit/excel/`。

### @Scheduled + @Async —— 定时任务与异步

- `@Scheduled(fixedDelay = 30_000)`：每 30 秒执行一次（上次执行完再等 30 秒）；
- `@Async("toolkitExecutor")`：丢到指定线程池执行，方法立刻返回。

**⚠️ 两个坑**：
1. `@Async` 默认用 `SimpleAsyncTaskExecutor`，**每来一个任务新建一个线程**，
   高并发会打爆机器。业务里必须自己配一个有界线程池（见 `ToolkitSchedulingConfig`）。
2. `@Async` / `@Scheduled` 都靠 Spring 代理实现，**同类内部自调用不生效**。

### 怎么试用

```bash
# 先登录拿 Token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" -d '{"username":"admin","password":"123456"}'

# 看所有演示框架和对应接口
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/toolkit/index
```

---

## 二·六、GitHub 集成模块（modules/github）

这一节讲**「你的后台系统怎么和 GitHub 打交道」**。
如果你只想学 CRUD，这节可以先跳过；但只要你想做真实的企业后台，
迟早要对接某个外部系统，GitHub 是最好的例子。

### 三个概念先搞懂

| 概念 | 是什么 | 在本工程哪里 |
|---|---|---|
| **PAT**（Personal Access Token） | GitHub 发给你的一串令牌，代表「以我的身份操作」 | 环境变量 `GITHUB_TOKEN` |
| **REST / GraphQL** | GitHub 的两套查询方式，字段风格不一样 | 两个独立的 `RestClient` |
| **Webhook** | GitHub 主动把事件推到你的服务器 | `POST /api/github/webhook` |

### 为什么 Token 只能走环境变量

Token 等同于你的账号密码。写进代码仓库 = 公开泄露（哪怕仓库是私有的，
也可能因为成员离职、CI 日志、依赖扫描而外流）。
所以本工程的做法是：**配置文件里只写 `${GITHUB_TOKEN:}`（读环境变量）**，
没配就返回一句友好提示，**绝不因为「没配 Token」就启动失败**，
更不会把 Token 打进日志或返回给前端。

### 想改 X，就动这里（GitHub 模块）

| 想改的东西 | 改哪个文件 |
|---|---|
| GitHub 地址、默认仓库、超时 | `modules/github/config/GithubProperties.java` + `application.yml` |
| 请求头（UA / Accept / API 版本） | `modules/github/config/GithubClientConfig.java` |
| 调用哪个 GitHub 接口 | `modules/github/service/GithubApiService.java` |
| GraphQL 查询语句 | `modules/github/service/GithubGraphqlService.java` 的 `OVERVIEW_QUERY` |
| 同步规则、状态映射 | `modules/github/service/GithubIssueSyncService.java` |
| Webhook 签名校验 | `modules/github/service/GithubWebhookService.java` |
| 任务↔Issue 的关联表 | `src/main/resources/db/migration/V3__github_issue_link.sql` |

### 三个必须记住的安全常识

1. **Webhook 是公开入口**，必须验签名（HMAC-SHA256），否则谁都能伪造「Issue 被关了」的事件。
2. **验签必须用原始字节**：把 JSON 解析成对象再序列化回去，字节变了，签名必然对不上。
3. **签名比较要用常量时间算法**（`MessageDigest.isEqual`），否则能用响应时间逐字节猜出正确签名。

### 怎么试用

```bash
# 1. 设 token（没有就去 GitHub 设置页生成，勾选 repo 权限）
export GITHUB_TOKEN=ghp_xxxxxxxx
export GITHUB_OWNER=ZhSMM
export GITHUB_REPO=taskhub

# 2. 启动应用后登录
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" -d '{"username":"admin","password":"123456"}'

# 3. 看仓库看板
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/github/dashboard
```

细节和踩过的坑见 [README 第十二章](../README.md#十二github-集成模块modulesgithub)。

---

## 三、想改 X，就动这里

| 想改的东西 | 改哪个文件 |
|---|---|
| 服务端口、日志级别、虚拟线程开关 | `application.yml` |
| 开发/生产数据库连接 | `application-dev.yml` / `application-prod.yml` |
| 建表结构 | `src/main/resources/db/migration/V2__xxx.sql`（**别改 V1**） |
| 演示账号和密码 | `config/DataSeeder.java` |
| 统一响应格式 | `common/api/Result.java` |
| 错误码 | `common/api/ErrorCode.java` |
| 异常怎么转响应 | `common/exception/GlobalExceptionHandler.java` |
| 哪些接口免登录 | `config/SecurityConfig.java` |
| Token 密钥与有效期 | `application.yml` + `security/JwtTokenProvider.java` |
| 角色权限规则 | `config/SecurityConfig.java`（URL 级）+ 各 Service（数据级） |
| 任务状态流转规则 | `modules/task/service/TaskStatusMachine.java` |
| 分页默认条数与上限 | `common/api/PageQuery.java` |
| 允许的跨域来源 | `application.yml` 的 `app.cors.allowed-origins` |
| 新增一个业务模块 | 照抄 `modules/task/`：entity/repository/service/controller/dto |
| GitHub 接口地址与默认仓库 | `application.yml` 的 `github.*` |
| GitHub 请求头与命名策略 | `modules/github/config/GithubClientConfig.java` |
| Issue↔任务的同步规则 | `modules/github/service/GithubIssueSyncService.java` |

---

## 四、自测题（先自己答，再看答案）

1. `TaskController` 里能不能直接调用 `BizTaskRepository`？为什么？
2. `SysUser` 有 `passwordHash` 字段，为什么 `UserResponse` 里没有？
3. `@Transactional` 标在 Controller 方法上有什么问题？
4. 为什么 `UserService#page` 里的角色查询可能出现 N+1？该怎么改？
5. `TaskService#changeStatus` 里为什么要先查状态机、再查权限，顺序能换吗？
6. 两个请求同时修改同一个任务，第二个请求会收到什么？为什么？
7. 已删除的任务为什么还能在 H2 控制台里查到？
8. `GET /api/tasks` 不带 Token 返回 401，`GET /api/audit-logs` 用普通用户的 Token 返回 403，区别在哪一层判定？
9. `@SQLRestriction("deleted = false")` 加在实体上之后，Repository 的查询方法还需要手写这个条件吗？
10. 为什么 `@WebMvcTest` 里要额外 mock 一个 `JwtTokenProvider`？
11. GitHub 模块为什么要给 REST API 和 GraphQL API 建**两个** `RestClient`？
12. Webhook 校验签名时，为什么必须用请求体的原始字节，不能用解析后的对象？
13. 本地任务状态是 `TODO`，而 GitHub 上的 Issue 被关闭了，同步时会发生什么？

<details>
<summary><b>参考答案</b></summary>

1. **不能。** 分层被破坏，Service 层的存在意义就没了，事务、权限校验也没地方放。Controller 只该认识 Service。
2. **防泄露。** Entity 是数据库结构，Response VO 是对外契约；VO 只放允许暴露的字段，密码哈希必须挡掉。
3. **事务边界错了。** 事务应覆盖「一次业务操作」，标在 Controller 上会把多个 Service 调用包进一个大事务，
   还会让 Web 层和事务耦合。应标在 Service 方法。
4. **每个用户都要再查一次角色表**（1 + N 次查询）。改法：Repository 方法上加
   `@EntityGraph(attributePaths = "roles")`，或在列表查询里用一次 `group by` 批量统计（本工程评论数就是这么做的）。
5. **不能随便换。** 两者都是「拒绝」的理由，顺序只影响错误信息。习惯上先校验业务规则（409 状态冲突），
   再校验权限（403），因为权限通常是外部约束、业务规则是内部约束。
6. **409 + `TASK_CONCURRENT_MODIFIED`。** `@Version` 乐观锁：后提交者的 UPDATE 影响 0 行，
   Hibernate 抛 `OptimisticLockingFailureException`，全局异常处理器把它转成 409。
7. **因为是逻辑删除。** 只把 `deleted` 置为 true，数据仍在表里，只是查询自动过滤掉了，所以能在控制台看到。
8. **401 在过滤器链的授权阶段判定**（没有身份）；**403 在方法级权限判定**（有身份但角色不够）。
   两者分别由 `RestAuthenticationEntryPoint` 和 `RestAccessDeniedHandler` 输出。
9. **不需要。** Hibernate 会自动把限制条件加到该实体的每条 SQL 上，这正是它比手写 where 更省事的地方。
10. **因为 `@WebMvcTest` 切片会加载 Filter 类型的 Bean**（`JwtAuthenticationFilter` 是 Filter），
    但它依赖的 `JwtTokenProvider` 是普通组件、不在切片范围内，容器启动时会报
    "No qualifying bean of type JwtTokenProvider"。用 `@MockitoBean` 补上即可。
11. **因为两个 API 的字段风格不一样。** GitHub 的 REST 返回 snake_case（`stargazers_count`），
    GraphQL 返回 camelCase（`stargazerCount`，因为那是 schema 里定义的驼峰名）。
    用同一个 JSON 命名策略，必然有一边全解析成 `null`。
    顺带：GraphQL 的地址不能用 `baseUrl` + `.uri("/")` 拼，否则路径会被重置回根目录变成 404。
12. **因为签名是对请求体逐字节算的。** 如果先让 Spring 把 JSON 解析成对象、再重新序列化，
    空格、字段顺序、日期格式都可能变，算出来的 HMAC 必然对不上。
    所以 Controller 里用 `@RequestBody byte[]` 拿到原始字节再交给服务层。
13. **不会硬改，会被状态机拦下。** `TODO → DONE` 不在 `TaskStatusMachine` 允许的流转里
    （`TODO` 只能到 `DOING` 或 `CANCELED`），所以同步逻辑保留原状态，
    并在返回结果和服务端日志里说明「不允许流转」，把决定权留给人。
    这正是「同步不能绕过业务规则」的体现。

</details>

---

## 五、常见报错速查

| 报错关键字 | 原因 | 解决 |
|---|---|---|
| `No qualifying bean of type 'xxx'` | 缺依赖，或切片测试没加载到 | 补 `@MockitoBean`；或检查扫描路径 |
| `LazyInitializationException` | 在事务外访问了懒加载关联 | 把访问放进 `@Transactional` 方法，或用 `join fetch` |
| `Table 'xxx' not found` | 没建表 / Flyway 没跑 | 检查 `db/migration` 路径与 `spring.flyway.enabled` |
| `Access denied for user` | MySQL 账号密码错 | 检查环境变量 `MYSQL_USER`/`MYSQL_PASSWORD` |
| `expected "., COMMENT, PRIMARY..."` | H2 不认 MySQL 的列内联 `COMMENT` | 建表 SQL 只用两边通用的语法（见 V1 脚本注释） |
| `Port 8080 was already in use` | 端口被占 | `--server.port=9090` 或停掉占用进程 |
| `JWT expired` | Token 过期 | 重新登录；或调大 `jwt.expire-seconds` |
| `could not find method` / 编译不过 | 照着 Boot 3 的教程写 | 看 README 第八节的对照表 |
| `Cannot invoke "xxx" because it is null` | `@Autowired` 字段注入 + 测试没起容器 | 改构造器注入；或给测试加 `@SpringBootTest` |
| `cannot find symbol: class PaginationInnerInterceptor` | MyBatis-Plus 3.5.9+ 把分页插件拆到了独立模块 | 加依赖 `com.baomidou:mybatis-plus-jsqlparser` |
| `cannot find symbol: class DigestUtil` | Hutool 的加密工具在 crypto 包下 | 改成 `cn.hutool.crypto.digest.DigestUtil` |
| `RedisConnectionFailureException` | 本地没装 Redis | 属正常现象（demo 会返回友好提示）；要真用就装 Redis |
| `wget: Failed to fetch ...apache-maven-...-bin.zip` | CI 机器上 wrapper 下载 Maven 失败 | CI 改用预装的 `mvn`，本地仍用 `./mvnw` |
| `Unsupported Database: MySQL 8.4` | Flyway 10+ 把 MySQL 支持拆到了独立模块，`flyway-core` 里没有 | 加依赖 `org.flywaydb:flyway-mysql`（**H2 跑不出来，只有连真 MySQL 才暴露**） |
| `Host '127.0.0.1' is not allowed to connect` | MySQL 只建了 `root@localhost`，而客户端开了 `skip-name-resolve` | 关掉 `skip-name-resolve`，或给 `127.0.0.1` 单独建账号 |
| `Could not resolve placeholder 'JWT_SECRET'` | `prod` profile 故意不给默认值 | 用环境变量注入 `JWT_SECRET`（这是设计，不是 bug） |
| `Unsupported Database: MySQL 8.4` | Flyway 10+ 把 MySQL 支持拆到了独立模块，`flyway-core` 里没有 | 加依赖 `org.flywaydb:flyway-mysql`（**H2 跑不出来，只有连真 MySQL 才暴露**） |
| `未配置 GitHub 凭证` | 没设 `GITHUB_TOKEN` 环境变量 | 设环境变量；不设也能跑其它功能（**这是设计，不是 bug**） |
| GitHub API 返回 403 | ①漏了 `User-Agent` 头 ②超出频率限制 ③Token 权限不够 | 检查 `GithubClientConfig` 里的 UA；看 `GET /api/github/rate-limit` 剩余额度；确认 PAT 勾了 `repo` |
| GraphQL 返回 200 但 `data` 是 null | GraphQL 的错误在 `errors` 数组里，不在 HTTP 状态码 | 看响应体的 `errors` 字段（本模块已自动检查并翻译成业务异常） |
| `ClassCastException: LinkedHashMap cannot be cast to Xxx` | 用 `body(Xxx.class)` 读带泛型的响应 | 改用 `body(new ParameterizedTypeReference<Xxx<Yyy>>() {})` |

---

## 六、再往后学

1. **加一个模块**：照着 `modules/task/` 复制一套，试试「新任务类型」业务。
2. **换持久层**：把 `UserRepository` 改成 MyBatis-Plus，感受两种写法的差别。
3. **加缓存**：`spring-boot-starter-cache` + Redis，给角色查询加缓存。
4. **加多环境**：`application-test.yml` / `application-prod.yml`，用 Docker Compose 起 MySQL。
5. **接前端**：用 `spring-boot-starter-webmvc` 自带的静态资源，把 Vue/React 打包进去。
6. **上生产**：加 `spring-boot-starter-actuator` 的监控端点、Prometheus 指标、Gateway 限流。
