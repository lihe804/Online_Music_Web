package com.soundemotion.model.vo;

/**
 * 评论视图对象（字段名与原接口契约完全一致）。
 *
 * @param id        评论 ID
 * @param trackId   所属曲目 ID
 * @param content   评论正文
 * @param author    作者摘要信息
 * @param createdAt 发表时间（ISO-8601 字符串）
 * @param canDelete 当前用户是否可删除该评论
 */
public record CommentVO(
        String id,
        String trackId,
        String content,
        CommentAuthorVO author,
        String createdAt,
        boolean canDelete
) {
}
