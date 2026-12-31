package com.soundemotion.dao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.soundemotion.model.dto.CommentRowDTO;
import com.soundemotion.model.entity.CommentDO;

/**
 * 评论表 MyBatis Mapper 接口（操作 comments 表，列表查询关联 app_users 表）。
 *
 * <p>SQL 语句定义在 {@code src/main/resources/mapper/CommentMapper.xml} 中。
 * 分页采用基于 (created_at, id) 的游标分页而非 OFFSET 分页，保证新增评论后翻页不错位、不重复。</p>
 */
@Mapper
public interface CommentMapper {

    /**
     * 按评论主键查询评论（不含作者联表信息，用于删除前的权限归属判断）。
     *
     * @param id 评论主键
     * @return 评论实体 Optional；不存在返回 Optional.empty()
     */
    Optional<CommentDO> findById(@Param("id") String id);

    /**
     * 查询某首曲目的第一页评论（按发布时间和 ID 倒序，新评论在前）。
     *
     * @param trackId 曲目主键
     * @param limit   本次最多拉取的行数（业务层传入 limit + 1 用于判断是否还有下一页）
     * @return 带作者昵称和头像的评论行列表
     */
    List<CommentRowDTO> findFirstPage(@Param("trackId") String trackId, @Param("limit") int limit);

    /**
     * 按游标位置向后查询下一页评论。
     *
     * <p>排序规则为 created_at DESC, id DESC，因此“下一页”满足：
     * created_at 早于游标时间，或 created_at 等于游标时间且 id 小于游标最后一条 ID。</p>
     *
     * @param trackId   曲目主键
     * @param createdAt 上一页最后一条评论的创建时间（游标解码得到）
     * @param lastId    上一页最后一条评论的 ID（用于同一时间戳下的稳定排序）
     * @param limit     本次最多拉取的行数（业务层传入 limit + 1）
     * @return 游标之后的评论列表（带作者昵称和头像）
     */
    List<CommentRowDTO> findAfterCursor(@Param("trackId") String trackId,
                                     @Param("createdAt") Instant createdAt,
                                     @Param("lastId") String lastId,
                                     @Param("limit") int limit);

    /**
     * 插入一条新评论记录。
     *
     * @param comment 评论实体
     * @return 实际插入行数（成功为 1）
     */
    int insert(CommentDO comment);

    /**
     * 按评论主键删除评论。
     *
     * @param id 评论主键
     * @return 实际删除行数（删除成功为 1）
     */
    int deleteById(@Param("id") String id);
}
