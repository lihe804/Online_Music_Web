package com.soundemotion.model.vo;

/**
 * 评论游标分页元信息视图对象。
 *
 * @param nextCursor 下一页游标（没有下一页时为 null）
 * @param hasMore    是否还有下一页
 */
public record CommentPageMetaVO(String nextCursor, boolean hasMore) {
}
