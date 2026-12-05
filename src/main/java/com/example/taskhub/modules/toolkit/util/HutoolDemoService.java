package com.example.taskhub.modules.toolkit.util;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.DesensitizedUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 工具库演示服务（Hutool）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的工具层。
 *
 * <p><b>Hutool 是什么：</b>国产的「万能工具库」，把 JDK 里那些
 * 又长又难记的常用操作包成了短方法：日期格式化、字符串处理、加密脱敏、
 * 随机数、UUID、反射……几乎每个 Java 项目都会用到。
 *
 * <p><b>要不要用 Hutool？</b>
 * 它的优点是省事，缺点是「方法名太多记不住」且会引入依赖。
 * 建议：常用的小工具用 JDK 原生 API 也能写清楚时就不引；
 * 确实要引入时，就整个项目统一引一个版本，别到处混用不同工具库。
 */
@Service
public class HutoolDemoService {

    /**
     * 一次性演示 Hutool 的常用能力。
     */
    public Map<String, Object> demo() {
        Map<String, Object> result = new LinkedHashMap<>();

        // 1) 日期：当前时间、格式化、偏移
        result.put("当前时间", DateUtil.now());
        result.put("格式化日期", DateUtil.format(DateUtil.date(), "yyyy-MM-dd HH:mm:ss"));
        result.put("明天此时", DateUtil.offsetDay(DateUtil.date(), 1));
        result.put("两个日期相差天数", DateUtil.between(
                DateUtil.parse("2026-01-01"), DateUtil.parse("2026-12-03"), DateUnit.DAY));

        // 2) 字符串：模板格式化、判空、截取
        result.put("字符串模板", StrUtil.format("Hello {}, 欢迎来到 {}!", "TaskHub", "Spring Boot 4"));
        result.put("是否为空字符串", StrUtil.isBlank("   "));
        result.put("截取字符串", StrUtil.sub("TaskHub后台示例系统", 0, 7));

        // 3) 随机数与唯一标识
        result.put("随机三位数", RandomUtil.randomInt(100, 999));
        result.put("UUID(无横线)", IdUtil.fastSimpleUUID());

        // 4) 加密与脱敏
        result.put("MD5", DigestUtil.md5Hex("taskhub"));
        result.put("手机号脱敏", DesensitizedUtil.mobilePhone("13812345678"));

        // 5) 时间和时间戳互转
        LocalDateTime now = LocalDateTime.now();
        result.put("当前时间戳(毫秒)", LocalDateTimeUtil.toEpochMilli(now));

        return result;
    }
}
