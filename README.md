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
| **38 项 HTTP 冒烟测试** | **38 通过 / 0 失败**（含 401 / 403 / 409 / 400 分支） |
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
# 冒烟测试（38 项，会发真实 HTTP 请求打接口）
pwsh -NoProfile -File .\scripts\smoke-test.ps1 http://localhost:8080
```

实测输出：

```
通过 38 项，失败 0 项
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

## 十二、持续集成（CI）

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

## 十三、许可证

[MIT](LICENSE) —— 可自由用于学习、二次开发和商业项目，保留版权声明即可。
