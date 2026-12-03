package com.example.taskhub.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * 更新用户资料的请求体。
 *
 * <p>注意这里<b>没有</b> username、password、status 字段：
 * 用户名是登录标识不能随便改，密码要走专门的改密码接口，状态要走专门的启停用接口。
 * 「一个接口只做一件事」是后台接口设计的基本原则。
 */
public record UpdateUserRequest(

        @Size(max = 50, message = "昵称长度不能超过 50")
        String nickname,

        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱长度不能超过 100")
        String email,

        @Size(max = 20, message = "手机号长度不能超过 20")
        String phone
) {
}
