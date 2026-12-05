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
| 数据库 | 开发：H2 内存库 ｜ 生产：MySQL 8（已实测 8.4.9 LTS） |
| 安全 | Spring Security 7 + JWT |
| 外部集成 | **GitHub REST API + GraphQL API + Webhook**（`modules/github`，已真连实测） |
| 其它 | Bean Validation · AOP 审计日志 · Actuator · JUnit 5 + Mockito + MockMvc |

---

## 一、环境要求

| 工具 | 要求 | 检查命令 |
|---|---|---|
| JDK | 17 以上（推荐 **21**） | `java -version` |
| Maven | 3.6.3 以上（推荐 3.9+） | `mvn -v` |
| MySQL（可选） | 8.0 以上（实测 **8.4.9 LTS**） | `mysql --version` |

> 本机情况：Maven 3.9.16 运行在 JDK 21 上，可直接使用。
> 注意本机 Gradle 是 8.13，**低于 Spring Boot 4 要求的 8.14**，所以本工程用 Maven。

> 日常学习用 H2 内存库就够了，**MySQL 只有在按[第十章](#十mysql-8-真实部署验证实测)做真实部署验证时才需要**。
> 第十章里那份「绿色版 MySQL」不装系统服务、不写注册表，随时可以整个删掉。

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
    │       ├── toolkit/             # 常用框架实战：MyBatis-Plus / 缓存 / Redis / MapStruct / Hutool / EasyExcel / 定时任务
    │       └── github/              # GitHub 集成：REST 看板 / GraphQL / Issue↔任务同步 / Webhook
    ├── main/resources/
    │   ├── application.yml          # 主配置
    │   ├── application-dev.yml      # 开发配置（H2）
    │   ├── application-prod.yml     # 生产配置（MySQL）
    │   └── db/migration/            # Flyway 建表脚本（V1 基础表 / V2 演示表 / V3 GitHub 关联表）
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
| `GithubApiServiceTest` | 单元（MockRestServiceServer） | REST 请求的 URL/参数/请求体、snake_case 映射、错误翻译 |
| `GithubGraphqlServiceTest` | 单元（MockRestServiceServer） | GraphQL 请求体、`errors` 数组里的真错误 |
| `GithubIssueSyncServiceTest` | 单元（Mockito） | push/pull 行为、状态映射、状态机拦截 |
| `GithubWebhookServiceTest` | 单元（Mockito） | HMAC 签名校验（对/错/被篡改）、事件处理 |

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

完整的、可复制粘贴的步骤见[第十章](#十mysql-8-真实部署验证实测)。
⚠️ 里面还记了一个**只连真 MySQL 才会暴露**的坑：Flyway 少了 `flyway-mysql` 依赖会直接启动失败。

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

**Q：GitHub 相关的接口报「未配置 GitHub 凭证」**
说明没设置 `GITHUB_TOKEN` 环境变量。这是刻意的——Token 只能走环境变量注入。
详见[第十二章](#十二github-集成模块modulesgithub)。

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

## 十、MySQL 8 真实部署验证（实测）

这一章记录的是**真的把应用连到 MySQL 8.4.9 上跑一遍**的结果，
不是「理论上应该可以」。下面每一条都是本机实测输出。

### 10.1 验证结论

| 验证项 | 实测结果 |
|---|---|
| 数据库版本 | MySQL Community Server **8.4.9**（8.4 是当前 LTS 分支） |
| 字符集 / 排序规则 | `utf8mb4` / `utf8mb4_0900_ai_ci`（能存 emoji） |
| Flyway 迁移 | V1、V2 两个脚本**从零建表成功**，`flyway_schema_history` 记录完整 |
| 迁移幂等性 | 第二次启动输出 `Schema 'taskhub' is up to date. No migration necessary.` |
| `prod` profile 冷启动 | 成功（9.3 秒） |
| `prod` profile 缺 `JWT_SECRET` | **按设计拒绝启动**：`Could not resolve placeholder 'JWT_SECRET'` |
| `prod` profile 不自动建演示账号 | 确认（`DataSeeder` 带 `@Profile("dev")`） |
| **44 项 HTTP 冒烟测试** | **44 通过 / 0 失败**（含 401 / 403 / 409 / 400 分支） |
| 20 项单元 / 切片 / 集成测试 | 全绿（加不加 MySQL 都不影响） |
| Actuator 健康检查 | `"db": {"details": {"database": "MySQL"}, "status": "UP"}` |
| 逻辑删除 | 库里 `deleted=1`，接口再查返回 404 |
| 乐观锁 | `version` 从 0 自增到 5（每次状态流转 +1） |
| 中文存储 | `张三` = 2 字符 / 6 字节（utf8mb4 正确，没有乱码） |
| 审计日志 | AOP 切面真实写入 `sys_audit_log`（含 username / uri / result / duration_ms） |

### 10.2 先准备一个 MySQL 8

生产环境用 MySQL 8 是标配。本机没装的话，有两种走法。

**走法 A：官方安装包（要长期用就选这个）**

从 <https://dev.mysql.com/downloads/mysql/> 下 **MySQL Installer for Windows**，
或直接下 MSI：<https://cdn.mysql.com/Downloads/MySQL-8.4/mysql-8.4.9-winx64.msi>

```powershell
# 静默安装（需要管理员权限）
winget install --id Oracle.MySQL --source winget --version 8.4.9
```

装完会让你设 root 密码，**记牢它**。

**走法 B：绿色版（不装系统服务，随时能整个删掉）**

不想往系统里装东西，可以用 Windows 的「管理安装」把 MSI 解压出来自己跑：

```powershell
# 1) 下载（129.8 MB）
$ua = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/137.0.0.0'
Invoke-WebRequest 'https://cdn.mysql.com/Downloads/MySQL-8.4/mysql-8.4.9-winx64.msi' `
  -OutFile "$env:TEMP\mysql-8.4.9-winx64.msi" -Headers @{ 'User-Agent' = $ua }

# 2) 校验 SHA256（和 winget 官方清单里的值一致才继续往下走）
(Get-FileHash "$env:TEMP\mysql-8.4.9-winx64.msi" -Algorithm SHA256).Hash.ToLower()
# 期望：7c3caede97bb4af923505a92e0b9c9fab1e5074a841b632387af7fb059afbd1e

# 3) 「管理安装」= 只解压文件，不注册 Windows 服务、不写注册表
msiexec /a "$env:TEMP\mysql-8.4.9-winx64.msi" /qn TARGETDIR="C:\Users\19114\DevTools\mysql-8.4.9"

# 4) 挪到没有空格的路径（MySQL 对路径里的空格比较敏感）
Move-Item "C:\Users\19114\DevTools\mysql-8.4.9\PFiles64\MySQL\MySQL Server 8.4" `
          "C:\Users\19114\DevTools\mysql-8.4.9\server"
```

然后写一份 `my.ini`（**路径一律用正斜杠**，反斜杠在 ini 里是转义符）：

```ini
[mysqld]
basedir=C:/Users/19114/DevTools/mysql-8.4.9/server
datadir=C:/Users/19114/DevTools/mysql-8.4.9/data
port=3307
mysqlx=0
character-set-server=utf8mb4
collation-server=utf8mb4_0900_ai_ci
default-time-zone=+08:00
log-error=C:/Users/19114/DevTools/mysql-8.4.9/mysql-error.log
pid-file=C:/Users/19114/DevTools/mysql-8.4.9/mysql.pid

[client]
port=3307
default-character-set=utf8mb4
```

初始化、启动、停机：

```powershell
$root = 'C:\Users\19114\DevTools\mysql-8.4.9'
$bin  = "$root\server\bin"

# 初始化数据目录（--initialize-insecure：root 空密码，只适合本地）
& "$bin\mysqld.exe" "--defaults-file=$root\my.ini" --initialize-insecure --console

# 启动（前台跑，Ctrl+C 停）
& "$bin\mysqld.exe" "--defaults-file=$root\my.ini" --console

# 停机（比 Ctrl+C 优雅，会做一次干净的 checkpoint）
& "$bin\mysqladmin.exe" "--defaults-file=$root\my.ini" -uroot shutdown
```

> ⚠️ **两个实测踩到的坑**
> 1. **端口用 3307**：默认 3306 容易和机器上已有的 MySQL 撞车。
> 2. **别开 `skip-name-resolve`**：`--initialize-insecure` 只创建了 `root@localhost`。
>    开了这个选项，TCP 连 127.0.0.1 会被当成 `127.0.0.1` 而不是 `localhost`，
>    直接报 `Host '127.0.0.1' is not allowed to connect to this MySQL server`。

### 10.3 建库建号

```powershell
$mysql = 'C:\Users\19114\DevTools\mysql-8.4.9\server\bin\mysql.exe'
& $mysql -uroot -h 127.0.0.1 -P 3307 -e @"
CREATE DATABASE taskhub DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'taskhub'@'%' IDENTIFIED BY '你的强密码';
GRANT ALL PRIVILEGES ON taskhub.* TO 'taskhub'@'%';
FLUSH PRIVILEGES;
"@
```

> 密码别写进仓库。生产环境用 `MYSQL_PASSWORD` 环境变量注入。
> 应用账号只授权 `taskhub.*`，**不要直接用 root 连业务库**。

### 10.4 启动（prod profile）

```powershell
# 生产配置全在 application-prod.yml 里，敏感信息一律走环境变量
$env:SPRING_PROFILES_ACTIVE = 'prod'
$env:MYSQL_HOST      = '127.0.0.1'
$env:MYSQL_PORT      = '3307'
$env:MYSQL_DB        = 'taskhub'
$env:MYSQL_USER      = 'taskhub'
$env:MYSQL_PASSWORD  = '你的强密码'
$env:JWT_SECRET      = '至少 32 字节的随机串'   # 不给就启动失败，这是故意的

& 'C:\Users\19114\DevTools\jdk-21\bin\java.exe' -jar target\taskhub-0.0.1-SNAPSHOT.jar
```

启动成功的日志长这样：

```
The following 1 profile is active: "prod"
Database: jdbc:mysql://127.0.0.1:3307/taskhub?... (MySQL 8.4)
Migrating schema `taskhub` to version "1 - init"
Migrating schema `taskhub` to version "2 - demo product"
Successfully applied 2 migrations to schema `taskhub`, now at version v2
Started TaskHubApplication in 9.273 seconds
```

### 10.5 生产环境怎么建第一个管理员

`prod` profile **不会**自动创建 `admin / 123456` 这种默认账号
（`DataSeeder` 上有 `@Profile("dev")`），这是刻意的安全设计：默认密码进生产库就是事故。
所以第一次部署要手工建管理员：

```sql
-- 1) 建角色
INSERT INTO sys_role (code, name, description, created_at, updated_at, version, deleted)
VALUES ('ADMIN', '管理员', '拥有全部后台权限', NOW(), NOW(), 0, FALSE),
       ('USER',  '普通用户', '只能操作自己的任务', NOW(), NOW(), 0, FALSE);

-- 2) 建管理员（password_hash 填 BCrypt 密文，不是明文）
INSERT INTO sys_user (username, password_hash, nickname, email, status, created_at, updated_at, version, deleted)
VALUES ('admin', '<BCrypt 密文>', '超级管理员', 'admin@taskhub.dev', 1, NOW(), NOW(), 0, FALSE);

-- 3) 绑定角色
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u, sys_role r
WHERE u.username = 'admin' AND r.code = 'ADMIN';
```

BCrypt 密文怎么来？用 Spring Security 的 `BCryptPasswordEncoder` 算一下即可
（形如 `$2a$10$...`，末尾自带随机盐，**每次算出来都不一样，所以不能写死在 SQL 里**）。
如果只是本地验证，也可以先用 `dev` profile 启动一次，让 `DataSeeder` 帮你把数据建好，
再切回 `prod` —— 本次验证就是这么做的。

### 10.6 跑验证

```powershell
# 冒烟测试（44 项，会发真实 HTTP 请求打接口）
pwsh -NoProfile -File .\scripts\smoke-test.ps1 http://localhost:8080
```

实测输出：

```
通过 44 项，失败 0 项
```

### 10.7 这一章最大的收获：Flyway 少一个依赖

**这是本次真实部署抓出来的第一个 bug，也是「本地全绿、上线炸锅」的教科书案例。**

第一次连真 MySQL 启动，直接失败：

```
org.flywaydb.core.api.FlywayException: Unsupported Database: MySQL 8.4
  at org.flywaydb.core.internal.database.DatabaseTypeRegister.getDatabaseTypeForConnection(...)
```

**原因**：Flyway 10 开始把各数据库的支持拆成了独立模块，
`flyway-core` 里只剩通用逻辑，**MySQL 的实现搬到了 `flyway-mysql`**。
而 `spring-boot-starter-flyway` 只带 `flyway-core`，**不带** `flyway-mysql`。

**为什么本地跑 H2 时完全发现不了**：
H2 / HSQLDB / Derby 的实现仍然内置在 `flyway-core` 里，
所以 `mvn test` 20 项全绿、`mvn spring-boot:run` 一切正常——
只有真正连上 MySQL 才会炸。

**修法**（`pom.xml`，版本由 Spring Boot 的 flyway-bom 统一管理，别手写版本号）：

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-mysql</artifactId>
</dependency>
```

> 顺带说清楚一个容易混淆的点：`mysql-connector-j`（MySQL 驱动）**本来就在**依赖里。
> 所以「连不上库」和「连上了但 Flyway 报错」是两类完全不同的故障——
> 前者看 JDBC 连接，后者看 Flyway 的 DatabaseType 注册表。

### 10.8 部署检查清单

上线前照着这张表过一遍：

- [ ] `JWT_SECRET` 用环境变量注入，且**不是**仓库里的默认值
- [ ] `MYSQL_PASSWORD` 走环境变量，代码库里搜不到
- [ ] 数据库账号只授权 `taskhub.*`，不是 root
- [ ] `spring.jpa.hibernate.ddl-auto: none`（表结构只由 Flyway 管，严禁 `update`）
- [ ] `spring.flyway.baseline-on-migrate` 用在**空库**上没问题；已有数据的库要格外小心
      （它会在没有 `flyway_schema_history` 的非空库上打基线，导致 V1 不执行）
- [ ] `server.error.include-message: never`（生产不往外抛异常细节）
- [ ] `/actuator/health` 未授权只返回 `{"status":"UP"}`，带 Token 才给明细
- [ ] `spring.profiles.active=prod`，确认没把 `dev` 带上线（`dev` 会自动建演示账号）
- [ ] MySQL 端口别对公网开放
- [ ] 示例里的 JDBC 参数是 `useSSL=false`（本地验证方便），**生产建议改成 `useSSL=true`**
- [ ] MySQL 账号的密码强度、连接数上限（`max_connections`）按实际流量定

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

---

## 十二、GitHub 集成模块（modules/github）

这个模块演示**「你的后台系统怎么和 GitHub 打交道」**——这是真实项目里非常常见的需求：
把内部任务同步成 GitHub Issue、把仓库活跃度做进后台看板、接收 GitHub 的 Webhook 回调。

> 本章内容全部来自**真连 GitHub API 的实测**（用本机 `gh` 登录的 token 跑通了每一个接口）。
> 踩过的坑一个不落地写在 12.7 节，全是「不踩一次就不知道」的那种。

### 12.1 模块能做什么

| 能力 | 接口 | 看点 |
|---|---|---|
| **只读看板** | `GET /api/github/dashboard` | `RestClient` 调 REST API；一个接口聚合一屏数据（BFF 思路） |
| 仓库详情 | `GET /api/github/repo` | snake_case → camelCase 字段映射 |
| Issue / PR / 提交 / 贡献者 / 标签 | `GET /api/github/{issues,pulls,commits,contributors,labels}` | 分页参数、列表反序列化 |
| API 调用额度 | `GET /api/github/rate-limit` | GitHub 有频率限制（未认证 60/小时，认证 5000/小时） |
| **GraphQL** | `GET /api/github/graphql/overview` | 一次请求取多维数据；`errors` 数组里的真错误 |
| **Issue ↔ 任务同步** | `POST /api/github/sync/{push,pull}` | 双向同步、状态映射、差异比对 |
| **Webhook 接收** | `POST /api/github/webhook` | HMAC-SHA256 签名校验、原始字节、常量时间比较 |

### 12.2 快速开始

**第一步：生成 Personal Access Token（PAT）**

GitHub 右上角头像 → **Settings** → **Developer settings** → **Personal access tokens** →
**Tokens (classic)** → **Generate new token**：

- 勾选 `repo`（读写 Issue / 提交）
- 勾选 `read:org`（读组织信息，可选）
- 有效期建议设 30~90 天，别设「永不过期」
- 生成后**只显示一次**，立刻复制保存

**第二步：注入环境变量（Token 绝不能进代码仓库）**

```powershell
$env:GITHUB_TOKEN       = 'ghp_xxxxxxxxxxxxxxxx'
$env:GITHUB_OWNER       = 'ZhSMM'        # 默认值
$env:GITHUB_REPO        = 'taskhub'      # 默认值
$env:GITHUB_WEBHOOK_SECRET = '随便一个长字符串'   # 用 Webhook 时才需要
```

也可以用 `gh` CLI 已登录的 token：

```powershell
$env:GITHUB_TOKEN = (gh auth token)
```

**第三步：启动后调接口**

```powershell
# 登录拿 Token
$login = Invoke-RestMethod -Uri 'http://localhost:8080/api/auth/login' -Method Post `
  -ContentType 'application/json' -Body '{"username":"admin","password":"123456"}'
$h = @{ Authorization = "Bearer $($login.data.token)" }

# 看仓库看板
Invoke-RestMethod -Uri 'http://localhost:8080/api/github/dashboard' -Headers $h
```

> **没配 Token 也不会崩**：模块会返回「未配置 GitHub 凭证，请设置环境变量 GITHUB_TOKEN」，
> 业务错误码 `50001`。这一点和 toolkit 模块里「本地没装 Redis」的降级处理是一个思路。

### 12.3 REST 和 GraphQL 怎么选

| | REST API | GraphQL API |
|---|---|---|
| 入口 | `https://api.github.com/repos/{owner}/{repo}/...` | `https://api.github.com/graphql`（只有一个入口） |
| 想要什么 | 一个 URL 对应一种资源 | 在请求体里写 GraphQL 查询语句 |
| 字段风格 | **snake_case**（`stargazers_count`） | **camelCase**（`stargazerCount`） |
| 错误表达 | HTTP 4xx / 5xx | **HTTP 仍然是 200**，错误在响应体的 `errors` 数组里 |
| 适合 | 简单、固定的资源查询 | 一次要多个维度的聚合查询 |

所以本模块给两个 API **建了两个独立的 RestClient**，JSON 命名策略也不一样（见 12.7）。

### 12.4 Issue ↔ 任务同步怎么工作

**关联关系存在一张独立表 `github_issue_link` 里**（Flyway V3 建表）：

```
biz_task.id ──1:1── github_issue_link.task_id
                    ├─ repo_full_name   仓库全名
                    ├─ issue_number     Issue 编号
                    ├─ issue_state      open / closed
                    ├─ sync_state       LINKED / SYNCED / LOCAL_AHEAD / REMOTE_AHEAD / CONFLICT
                    └─ last_synced_at   上次同步时间
```

> **为什么不直接在 `biz_task` 上加两个字段？**
> 因为那样 task 模块就要「知道 GitHub 的存在」。拆成关联表后，
> 将来把同步目标换成 Jira、禅道，task 模块**一行都不用改**——这正是分层的价值。

**状态映射**（GitHub 只有 open/closed 两态，任务有五态）：

| 任务状态 | → GitHub Issue | GitHub Issue | → 任务状态 |
|---|---|---|---|
| `DONE` / `CANCELED` | `closed` | `closed` | `DONE` |
| `TODO` / `DOING` / `REVIEW` | `open` | `open` | 保持当前状态 |

**遇到状态机不允许的流转怎么办？**
比如本地任务是 `TODO`，而远端 Issue 被关了（`TODO → DONE` 不合法），
系统**不会硬改**，而是在同步结果里说明「不允许流转」，把决定权留给人。
这正是工程里 `TaskStatusMachine` 的价值——同步不能绕过业务规则。

**三个同步接口**：

```bash
# PUSH：把本地任务推成 GitHub Issue（已关联则更新）
POST /api/github/sync/push/{taskId}

# PULL：把 GitHub Issue 拉成本地任务（已关联则更新）
POST /api/github/sync/pull/{issueNumber}

# DIFF：只比对不改，列出「谁比谁新」
GET /api/github/sync/diff
```

DIFF 的判断依据是「本地任务更新时间」和「远端 Issue 更新时间」
分别跟「上次同步时间」比：

| 情况 | 类型 | 该怎么办 |
|---|---|---|
| 只有本地更新 | `LOCAL_AHEAD` | 该 push |
| 只有远端更新 | `REMOTE_AHEAD` | 该 pull |
| 两边都更新 | `CONFLICT` | 人工决定 |
| 都没更新 | `IN_SYNC` | 不用管 |

### 12.5 配置 Webhook（接收 GitHub 的事件推送）

**GitHub 侧**：仓库页 → **Settings** → **Webhooks** → **Add webhook** → **Webhook**：

| 字段 | 填什么 |
|---|---|
| Payload URL | 你的应用地址，例如 `https://your-domain.com/api/github/webhook` |
| Content type | `application/json` |
| Secret | 随便设一个长字符串，**和应用的 `GITHUB_WEBHOOK_SECRET` 一致** |
| Which events | 选 **Issues**（Individual events） |

**应用侧**：`application.yml` 里配 `github.webhook-secret: ${GITHUB_WEBHOOK_SECRET:}`。

**原理**：GitHub 每次推送都会用这个 secret 对请求体做一次 HMAC-SHA256，
把结果放在 `X-Hub-Signature-256: sha256=<hex>` 头里。
应用用同样的算法算一遍，对不上就拒绝——伪造请求的人因为没有 secret 就过不了这关。

**本地怎么调试？** GitHub 没法往 `localhost` 发 webhook，
所以本地用脚本模拟一次投递（签名自己算）：

```powershell
$secret = 'local-webhook-secret-for-verification'
$body   = '{"action":"closed","issue":{"number":1,"state":"closed"},"repository":{"full_name":"ZhSMM/taskhub"}}'
$bytes  = [System.Text.Encoding]::UTF8.GetBytes($body)
$hm     = [System.Security.Cryptography.HMACSHA256]::new([System.Text.Encoding]::UTF8.GetBytes($secret))
$sig    = 'sha256=' + ([BitConverter]::ToString($hm.ComputeHash($bytes))).Replace('-','').ToLower()

Invoke-WebRequest -Uri 'http://localhost:8080/api/github/webhook' -Method Post `
  -Headers @{ 'X-GitHub-Event'='issues'; 'X-Hub-Signature-256'=$sig } `
  -Body $bytes -ContentType 'application/json'
```

### 12.6 本次实测结果

在真实 `ZhSMM/taskhub` 仓库上跑出来的结果：

| 验证项 | 结果 |
|---|---|
| 仓库详情 | `full_name=ZhSMM/taskhub`、`stars=0`、`license=MIT`、`language=Java` |
| 提交记录 | 正确解析出 git 作者（`zhangs <1911472163@qq.com>`）与 GitHub 账号（`ZhSMM`）**两个不同的 author** |
| API 额度 | `core limit=5000 remaining=4992`（带 token 才是 5000，未认证只有 60） |
| GraphQL 概览 | `viewer=ZhSMM`、`commitCount=5`（与仓库实际提交数一致） |
| PUSH | 真实创建 Issue → https://github.com/ZhSMM/taskhub/issues/1 ，链接与 DIFF 均正确 |
| PULL | 从 Issue 拉回本地，任务标题按 `[优先级] ` 前缀正确剥离 |
| Webhook（错误签名） | **HTTP 403 拒绝** |
| Webhook（正确签名） | 处理成功，本地任务状态按状态机规则更新（`DOING → DONE`） |
| Webhook（状态机不允许） | `TODO → DONE` 被拦下并记录日志，**不硬改** |

> 验证结束后，测试用的 Issue、任务、关联记录都已清理，仓库保持干净。

### 12.7 踩到的 5 个坑（全是真的）

**坑 1：不带 `User-Agent` 直接 403**

GitHub 强制要求请求带 UA（为了识别客户端和做限流）。
本模块在 `GithubClientConfig` 里统一加了 `User-Agent`。
「为什么我的 GitHub API 返回 403」这类帖子，一半的答案是漏了这个头。

**坑 2：REST 是 snake_case，GraphQL 是 camelCase**

用同一个命名策略会有一边全解析成 `null`：
REST 的 `stargazers_count` 需要 `SNAKE_CASE` 策略映射成 `stargazersCount`，
而 GraphQL 返回的本来就是 `stargazerCount`，套上 `SNAKE_CASE` 反而对不上。
**所以两个 API 必须用两个不同的 JsonMapper。**

**坑 3：`baseUrl(...)` 配 `.uri("/")` 会把路径重置回站点根目录**

GraphQL 客户端一开始写成 `baseUrl("https://api.github.com/graphql")` + `.uri("/")`，
结果请求发到了 `https://api.github.com/` → **404**。
解决办法：GraphQL 客户端不设 baseUrl，直接用完整绝对地址 `.uri(properties.getGraphqlUrl())`。

**坑 4：`body(Class)` 拿不到泛型信息**

```java
// ❌ 这样写：data 字段会被塞成一个 LinkedHashMap，运行期强转直接 ClassCastException
.body(GraphqlEnvelope.class)

// ✅ 这样写：把泛型带上去，Jackson 才知道该解析成什么
.body(new ParameterizedTypeReference<GraphqlEnvelope<GraphqlOverview>>() {})
```

顺带一提，**Spring Framework 7 已经把 `bodyList(Class)` 这个方法删了**，
要取列表只能用 `body(new ParameterizedTypeReference<List<T>>() {})`。

**坑 5：GitHub 的 PATCH 传了 null 会真的把字段清空**

更新 Issue 时如果请求体里出现 `"title": null`，GitHub 会**把标题真的清空**。
所以本模块用 `Map` 只 `put` 非 null 的字段，而不是直接传一个对象。

> 另外两个安全相关的细节也写在了代码注释里：
> **Webhook 必须用原始字节校验签名**（解析过再序列化算出来的签名一定不同），
> **签名比较必须用常量时间算法**（`MessageDigest.isEqual`），否则能用响应时间侧信道逐字节猜签名。

### 12.8 安全须知

- Token 只在服务端使用，**任何接口都不会把它返回给前端**
- Token 只走环境变量，**绝不进代码仓库**（`GITHUB_TOKEN` / `GITHUB_WEBHOOK_SECRET`）
- 写操作（push / pull）限管理员（`@PreAuthorize("hasRole('ADMIN')")`）
- Webhook 入口在 `SecurityConfig` 里单独 `permitAll`（GitHub 不带我们的 JWT），
  身份验证完全靠 HMAC 签名
- GitHub 的 `User-Agent` 里不要写敏感信息

---

## 十三、持续集成（CI）

推送到 `main` 或提 PR 时，GitHub Actions 会在 Ubuntu + JDK 21 上自动跑一遍编译和测试：

```
.github/workflows/ci.yml
```

- 用 `actions/setup-java` 的 `cache: maven` 缓存依赖，第二次跑快很多
- 用 runner 上预装的 Maven 执行 `mvn -B verify`（**不是** `./mvnw`）

  > 为什么不用工程自带的 Maven Wrapper？
  > Wrapper 第一次运行要用 `wget` 去下载 Maven 发行包，而 GitHub 的 runner 上
  > `wget` 有时会**静默失败**（退出码 0 但文件是空的），导致 CI 莫名挂掉。
  > runner 本来就预装了 Maven，直接用更稳。本地开发仍然推荐用 `./mvnw`。
- 测试报告（surefire-reports）以 artifact 形式上传，失败时能在网页上直接看

看运行结果：仓库页面的 **Actions** 标签，或
`gh run list --repo ZhSMM/taskhub`。

本地跑和 CI 跑的是同一套命令，所以「本地绿、CI 」基本不会发生。

---

## 十四、许可证

[MIT](LICENSE) —— 可自由用于学习、二次开发和商业项目，保留版权声明即可。
