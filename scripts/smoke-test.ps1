# ============================================================================
# TaskHub 冒烟测试脚本
# ----------------------------------------------------------------------------
# 用法：先启动应用（mvn spring-boot:run），再执行：
#   pwsh -File scripts/smoke-test.ps1
#
# 它会按真实使用顺序把所有接口跑一遍，并打印每一步的 HTTP 状态码和响应，
# 方便你对照《README.md》里的接口清单逐条核对。
# ============================================================================

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$Base = if ($args.Count -gt 0) { $args[0] } else { 'http://localhost:8080' }

# 每次运行用带时间戳的用户名。
# 原因：接 H2 内存库时脚本可以随便重复跑，但接 MySQL（持久库）时，
# 上一次建出来的账号还在，再建同名账号会返回 409，脚本就会「假失败」。
$UserSuffix = (Get-Date -Format 'HHmmss')
$TestUser = "testuser$UserSuffix"

$script:Pass = 0
$script:Fail = 0

function Call {
    param(
        [string]$Method,
        [string]$Path,
        $Body = $null,
        [string]$Token = $null
    )
    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }
    $params = @{
        Uri         = "$Base$Path"
        Method      = $Method
        Headers     = $headers
        ContentType = 'application/json; charset=utf-8'
        TimeoutSec  = 20
    }
    if ($null -ne $Body) {
        $params['Body'] = ($Body | ConvertTo-Json -Depth 8 -Compress)
    }
    try {
        $resp = Invoke-WebRequest @params -UseBasicParsing
        return @{ Code = [int]$resp.StatusCode; Body = $resp.Content }
    } catch {
        $code = 0
        try { $code = [int]$_.Exception.Response.StatusCode } catch { }
        $text = $_.ErrorDetails.Message
        if (-not $text) { $text = $_.Exception.Message }
        return @{ Code = $code; Body = $text }
    }
}

function Check {
    param(
        [string]$Title,
        [int]$Actual,
        [int]$Expect,
        $Response = $null
    )
    if ($Actual -eq $Expect) {
        $script:Pass++
        Write-Host ("  [PASS] {0,-46} HTTP {1}" -f $Title, $Actual) -ForegroundColor Green
    } else {
        $script:Fail++
        Write-Host ("  [FAIL] {0,-46} HTTP {1} (期望 {2})" -f $Title, $Actual, $Expect) -ForegroundColor Red
        if ($Response) {
            Write-Host ("         响应: " + $Response) -ForegroundColor DarkYellow
        }
    }
}

function Section { param([string]$Name) Write-Host "`n== $Name ==" -ForegroundColor Cyan }

Write-Host "TaskHub 冒烟测试 -> $Base" -ForegroundColor Cyan

# ---------------------------------------------------------------------------
Section '1. 健康检查（公开接口）'
$r = Call GET '/actuator/health'
Check 'GET /actuator/health' $r.Code 200 $r.Body

# ---------------------------------------------------------------------------
Section '2. 未登录访问受保护接口 -> 应返回 401'
$r = Call GET '/api/tasks'
Check 'GET /api/tasks（无 Token）' $r.Code 401 $r.Body

# ---------------------------------------------------------------------------
Section '3. 登录'
$r = Call POST '/api/auth/login' @{ username = 'admin'; password = '123456' }
Check 'POST /api/auth/login' $r.Code 200 $r.Body
$login = $r.Body | ConvertFrom-Json
$Token = $login.data.token
Write-Host "     Token = $($Token.Substring(0, 32))..." -ForegroundColor DarkGray
Write-Host "     角色 = $($login.data.user.roles -join ',')" -ForegroundColor DarkGray

$r = Call POST '/api/auth/login' @{ username = 'admin'; password = 'wrong-password' }
Check 'POST /api/auth/login（密码错误）' $r.Code 401 $r.Body

# ---------------------------------------------------------------------------
Section '4. 当前登录用户'
$r = Call GET '/api/auth/me' $null $Token
Check 'GET /api/auth/me' $r.Code 200 $r.Body

# ---------------------------------------------------------------------------
Section '5. 参数校验 -> 应返回 400'
$r = Call POST '/api/tasks' @{ title = ''; content = '标题为空' } $Token
Check 'POST /api/tasks（标题为空）' $r.Code 400 $r.Body

