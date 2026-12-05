# TaskHub · Spring Boot 4 后台示例系统

[![CI](https://github.com/ZhSMM/taskhub/actions/workflows/ci.yml/badge.svg)](https://github.com/ZhSMM/taskhub/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.9%2B-C71A37?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

> 一个用来**系统学一遍 Java 后端**的示例工程：单体分层架构，把企业后台开发里 90% 的通用能力
> （认证鉴权、CRUD、分页、参数校验、统一异常、审计日志、乐观锁、测试、可观测）一次串起来。
>
> **每一个 Java 文件都有中文教学注释**，从「它在架构中的位置」到「为什么这么写」都有说明。

| | |
|---|---|
| 框架 | Spring Boot **4.2.0**（2026-11-19 发布的最新 GA） |
| 语言 | Java 21 (LTS) |
| 构建 | Maven 3.9+ |
| 数据层 | Spring Data JPA + Hibernate + Flyway |
| 数据库 | 开发：H2 内存库 ｜ 生产：MySQL 8 |
| 安全 | Spring Security 7 + JWT |
| 其它 | Bean Validation · AOP 审计日志 · Actuator · JUnit 5 + Mockito + MockMvc |

---

## 一、环境要求

| 工具 | 要求 | 检查命令 |
|---|---|---|
| JDK | 17 以上（推荐 **21**） | `java -version` |
| Maven | 3.6.3 以上（推荐 3.9+） | `mvn -v` |

> 本机情况：Maven 3.9.16 运行在 JDK 21 上，可直接使用。
> 注意本机 Gradle 是 8.13，**低于 Spring Boot 4 要求的 8.14**，所以本工程用 Maven。

> ⚠️ **本机的一个坑**：PATH 上的 `java` 是 **17.0.13**，而本工程按 **Java 21** 编译。
> 所以 `mvn spring-boot:run` 没问题（Maven 自己跑在 JDK 21 上），
> 但直接 `java -jar` 会报 `UnsupportedClassVersionError`。
> 解决办法二选一：
> ```bash
> # 方案一：用 JDK 21 的 java 启动
> C:\Users\19114\DevTools\jdk-21\bin\java.exe -jar target\taskhub-0.0.1-SNAPSHOT.jar
> # 方案二：先把 JAVA_HOME 指到 JDK 21 再启动
> $env:JAVA_HOME = 'C:\Users\19114\DevTools\jdk-21'; java -jar target\taskhub-0.0.1-SNAPSHOT.jar
> ```

---

## 二、快速开始（三步）

```bash
# 1. 进入工程目录
cd taskhub

# 2. 启动（首次会下载依赖，约 1~3 分钟；用 H2 内存库，无需装数据库）
mvn spring-boot:run
#    或者用工程自带的 Maven Wrapper（不要求本机装 Maven）
#    ./mvnw spring-boot:run

# 3. 另开一个终端，验证
curl http://localhost:8080/actuator/health
```

看到 `Started TaskHubApplication in x seconds` 就成功了。

**演示账号**（dev 环境启动时自动创建，密码都是 `123456`）：

| 用户名 | 密码 | 角色 | 说明 |
|---|---|---|---|
| `admin` | `123456` | ADMIN | 管理员，能建用户、看审计日志 |
| `zhangsan` | `123456` | USER | 普通用户 |
| `lisi` | `123456` | USER | 普通用户 |

**一键跑完所有接口的冒烟测试**（需要应用已在运行）：

```bash
pwsh -File scripts/smoke-test.ps1
```

---

## 三、接口清单

统一前缀 `/api`，统一响应体 `Result<T>`，分页参数 `page`（从 1 开始）+ `size`。

### 认证

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/api/auth/login` | 登录，返回 JWT | 公开 |
| POST | `/api/auth/register` | 注册（只能拿到 USER 角色） | 公开 |
| GET | `/api/auth/me` | 当前登录用户 | 登录 |
| POST | `/api/auth/logout` | 登出 | 登录 |

### 用户与角色

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/api/users` | 创建用户 | ADMIN |
| GET | `/api/users` | 分页列表（`keyword` / `status` 过滤） | 登录 |
| GET | `/api/users/{id}` | 用户详情 | 登录 |
| PUT | `/api/users/{id}` | 更新资料 | 登录 |
| PUT | `/api/users/{id}/password` | 修改密码 | 登录 |
| PUT | `/api/users/{id}/status` | 启用/禁用 | ADMIN |
| PUT | `/api/users/{id}/roles` | 分配角色 | ADMIN |
| DELETE | `/api/users/{id}` | 删除（逻辑删除） | ADMIN |
| GET | `/api/roles` | 角色列表 | 登录 |
| POST/PUT/DELETE | `/api/roles` | 角色增改删 | ADMIN |

### 任务

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/tasks` | 创建任务（状态固定 TODO） |
| GET | `/api/tasks` | 分页 + 过滤：`keyword`/`status`/`priority`/`assigneeId`/`creatorId` |
| GET | `/api/tasks/{id}` | 任务详情 |
| PUT | `/api/tasks/{id}` | 更新任务 |
| PATCH | `/api/tasks/{id}/status` | 状态流转（状态机校验 + 权限校验） |
| PUT | `/api/tasks/{id}/assignee` | 指派 / 转派 |
| DELETE | `/api/tasks/{id}` | 删除（逻辑删除） |
| POST | `/api/tasks/{id}/comments` | 新增评论 |
| GET | `/api/tasks/{id}/comments` | 评论列表 |

### 日志与运维

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/audit-logs` | 操作日志查询（ADMIN） |
| GET | `/actuator/health` | 健康检查 |
| GET | `/h2-console` | H2 控制台（仅 dev） |

### 调接口的完整例子

```bash
# 1) 登录拿 Token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'

# 2) 复制返回的 token，之后每个请求都带上
TOKEN=<把 token 粘这里>

# 3) 创建一个任务
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"title":"写完 README","content":"这是描述","priority":"HIGH"}'

# 4) 推进状态：TODO → DOING → REVIEW → DONE
curl -X PATCH http://localhost:8080/api/tasks/1/status \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"status":"DOING"}'
```

---

## 四、统一响应与错误码

```jsonc
{
  "code": 0,                    // 0 = 成功，非 0 = 错误
  "message": "ok",              // 给人看的提示
  "data": { },                  // 业务数据，失败时为 null
  "timestamp": "2026-12-03T23:10:00",
  "traceId": "3f2a9c1b4d7e8f01" // 排查问题时把它发给后端
}
```

| 段位 | 含义 | 示例 |
|---|---|---|
| `0` | 成功 | — |
| `400xx` | 参数校验失败 | `40001` 参数不合法 |
| `401xx` | 未认证 / 登录失败 | `40101` 用户名或密码错误 |
| `403xx` | 无权限 | `40301` 无权访问该资源 |
| `404xx` | 资源不存在 | `40403` 任务不存在 |
| `409xx` | 状态冲突 | `40903` 不允许的任务状态流转 |
| `500xx` | 服务端异常 | `50000` 系统内部错误 |

---

## 五、目录结构

```
taskhub/
├── pom.xml
├── scripts/smoke-test.ps1           # 冒烟测试脚本
├── docs/
│   ├── DESIGN.md                    # 设计文档
│   ├── design.html                  # 可视化设计页
│   └── BEGINNER.md                  # 入门指南（概念解释 + 自测题）
└── src/
    ├── main/java/com/example/taskhub/
    │   ├── TaskHubApplication.java  # 启动类
    │   ├── common/                  # 通用层：统一响应、错误码、异常、traceId
    │   ├── config/                  # 配置层：Security、CORS、数据初始化
    │   ├── entity/BaseEntity.java   # 实体基类：审计字段 + 乐观锁 + 逻辑删除
    │   ├── security/                # 安全层：JWT、过滤器、UserDetails
    │   └── modules/
    │       ├── auth/                # 认证模块
    │       ├── user/                # 用户与角色模块
    │       ├── task/                # 任务模块（含状态机）
    │       ├── audit/               # 审计日志（AOP）
    │       └── toolkit/             # 常用框架实战：MyBatis-Plus / 缓存 / Redis / MapStruct / Hutool / EasyExcel / 定时任务
    ├── main/resources/
    │   ├── application.yml          # 主配置
    │   ├── application-dev.yml      # 开发配置（H2）
    │   ├── application-prod.yml     # 生产配置（MySQL）
    │   └── db/migration/V1__init.sql # Flyway 建表脚本
    └── test/java/                   # 三层测试
```

---

## 六、测试

```bash
mvn test          # 跑全部测试
mvn test -Dtest=TaskStatusMachineTest   # 只跑一个测试类
```

| 测试类 | 层次 | 验证什么 |
|---|---|---|
| `TaskStatusMachineTest` | 单元（无 Spring） | 状态流转规则 |
| `UserServiceTest` | 单元（Mockito） | 重名拦截、密码哈希、逻辑删除 |
| `TaskControllerTest` | 切片（`@WebMvcTest`） | 参数校验 → 400、业务异常 → 404、统一响应结构 |
| `AuthIntegrationTest` | 集成（`@SpringBootTest`） | 登录 → Token → 鉴权全链路、401/403 |

---

## 七、常见问题

**Q：端口 8080 被占用**
```bash
# 改端口（三种任选）
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090
# 或改 application.yml： server.port
```

**Q：想看数据库里有什么**
浏览器打开 `http://localhost:8080/h2-console`
JDBC URL 填 `jdbc:h2:mem:taskhub`，用户名 `sa`，密码留空。

**Q：怎么切成 MySQL**
1. 建库：`CREATE DATABASE taskhub DEFAULT CHARSET utf8mb4;`
2. 设置环境变量：`MYSQL_USER`、`MYSQL_PASSWORD`、`JWT_SECRET`
3. 启动加 `--spring.profiles.active=prod`
4. Flyway 会自动在 MySQL 上建表（V1 脚本同时兼容 H2 和 MySQL）

**Q：改了实体但数据库结构没变**
表结构由 Flyway 管，Hibernate 不许自己改表。请新增一个迁移脚本：
`src/main/resources/db/migration/V2__xxx.sql`，**永远不要修改已发布的 V1**。

**Q：怎么重置演示数据**
H2 是内存库，重启应用数据就重置了。MySQL 的话：
```sql
DELETE FROM biz_task; DELETE FROM biz_task_comment; DELETE FROM sys_audit_log;
```

**Q：日志里的 traceId 是干什么的**
一次请求会打出多行日志，traceId 把它们串起来。用户报障时报这个 ID，
就能用 `grep 3f2a9c1b` 一次捞出整条链路的日志。

---

## 八、Spring Boot 4 的坑（照老教程写必踩）

| 坑 | Boot 3.x | Boot 4.x（本工程写法） |
|---|---|---|
| Jackson 包名 | `com.fasterxml.jackson.databind` | `tools.jackson.databind` |
| Jackson 注解包名 | `com.fasterxml.jackson.annotation` | **不变**，仍是这个 |
| Web starter | `spring-boot-starter-web` | `spring-boot-starter-webmvc` |
| 测试 starter | `spring-boot-starter-test` 统管 | 新增 `spring-boot-starter-webmvc-test` 按技术拆分 |
| Mock Bean | `@MockBean` / `@SpyBean` | `@MockitoBean` / `@MockitoSpyBean` |
| MockMvc | `@SpringBootTest` 自带 | 必须加 `@AutoConfigureMockMvc` |
| AOP starter | `spring-boot-starter-aop` | `spring-boot-starter-aspectj` |
| Undertow | 支持 | **已移除**，只剩 Tomcat 11 / Jetty 12.1 |
| Gradle | 7.x / 8.x | 8.14+ 或 9.x |
| 健康探针 | 默认关闭 | liveness / readiness 默认开启 |

更多细节见 [`docs/BEGINNER.md`](docs/BEGINNER.md)。

---

## 九、学习路线

按这个顺序读代码，每一步都对应一个可运行的里程碑：

1. `TaskHubApplication` → 搞懂启动流程、组件扫描、自动配置
2. `common/` → 搞懂统一响应、统一异常、traceId
3. `entity/BaseEntity` + `db/migration/V1__init.sql` → 搞懂实体映射、审计字段、乐观锁、逻辑删除
4. `modules/user/` → 搞懂一个标准 CRUD 模块怎么写（Entity→Repository→Service→Controller→DTO）
5. `security/` → 搞懂 Security 过滤链和 JWT
6. `modules/task/` → 搞懂状态机、业务级权限、动态查询
7. `modules/audit/` → 搞懂 AOP 切面
8. `src/test/` → 搞懂三层测试各自的边界

每一层要回答的问题见 [`docs/BEGINNER.md`](docs/BEGINNER.md) 末尾的「自测题」。

---

## 十一、常用框架实战（toolkit 模块）

主体模块用的是最「官方」的 Spring Boot 写法；`modules/toolkit` 把国内实际项目里
最常见的另外几种主流框架各演示一遍，让你横向对比「同一个需求，不同框架分别怎么写」。

| 框架 | 解决什么问题 | 演示接口 | 关键看点 |
|---|---|---|---|
| **MyBatis-Plus** 3.5.19 | ORM 增强 | `GET /api/toolkit/mybatis-plus/products` | 条件构造器、分页插件、自动填充、乐观锁、逻辑删除 |
| **Spring Cache + Caffeine** | 本地内存缓存 | `GET /api/toolkit/cache/roles/1` | `@Cacheable` / `@CacheEvict`，第二次请求走缓存 |
| **Spring Data Redis** | 分布式缓存/存储 | `GET /api/toolkit/redis/{key}` | `RedisTemplate` 操作；本地没装 Redis 会返回友好提示 |
| **MapStruct** 1.6.3 | 对象转换自动化 | `GET /api/toolkit/mapstruct/users/admin` | 编译期生成 Entity→VO 代码 |
| **Hutool** 5.8.48 | 工具方法集合 | `GET /api/toolkit/hutool` | 日期/字符串/加密/脱敏 |
| **EasyExcel** 4.0.3 | Excel 导入导出 | `GET /api/toolkit/excel/products` | 一行代码导出 xlsx |
| **@Scheduled + @Async** | 定时任务与异步 | `GET /api/toolkit/scheduler/status` | 自定义有界线程池，避免默认线程池打爆机器 |

### 为什么 MyBatis-Plus 也要讲

很多人学 Java 后端只学 JPA，但国内企业后台**绝大多数用的是 MyBatis / MyBatis-Plus**。
本工程把两套都放进来，你跑一遍就能感受到差别：

| 维度 | Spring Data JPA（主体模块） | MyBatis-Plus（toolkit 模块） |
|---|---|---|
| 查询方式 | `Specification` 动态条件 / `@Query` JPQL | `LambdaQueryWrapper` 条件构造器 |
| 字段名检查 | 编译期（JPQL 用属性名） | 编译期（Lambda 用方法引用） |
| 分页 | `Pageable` + `Page<T>` | `Page<T>` + 分页插件 |
| 逻辑删除 | `@SQLRestriction` 注解 | `@TableLogic` 注解 + 全局配置 |
| 乐观锁 | `@Version`（Hibernate 内置） | `@Version` + 乐观锁插件 |
| 常用 SQL | 框架生成 | 框架生成，复杂 SQL 自己写 |

### 三个「容易踩坑」的配置说明

1. **缓存用 Caffeine 而不是 Redis**：`application.yml` 里显式写了 `spring.cache.type: caffeine`。
   因为 Redis 也在 classpath 上时，Boot 会优先选 Redis 做缓存管理器，而本地没装 Redis。
   生产要换 Redis，只改这一行，**业务代码一行都不用动**。
2. **Redis 健康检查被关掉**：`management.health.redis.enabled: false`，
   否则没装 Redis 时 `/actuator/health` 会返回 503。
3. **MyBatis-Plus 要用 Boot 4 专用坐标**：`mybatis-plus-spring-boot4-starter`。
   老的 `mybatis-plus-spring-boot3-starter` 在 Boot 4 下自动配置不生效。

### MapStruct 生成的代码在哪

编译后看这个目录，能看到它自动生成的实现类：

```
target/generated-sources/annotations/com/example/taskhub/modules/toolkit/converter/UserConverterImpl.java
```

这正是「编译期生成代码」类框架的共同思路——**把易错的重复劳动交给编译器**。

### 关于 Lombok

Lombok（`@Data` / `@Slf4j` / `@Builder`）是国内最常见的库之一，但它靠注解处理器
在编译期改写字节码，代码在 IDE 里「看不见」，对刚入门的人反而增加理解成本，
所以本工程<b>没有引入</b>。等你熟悉了 IDEA 的插件和反射机制，可以自己加：

```xml
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <version>1.18.48</version>
    <scope>provided</scope>
</dependency>
```

---

## 十二、持续集成（CI）

推送到 `main` 或提 PR 时，GitHub Actions 会在 Ubuntu + JDK 21 上自动跑一遍编译和测试：

```
.github/workflows/ci.yml
```

- 用 `actions/setup-java` 的 `cache: maven` 缓存依赖，第二次跑快很多
- 用工程自带的 `./mvnw`，不依赖 runner 上预装的 Maven 版本
- 测试报告（surefire-reports）以 artifact 形式上传，失败时能在网页上直接看

看运行结果：仓库页面的 **Actions** 标签，或
`gh run list --repo ZhSMM/taskhub`。

本地跑和 CI 跑的是同一套命令，所以「本地绿、CI 」基本不会发生。

---

## 十三、许可证

[MIT](LICENSE) —— 可自由用于学习、二次开发和商业项目，保留版权声明即可。
