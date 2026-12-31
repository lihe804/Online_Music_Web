package com.soundemotion.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * 用户登录请求传输对象（DTO = Data Transfer Object）。
 *
 * @param email    用户邮箱（紧凑构造器自动去空格并转小写）
 * @param password 登录密码（1–64 位）
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LoginDTO(
        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @Size(max = 254, message = "邮箱最长为 254 个字符")
        String email,

        @NotNull(message = "密码不能为空")
        @Size(min = 1, max = 64, message = "密码长度不合法")
        String password
) {
    /**
     * 紧凑构造器：规范化邮箱格式，与注册存储口径保持一致。
     */
    public LoginDTO {
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
