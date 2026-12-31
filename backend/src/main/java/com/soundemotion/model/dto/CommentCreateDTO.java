package com.soundemotion.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 发表评论请求传输对象。
 *
 * @param content 评论正文（1–500 个字符，自动去首尾空白）
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CommentCreateDTO(
        @NotBlank(message = "评论内容不能为空")
        @Size(min = 1, max = 500, message = "评论长度必须为 1–500 个字符")
        String content
) {
    /**
     * 紧凑构造器：去除首尾空白，防止纯空格绕过非空校验。
     */
    public CommentCreateDTO {
        content = content == null ? null : content.trim();
    }
}
