package com.soundemotion.dao;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.soundemotion.model.entity.TrackDO;
import com.soundemotion.service.TrackService;

/**
 * 曲目表 MyBatis Mapper 接口（操作 tracks 表）。
 *
 * <p>SQL 语句定义在 {@code src/main/resources/mapper/TrackMapper.xml} 中。
 * 只包含数据访问方法，不做业务校验与 DTO 转换（业务逻辑在 {@link TrackService}）。</p>
 */
@Mapper
public interface TrackMapper {

    /**
     * 查询全部已发布曲目，按人工策展顺序 featured_order 升序排列。
     *
     * @return 已发布曲目列表；无数据时返回空列表
     */
    List<TrackDO> findPublishedOrdered();

    /**
     * 统计已发布曲目数量。
     *
     * @return 已发布曲目总数
     */
    long countPublished();

    /**
     * 按 slug 查询已发布曲目（用于详情页与歌词接口）。
     *
     * @param slug 作品 slug
     * @return 匹配的已发布曲目 Optional；不存在或未发布返回 Optional.empty()
     */
    Optional<TrackDO> findPublishedBySlug(@Param("slug") String slug);

    /**
     * 按曲目 ID 查询已发布曲目（用于发表评论前校验曲目可见性）。
     *
     * @param id 曲目主键
     * @return 匹配的已发布曲目 Optional
     */
    Optional<TrackDO> findPublishedById(@Param("id") String id);

    /**
     * 按曲目主键查询曲目（不限发布状态，供启动种子幂等判断使用）。
     *
     * @param id 曲目主键
     * @return 匹配的曲目 Optional
     */
    Optional<TrackDO> findById(@Param("id") String id);

    /**
     * 插入一首新曲目记录（完整写入目录字段、歌词、初始评论数与发布状态）。
     *
     * @param track 待插入的曲目实体
     * @return 实际插入行数（成功为 1）
     */
    int insert(TrackDO track);

    /**
     * 按主键更新曲目的策展元数据与歌词内容（种子启动同步专用）。
     *
     * <p>注意：SQL 中有意不更新 comment_count 与 published 字段，确保重启同步种子时
     * 不覆盖用户产生的真实评论数和上下架状态。</p>
     *
     * @param track 包含最新种子字段的曲目实体（依据其 id 定位记录）
     * @return 受影响行数
     */
    int updateCatalog(TrackDO track);

    /**
     * 曲目评论计数加 1（在发表评论的同一数据库事务中调用）。
     *
     * @param id 曲目主键
     * @return 受影响行数
     */
    int incrementCommentCount(@Param("id") String id);

    /**
     * 曲目评论计数减 1（不小于 0，在删除评论的同一数据库事务中调用）。
     *
     * @param id 曲目主键
     * @return 受影响行数
     */
    int decrementCommentCount(@Param("id") String id);
}
