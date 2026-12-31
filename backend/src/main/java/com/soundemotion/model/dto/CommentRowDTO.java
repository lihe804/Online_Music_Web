package com.soundemotion.model.dto;

import java.time.Instant;
import com.soundemotion.dao.CommentMapper;

/**
 * 评论联表查询结果行（用于评论列表接口展示）。
 *
 * <p>由 {@code mapper/CommentMapper.xml} 中的 SQL 将 comments 表 INNER JOIN app_users 表查出，
 * 一次性带回评论内容与作者昵称、头像，替代 JPA 的 @EntityGraph / 懒加载关联，避免 N+1 查询。</p>
 */
public class CommentRowDTO {

    /** 评论主键 */
    private String id;

    /** 所属曲目 ID */
    private String trackId;

    /** 作者用户 ID */
    private String authorId;

    /** 评论正文 */
    private String content;

    /** 发布时间（UTC） */
    private Instant createdAt;

    /** 作者展示昵称（来自 app_users.display_name） */
    private String authorDisplayName;

    /** 作者头像 URL（来自 app_users.avatar_url，可为空） */
    private String authorAvatarUrl;

    /**
     * MyBatis 反射实例化用的无参构造方法。
     */
    public CommentRowDTO() {
    }

    /** @return 评论主键 */
    public String getId() {
        return id;
    }

    /** @param id 评论主键 */
    public void setId(String id) {
        this.id = id;
    }

    /** @return 所属曲目 ID */
    public String getTrackId() {
        return trackId;
    }

    /** @param trackId 所属曲目 ID */
    public void setTrackId(String trackId) {
        this.trackId = trackId;
    }

    /** @return 作者用户 ID */
    public String getAuthorId() {
        return authorId;
    }

    /** @param authorId 作者用户 ID */
    public void setAuthorId(String authorId) {
        this.authorId = authorId;
    }

    /** @return 评论正文 */
    public String getContent() {
        return content;
    }

    /** @param content 评论正文 */
    public void setContent(String content) {
        this.content = content;
    }

    /** @return 发布时间（UTC） */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @param createdAt 发布时间（UTC） */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** @return 作者展示昵称 */
    public String getAuthorDisplayName() {
        return authorDisplayName;
    }

    /** @param authorDisplayName 作者展示昵称 */
    public void setAuthorDisplayName(String authorDisplayName) {
        this.authorDisplayName = authorDisplayName;
    }

    /** @return 作者头像 URL */
    public String getAuthorAvatarUrl() {
        return authorAvatarUrl;
    }

    /** @param authorAvatarUrl 作者头像 URL */
    public void setAuthorAvatarUrl(String authorAvatarUrl) {
        this.authorAvatarUrl = authorAvatarUrl;
    }
}
