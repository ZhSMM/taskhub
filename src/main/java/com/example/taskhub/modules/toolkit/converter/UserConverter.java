package com.example.taskhub.modules.toolkit.converter;

import com.example.taskhub.modules.user.dto.UserResponse;
import com.example.taskhub.modules.user.entity.SysRole;
import com.example.taskhub.modules.user.entity.SysUser;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.List;
import java.util.Set;

/**
 * 用户对象转换器（MapStruct）。
 *
 * <p>在架构中的位置：modules/toolkit 模块的转换层。
 *
 * <p><b>MapStruct 解决什么问题：</b>
 * Entity → VO 的字段搬运是最容易写错也最烦人的代码：
 * 忘了拷一个字段、前端就拿不到值；多拷一个字段、内部信息就泄露了。
 * 手写转换器时编译器不会提醒你。
 *
 * <p>MapStruct 的做法是：<b>在编译期</b>读取接口上的 {@code @Mapping} 注解，
 * 自动生成实现类 {@code UserConverterImpl}。改字段名忘了改转换器？编译就报错。
 *
 * <p><b>怎么用：</b>
 * <ol>
 *   <li>定义接口，方法签名就是「从 A 转成 B」；</li>
 *   <li>加 {@code @Mapper(componentModel = "spring")} 让它变成一个 Spring Bean；</li>
 *   <li>直接 {@code @Autowired} 注入使用；</li>
 *   <li>编译后在 {@code target/generated-sources/annotations/} 里能看到生成的代码。</li>
 * </ol>
 *
 * <p><b>注意：</b>MapStruct 只能转换「有 getter 的对象」。
 * record 也有 {@code xxx()} 形式的访问器，所以可以直接作为转换目标（本工程的用户 VO 就是 record）。
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserConverter {

    /** Entity → VO。字段同名自动映射，字段类型不同则用下面的 default 方法。 */
    UserResponse toResponse(SysUser user);

    /** 集合批量转换。 */
    List<UserResponse> toResponseList(List<SysUser> users);

    /**
     * 特殊字段的转换规则。
     *
     * <p>源是 {@code Set<SysRole>}，目标是 {@code List<String>}（角色编码列表），
     * 类型对不上，MapStruct 会自动选用这个 {@code default} 方法。
     */
    default List<String> toRoleCodes(Set<SysRole> roles) {
        if (roles == null) {
            return List.of();
        }
        return roles.stream()
                .map(SysRole::getCode)
                .sorted()
                .toList();
    }
}
