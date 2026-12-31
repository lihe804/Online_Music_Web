package com.soundemotion.model.entity;

import java.time.Instant;
import com.soundemotion.model.dto.CommentRowDTO;

/**
 * 评论实体（对应数据库表 comments 的一行记录）。
 *
 * <p>纯 POJO：原 JPA 的 @ManyToOne 对象关联（track/author 对象引用）在 MyBatis 中改为直接存外键
 * trackId 与 authorId；需要展示作者昵称和头像时，通过 SQL JOIN 映射到 {@link CommentRowDTO}。</p>
 */
public class CommentDO {

    /** 评论主键，格式为 cmt_ + 20 位随机字符 */
    private String id;

    /** 所属曲目 ID（外键引用 tracks.id） */
    private String trackId;

    /** 评论作者用户 ID（外键引用 app_users.id） */
    private String authorId;

    /** 评论正文（纯文本 1–500 字符，前端不使用 v-html 渲染） */
    private String content;

    /** 评论发布时间（UTC，精度到毫秒） */
    private Instant createdAt;

    /**
     * MyBatis 反射实例化用的无参构造方法。
     */
    public CommentDO() {
    }

    /**
     * 创建新评论实体（发表评论时使用）。
     *
     * @param id        评论主键
     * @param trackId   所属曲目 ID
     * @param authorId  作者用户 ID
     * @param content   评论正文
     * @param createdAt 发布时间（UTC）
     */
    public CommentDO(String id, String trackId, String authorId, String content, Instant createdAt) {
        this.id = id;
        this.trackId = trackId;
        this.authorId = authorId;
        this.content = content;
        this.createdAt = createdAt;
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
}
