package com.example.taskhub.modules.toolkit.controller;

import com.example.taskhub.common.api.Result;
import com.example.taskhub.modules.toolkit.cache.RoleCacheService;
import com.example.taskhub.modules.toolkit.converter.UserConverterDemoService;
import com.example.taskhub.modules.toolkit.excel.ExcelExportService;
import com.example.taskhub.modules.toolkit.mybatisplus.entity.DemoProduct;
import com.example.taskhub.modules.toolkit.mybatisplus.service.DemoProductService;
import com.example.taskhub.modules.toolkit.redis.RedisDemoService;
import com.example.taskhub.modules.toolkit.scheduler.DemoScheduledTask;
import com.example.taskhub.modules.toolkit.util.HutoolDemoService;
import com.example.taskhub.modules.user.dto.RoleResponse;
import com.example.taskhub.modules.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 常用框架实战演示接口。
 *
 * <p>在架构中的位置：modules/toolkit 模块的接口层。
 *
 * <p><b>这个模块是干什么的：</b>
 * 主体模块（user/task/audit）用的是最「官方」的 Spring Boot 写法。
 * 这个模块把国内实际项目里最常见的另外几种主流框架各演示一遍，
 * 让你直观对比「同一个需求，不同框架分别怎么写」：
 *
 * <table border="1">
 *   <tr><th>框架</th><th>解决什么问题</th><th>接口</th></tr>
 *   <tr><td>MyBatis-Plus</td><td>ORM 增强，写 SQL 少</td><td>{@code /api/toolkit/mybatis-plus/*}</td></tr>
 *   <tr><td>Spring Cache + Caffeine</td><td>本地缓存</td><td>{@code /api/toolkit/cache/*}</td></tr>
 *   <tr><td>Spring Data Redis</td><td>分布式缓存/存储</td><td>{@code /api/toolkit/redis/*}</td></tr>
 *   <tr><td>MapStruct</td><td>对象转换自动化</td><td>{@code /api/toolkit/mapstruct/*}</td></tr>
 *   <tr><td>Hutool</td><td>工具方法集合</td><td>{@code /api/toolkit/hutool}</td></tr>
 *   <tr><td>EasyExcel</td><td>Excel 导入导出</td><td>{@code /api/toolkit/excel/*}</td></tr>
 *   <tr><td>@Scheduled + @Async</td><td>定时任务与异步</td><td>{@code /api/toolkit/scheduler/*}</td></tr>
 * </table>
 */
@RestController
@RequestMapping("/api/toolkit")
public class ToolkitController {

    private final DemoProductService productService;
    private final RoleCacheService roleCacheService;
    private final RedisDemoService redisDemoService;
    private final UserConverterDemoService converterDemoService;
    private final HutoolDemoService hutoolDemoService;
    private final ExcelExportService excelExportService;
    private final DemoScheduledTask scheduledTask;

    public ToolkitController(DemoProductService productService,
                              RoleCacheService roleCacheService,
                              RedisDemoService redisDemoService,
                              UserConverterDemoService converterDemoService,
                              HutoolDemoService hutoolDemoService,
                              ExcelExportService excelExportService,
                              DemoScheduledTask scheduledTask) {
        this.productService = productService;
        this.roleCacheService = roleCacheService;
        this.redisDemoService = redisDemoService;
        this.converterDemoService = converterDemoService;
        this.hutoolDemoService = hutoolDemoService;
        this.excelExportService = excelExportService;
        this.scheduledTask = scheduledTask;
    }

    // ------------------------------------------------------------------
    // MyBatis-Plus
    // ------------------------------------------------------------------

    /** MyBatis-Plus 分页 + 条件构造器（对比一下 JPA 的 Specification 写法）。 */
    @GetMapping("/mybatis-plus/products")
    public Result<Map<String, Object>> pageProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {

        var result = productService.page(keyword, category, page, size);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("总条数", result.getTotal());
        data.put("当前页", result.getCurrent());
        data.put("每页条数", result.getSize());
        data.put("总页数", result.getPages());
        data.put("数据", result.getRecords());
        return Result.ok(data);
    }

    /** MyBatis-Plus 新增（created_at / updated_at 自动填充）。 */
    @PostMapping("/mybatis-plus/products")
    public Result<DemoProduct> createProduct(@RequestParam String name,
                                              @RequestParam(required = false) String category,
                                              @RequestParam(required = false) BigDecimal price,
                                              @RequestParam(defaultValue = "0") Integer stock) {
        return Result.ok(productService.create(name, category, price, stock));
    }

    /** MyBatis-Plus 乐观锁更新：传旧的 version，如果别人先改过就更新 0 行。 */
    @PostMapping("/mybatis-plus/products/{id}/update")
    public Result<Map<String, Object>> updateProduct(@PathVariable Long id,
                                                      @RequestParam String name,
                                                      @RequestParam Integer version) {
        DemoProduct product = new DemoProduct();
        product.setId(id);
        product.setName(name);
        product.setVersion(version);
        int affected = productService.update(product);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("受影响行数", affected);
        data.put("结论", affected > 0 ? "更新成功" : "更新失败：版本号过期，数据已被他人修改");
        return Result.ok(data);
    }

    /** MyBatis-Plus 逻辑删除（实际执行 update deleted=1）。 */
    @DeleteMapping("/mybatis-plus/products/{id}")
    public Result<Integer> deleteProduct(@PathVariable Long id) {
        return Result.ok(productService.delete(id));
    }

    // ------------------------------------------------------------------
    // Spring Cache + Caffeine
    // ------------------------------------------------------------------

    /** 缓存演示：第一次查数据库，之后走内存缓存。 */
    @GetMapping("/cache/roles/{id}")
    public Result<Map<String, Object>> cachedRole(@PathVariable Long id) {
        long start = System.currentTimeMillis();
        RoleResponse role = roleCacheService.get(id);
        long cost = System.currentTimeMillis() - start;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("角色", role);
        data.put("本次耗时(ms)", cost);
        data.put("提示", "再调一次同样的接口，耗时会明显变短——数据已经在 Caffeine 缓存里了");
        return Result.ok(data);
    }

    /** 清空缓存。 */
    @DeleteMapping("/cache/roles")
    public Result<Void> evictCache() {
        roleCacheService.evictAll();
        return Result.ok();
    }

    // ------------------------------------------------------------------
    // Redis
    // ------------------------------------------------------------------

    /** Redis 写入（本地没装 Redis 会返回友好提示，不会 500）。 */
    @GetMapping("/redis/{key}")
    public Result<Map<String, Object>> redisSet(@PathVariable String key,
                                                 @RequestParam(defaultValue = "taskhub") String value,
                                                 @RequestParam(defaultValue = "60") long ttl) {
        return Result.ok(redisDemoService.set(key, value, ttl));
    }

    /** Redis 读取。 */
    @GetMapping("/redis/get/{key}")
    public Result<Map<String, Object>> redisGet(@PathVariable String key) {
        return Result.ok(redisDemoService.get(key));
    }

    // ------------------------------------------------------------------
    // MapStruct
    // ------------------------------------------------------------------

    /** MapStruct 对象转换：Entity → VO 的代码由编译器生成。 */
    @GetMapping("/mapstruct/users/{username}")
    public Result<UserResponse> mapstructUser(@PathVariable String username) {
        return Result.ok(converterDemoService.toResponse(username));
    }

    // ------------------------------------------------------------------
    // Hutool
    // ------------------------------------------------------------------

    /** Hutool 常用工具方法一览。 */
    @GetMapping("/hutool")
    public Result<Map<String, Object>> hutool() {
        return Result.ok(hutoolDemoService.demo());
    }

    // ------------------------------------------------------------------
    // EasyExcel
    // ------------------------------------------------------------------

    /** 导出 Excel（会直接下载一个 .xlsx 文件）。 */
    @GetMapping("/excel/products")
    public void exportProducts(HttpServletResponse response) throws Exception {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        // 文件名含中文时要按 RFC 5987 编码，否则中文会变成乱码
        String fileName = java.net.URLEncoder.encode("商品列表", java.nio.charset.StandardCharsets.UTF_8);
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + fileName + ".xlsx");
        excelExportService.exportProducts(response.getOutputStream());
    }

    // ------------------------------------------------------------------
    // @Scheduled + @Async
    // ------------------------------------------------------------------

    /** 查看定时任务执行情况。 */
    @GetMapping("/scheduler/status")
    public Result<Map<String, Object>> schedulerStatus() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("心跳任务执行次数", scheduledTask.getHeartbeatCount());
        data.put("说明", "任务每 30 秒在 toolkit-async-* 线程池里执行一次");
        return Result.ok(data);
    }

    /** 一次性列出所有演示框架，方便对照。 */
    @GetMapping("/index")
    public Result<List<Map<String, String>>> index() {
        return Result.ok(List.of(
                Map.of("框架", "MyBatis-Plus"), Map.of("说明", "ORM 增强：条件构造器 + 分页 + 自动填充 + 乐观锁 + 逻辑删除"),
                Map.of("框架", "Spring Cache + Caffeine"), Map.of("说明", "本地内存缓存：@Cacheable / @CacheEvict"),
                Map.of("框架", "Spring Data Redis"), Map.of("说明", "RedisTemplate 操作（本地无 Redis 时返回提示）"),
                Map.of("框架", "MapStruct"), Map.of("说明", "编译期生成 Entity→VO 转换代码"),
                Map.of("框架", "Hutool"), Map.of("说明", "日期/字符串/加密/脱敏等工具方法"),
                Map.of("框架", "EasyExcel"), Map.of("说明", "一行代码导出 Excel"),
                Map.of("框架", "@Scheduled + @Async"), Map.of("说明", "定时任务 + 异步线程池")));
    }
}
