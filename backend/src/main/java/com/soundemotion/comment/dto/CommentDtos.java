package com.soundemotion.comment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CommentDtos {

    private CommentDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateCommentRequest(
            @NotBlank(message = "评论内容不能为空")
            @Size(min = 1, max = 500, message = "评论长度必须为 1–500 个字符")
            String content
    ) {
        public CreateCommentRequest {
            content = content == null ? null : content.trim();
        }
    }

    public record CommentAuthorResponse(String id, String displayName, String avatarUrl) {
    }

    public record CommentResponse(
            String id,
            String trackId,
            String content,
            CommentAuthorResponse author,
            String createdAt,
            boolean canDelete
    ) {
    }

    public record CommentPageMeta(String nextCursor, boolean hasMore) {
    }
}
