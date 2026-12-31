package com.soundemotion.model.vo;

/**
 * 评论作者摘要视图对象。
 *
 * @param id          作者用户 ID
 * @param displayName 作者昵称
 * @param avatarUrl   作者头像 URL
 */
public record CommentAuthorVO(String id, String displayName, String avatarUrl) {
}