# ---------------------------------------------------------------------------
Section '6. 用户模块'
$r = Call GET '/api/users?page=1&size=10' $null $Token
Check 'GET /api/users（分页）' $r.Code 200 $r.Body

$r = Call GET '/api/users?keyword=admin' $null $Token
Check 'GET /api/users?keyword=admin' $r.Code 200 $r.Body

$r = Call GET '/api/roles' $null $Token
Check 'GET /api/roles' $r.Code 200 $r.Body

$r = Call POST '/api/users' @{
        username  = $TestUser
        password  = '123456'
        nickname  = '测试用户'
        email     = "test$UserSuffix@taskhub.dev"
        phone     = '13800000000'
        roleIds   = @(2)
    } $Token
Check 'POST /api/users（管理员建号）' $r.Code 200 $r.Body

$r = Call POST '/api/users' @{
        username = $TestUser; password = '123456'; nickname = '重复'
    } $Token
Check 'POST /api/users（用户名重复）' $r.Code 409 $r.Body

# ---------------------------------------------------------------------------
Section '7. 任务模块'
$r = Call POST '/api/tasks' @{
        title     = '完成 TaskHub 学习工程'
        content   = '按 README 的 8 个步骤实现一遍'
        priority  = 'HIGH'
        assigneeId = 1
        dueAt     = '2026-12-31T18:00:00'
    } $Token
Check 'POST /api/tasks（创建任务）' $r.Code 200 $r.Body
$taskId = ($r.Body | ConvertFrom-Json).data.id
Write-Host "     新任务 id = $taskId" -ForegroundColor DarkGray

$r = Call GET "/api/tasks/$taskId" $null $Token
Check 'GET /api/tasks/{id}' $r.Code 200 $r.Body

$r = Call GET '/api/tasks?page=1&size=10&status=TODO' $null $Token
Check 'GET /api/tasks?status=TODO' $r.Code 200 $r.Body

$r = Call PATCH "/api/tasks/$taskId/status" @{ status = 'DOING' } $Token
Check 'PATCH /api/tasks/{id}/status（TODO→DOING）' $r.Code 200 $r.Body

$r = Call PATCH "/api/tasks/$taskId/status" @{ status = 'DONE' } $Token
Check 'PATCH 状态（DOING→DONE，合法）' $r.Code 200 $r.Body

$r = Call PATCH "/api/tasks/$taskId/status" @{ status = 'TODO' } $Token
Check 'PATCH 状态（DONE→TODO，非法）' $r.Code 409 $r.Body

$r = Call PUT "/api/tasks/$taskId/assignee" @{ assigneeId = 2 } $Token
Check 'PUT /api/tasks/{id}/assignee（转派）' $r.Code 200 $r.Body

$r = Call POST "/api/tasks/$taskId/comments" @{ content = '收到，我来跟进' } $Token
Check 'POST /api/tasks/{id}/comments' $r.Code 200 $r.Body

$r = Call GET "/api/tasks/$taskId/comments" $null $Token
Check 'GET /api/tasks/{id}/comments' $r.Code 200 $r.Body

$r = Call PUT "/api/tasks/$taskId" @{ title = '完成 TaskHub 学习工程（已更新）' } $Token
Check 'PUT /api/tasks/{id}（更新）' $r.Code 200 $r.Body

# ---------------------------------------------------------------------------
Section '8. 审计日志（仅管理员）'
$r = Call GET '/api/audit-logs?page=1&size=10' $null $Token
Check 'GET /api/audit-logs' $r.Code 200 $r.Body

# ---------------------------------------------------------------------------
Section '9. 权限：普通用户访问管理员接口 -> 应返回 403'
$r = Call POST '/api/auth/login' @{ username = 'zhangsan'; password = '123456' }
$userToken = ($r.Body | ConvertFrom-Json).data.token
$r = Call GET '/api/audit-logs' $null $userToken
Check 'GET /api/audit-logs（普通用户）' $r.Code 403 $r.Body

# ---------------------------------------------------------------------------
Section '10. 删除（逻辑删除）'
$r = Call DELETE "/api/tasks/$taskId" $null $Token
Check 'DELETE /api/tasks/{id}' $r.Code 200 $r.Body

$r = Call GET "/api/tasks/$taskId" $null $Token
Check 'GET /api/tasks/{id}（删除后应为 404）' $r.Code 404 $r.Body

