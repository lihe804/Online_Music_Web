package com.soundemotion.user.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public final class AuthDtos {

    private AuthDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RegisterRequest(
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
        public RegisterRequest {
            email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
            displayName = displayName == null ? null : displayName.trim();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LoginRequest(
            @NotBlank(message = "邮箱不能为空")
            @Email(message = "邮箱格式不正确")
            @Size(max = 254, message = "邮箱最长为 254 个字符")
            String email,

            @NotNull(message = "密码不能为空")
            @Size(min = 1, max = 64, message = "密码长度不合法")
            String password
    ) {
        public LoginRequest {
            email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        }
    }
}
