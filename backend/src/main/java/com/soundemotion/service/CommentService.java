package com.soundemotion.service;

import com.soundemotion.common.result.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.result.ApiEnvelopes.ListEnvelope;
import com.soundemotion.common.exception.ApiException;
import com.soundemotion.model.dto.CommentCreateDTO;
import com.soundemotion.model.vo.CommentPageMetaVO;
import com.soundemotion.model.vo.CommentVO;

/**
 * 评论业务接口：定义评论游标分页查询、发表评论、删除评论业务契约。
 */
public interface CommentService {

    /**
     * 游标分页查询指定曲目下的评论列表（按创建时间倒序）。
     *
     * @param trackId 曲目主键（trk_xxx）
     * @param cursor  分页游标（首页传 null）
     * @param limit   每页条数（1–50）
     * @return 当前页评论视图对象列表与下一页游标 meta
     * @throws ApiException 参数非法 400 / 游标损坏 400 / 曲目不存在 404
     */
    ListEnvelope<CommentVO, CommentPageMetaVO> list(String trackId, String cursor, int limit);

    /**
     * 发表一条新评论并同步递增曲目评论数（需登录）。
     *
     * @param trackId 曲目主键
     * @param body    评论创建请求 DTO
     * @return 创建成功的评论视图对象包装
     * @throws ApiException 未登录 401 / 内容非法 400 / 曲目不存在 404
     */
    DataEnvelope<CommentVO> create(String trackId, CommentCreateDTO body);

    /**
     * 删除评论并同步递减曲目评论数（仅评论作者本人或管理员可操作）。
     *
     * @param commentId 评论主键（cmt_xxx）
     * @throws ApiException 未登录 401 / 评论不存在 404 / 无权限 403 FORBIDDEN
     */
    void delete(String commentId);
}