# ---------------------------------------------------------------------------
Section '11. 常用框架实战（toolkit 模块）'
$r = Call GET '/api/toolkit/index' $null $Token
Check 'GET /api/toolkit/index（框架清单）' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/mybatis-plus/products?page=1&size=5' $null $Token
Check 'GET MyBatis-Plus 分页查询' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/mybatis-plus/products?keyword=键盘' $null $Token
Check 'GET MyBatis-Plus 条件构造器' $r.Code 200 $r.Body

$r = Call POST '/api/toolkit/mybatis-plus/products?name=测试耳机&category=数码&price=99.00&stock=5' $null $Token
Check 'POST MyBatis-Plus 新增（自动填充时间）' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/cache/roles/1' $null $Token
Check 'GET 缓存查询（第一次，走数据库）' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/cache/roles/1' $null $Token
Check 'GET 缓存查询（第二次，走 Caffeine）' $r.Code 200 $r.Body

$r = Call DELETE '/api/toolkit/cache/roles' $null $Token
Check 'DELETE 清空缓存' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/mapstruct/users/admin' $null $Token
Check 'GET MapStruct 对象转换' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/hutool' $null $Token
Check 'GET Hutool 工具方法' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/redis/demo-key?value=hello&ttl=60' $null $Token
Check 'GET Redis 写入（无 Redis 时返回友好提示）' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/scheduler/status' $null $Token
Check 'GET 定时任务状态' $r.Code 200 $r.Body

$r = Call GET '/api/toolkit/excel/products' $null $Token
Check 'GET EasyExcel 导出（返回 xlsx）' $r.Code 200 $r.Body

# ---------------------------------------------------------------------------
Section '12. 接口文档（springdoc-openapi）'
$r = Call GET '/v3/api-docs' $null $Token
Check 'GET /v3/api-docs（OpenAPI 文档）' $r.Code 200 $r.Body

# ---------------------------------------------------------------------------
Section '13. GitHub 集成模块'
$r = Call GET '/api/github/index' $null $Token
Check 'GET /api/github/index（模块索引）' $r.Code 200 $r.Body

# 凭证是否配置决定了后续接口的预期结果：
#   配了 GITHUB_TOKEN → 真实调用 GitHub，期望 200
#   没配             → 返回业务错误码 50001（HTTP 500），也是「符合预期」
$hasToken = $false
if ($r.Code -eq 200) {
    try {
        $idx = $r.Body | ConvertFrom-Json
        $flag = $idx.data | Where-Object { $_.说明 -eq '已配置 GitHub 凭证' } | Select-Object -First 1
        $hasToken = ($flag -and $flag.值 -eq '是')
    } catch { $hasToken = $false }
}
Write-Host ("     GitHub 凭证已配置 = {0}" -f $hasToken) -ForegroundColor DarkGray

$r = Call GET '/api/github/repo' $null $Token
if ($hasToken) {
    Check 'GET /api/github/repo（真实调 GitHub）' $r.Code 200 $r.Body
    $r = Call GET '/api/github/issues?state=all&size=3' $null $Token
    Check 'GET /api/github/issues（真实调 GitHub）' $r.Code 200 $r.Body
    $r = Call GET '/api/github/rate-limit' $null $Token
    Check 'GET /api/github/rate-limit（真实调 GitHub）' $r.Code 200 $r.Body
    $r = Call GET '/api/github/graphql/overview' $null $Token
    Check 'GET /api/github/graphql/overview（真实调 GitHub）' $r.Code 200 $r.Body
} else {
    Write-Host '     （未配置 GITHUB_TOKEN，跳过真实调用；下面验证「友好提示」是否正常）' -ForegroundColor Yellow
    $r = Call GET '/api/github/repo' $null $Token
    Check 'GET /api/github/repo（未配凭证时返回业务错误）' $r.Code 500 $r.Body
}

$r = Call GET '/api/github/sync/links' $null $Token
Check 'GET /api/github/sync/links（同步关系）' $r.Code 200 $r.Body

# ---------------------------------------------------------------------------
Write-Host ""
Write-Host ("通过 {0} 项，失败 {1} 项" -f $script:Pass, $script:Fail) -ForegroundColor $(if ($script:Fail -eq 0) { 'Green' } else { 'Red' })
if ($script:Fail -gt 0) { exit 1 }
