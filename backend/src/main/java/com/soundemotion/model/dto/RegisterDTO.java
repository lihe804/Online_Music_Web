package com.soundemotion.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * 用户注册请求传输对象（DTO = Data Transfer Object）。
 *
 * @param email       用户邮箱（自动去首尾空格转小写）
 * @param displayName 用户昵称（2–24 个字符）
 * @param password    登录密码（8–64 位明文，服务端 BCrypt 哈希后存储）
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RegisterDTO(
        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @Size(max = 254, message = "邮箱最长为 254 个字符")
        String email,

        @NotBlank(message = "昵称不能为空")
        @Size(min = 2, max = 24, message = "昵称长度必须为 2–24 个字符")
        String displayName,

        @NotNull(message = "密码不能为空")
        @Size(min = 8, max = 64, message = "密码长度必须为 8–64 个字符")
        String password
) {
    /**
     * 紧凑构造器：在参数校验前统一去除邮箱与昵称首尾空白。
     */
    public RegisterDTO {
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        displayName = displayName == null ? null : displayName.trim();
    }
}
