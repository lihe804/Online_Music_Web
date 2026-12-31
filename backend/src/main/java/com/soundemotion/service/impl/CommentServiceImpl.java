package com.soundemotion.service.impl;

import com.soundemotion.model.vo.CommentAuthorVO;
import com.soundemotion.model.vo.CommentPageMetaVO;
import com.soundemotion.model.vo.CommentVO;
import com.soundemotion.model.dto.CommentCreateDTO;
import com.soundemotion.common.result.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.result.ApiEnvelopes.ListEnvelope;
import com.soundemotion.common.exception.ApiException;
import com.soundemotion.security.AppUserPrincipal;
import com.soundemotion.model.entity.UserDO;
import com.soundemotion.dao.UserMapper;
import com.soundemotion.dao.TrackMapper;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.soundemotion.dao.CommentMapper;
import com.soundemotion.model.dto.CommentRowDTO;
import com.soundemotion.model.entity.CommentDO;
import com.soundemotion.service.CommentService;
import com.soundemotion.util.CursorCodec;

/**
 * 评论业务服务：负责评论游标分页查询、发表评论与删除评论（含权限校验和评论计数同步）。
 *
 * <p>事务一致性：发表评论/删除评论时，评论表写入与 tracks.comment_count 计数更新
 * 放在同一个 @Transactional 数据库事务中，保证同成功、同回滚。</p>
 */
@Service
public class CommentServiceImpl implements CommentService {

    private final CommentMapper commentMapper;
    private final TrackMapper trackMapper;
    private final UserMapper userMapper;
    private final CursorCodec cursorCodec;

    /**
     * 构造评论服务。
     *
     * @param commentMapper 评论表 MyBatis Mapper
     * @param trackMapper   曲目表 MyBatis Mapper
     * @param userMapper    用户表 MyBatis Mapper
     * @param cursorCodec       分页游标签名编码器（防篡改）
     */
    public CommentServiceImpl(CommentMapper commentMapper, TrackMapper trackMapper,
                          UserMapper userMapper, CursorCodec cursorCodec) {
        this.commentMapper = commentMapper;
        this.trackMapper = trackMapper;
        this.userMapper = userMapper;
        this.cursorCodec = cursorCodec;
    }

    /**
     * 分页查询指定作品下的评论列表（按创建时间倒序，最新在前）。
     *
     * @param trackId 曲目主键
     * @param cursor  上一页返回的不透明游标字符串；首页传 null
     * @param limit   每页条数，允许范围 1–50
     * @return 当前页评论列表与下一页游标 meta
     * @throws ApiException 参数不合法抛 400；游标非法抛 400 INVALID_CURSOR；曲目不存在抛 404 TRACK_NOT_FOUND
     */
    @Transactional(readOnly = true)
    @Override
    public ListEnvelope<CommentVO, CommentPageMetaVO> list(String trackId, String cursor, int limit) {
        if (limit < 1 || limit > 50) {
            throw ApiException.validation("limit", "评论分页大小必须在 1–50 之间");
        }
        if (trackMapper.findPublishedById(trackId).isEmpty()) {
            throw ApiException.trackNotFound();
        }

        AppUserPrincipal principal = AppUserPrincipal.current();
        // 多查 1 条用于判断是否存在下一页，无需执行昂贵的 COUNT(*) 查询
        int fetchSize = limit + 1;
        List<CommentRowDTO> fetched;
        if (cursor == null || cursor.isBlank()) {
            fetched = commentMapper.findFirstPage(trackId, fetchSize);
        } else {
            CursorCodec.DecodedCursor decoded = cursorCodec.decode(cursor);
            fetched = commentMapper.findAfterCursor(trackId, decoded.createdAt(), decoded.lastId(), fetchSize);
        }

        boolean hasMore = fetched.size() > limit;
        List<CommentRowDTO> pageItems = hasMore ? fetched.subList(0, limit) : fetched;
        List<CommentVO> data = pageItems.stream().map(item -> toResponse(item, principal)).toList();
        String nextCursor = hasMore && !pageItems.isEmpty()
                ? cursorCodec.encode(pageItems.get(pageItems.size() - 1).getCreatedAt(), pageItems.get(pageItems.size() - 1).getId())
                : null;

        return new ListEnvelope<>(data, new CommentPageMetaVO(nextCursor, hasMore));
    }

    /**
     * 发表新评论（需登录）。
     *
     * @param trackId 作品 ID
     * @param body    评论正文请求体
     * @return 新创建的评论响应（含作者信息与 canDelete=true）
     * @throws ApiException 未登录抛 401；内容为空或超长抛 400；曲目不存在抛 404
     */
    @Transactional
    @Override
    public DataEnvelope<CommentVO> create(String trackId, CommentCreateDTO body) {
        AppUserPrincipal principal = AppUserPrincipal.current();
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录后再发表评论");
        }
        String content = body.content();
        if (content == null || content.isBlank() || content.length() > 500) {
            throw ApiException.validation("content", "评论长度必须为 1–500 个字符");
        }

        trackMapper.findPublishedById(trackId).orElseThrow(ApiException::trackNotFound);
        UserDO author = userMapper.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "登录状态已失效"));

        CommentDO comment = new CommentDO(
                "cmt_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20),
                trackId,
                author.getId(),
                content,
                Instant.now().truncatedTo(ChronoUnit.MILLIS)
        );
        commentMapper.insert(comment);
        trackMapper.incrementCommentCount(trackId);
        return new DataEnvelope<>(toResponse(comment, author, principal));
    }

    /**
     * 删除评论（仅评论作者本人或管理员可删，删除后同步减少曲目评论数）。
     *
     * @param commentId 评论主键
     * @throws ApiException 未登录抛 401；评论不存在抛 404；非本人且非管理员抛 403 FORBIDDEN
     */
    @Transactional
    @Override
    public void delete(String commentId) {
        AppUserPrincipal principal = AppUserPrincipal.current();
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录后再操作");
        }
        CommentDO comment = commentMapper.findById(commentId).orElseThrow(ApiException::commentNotFound);
        boolean owner = comment.getAuthorId().equals(principal.id());
        if (!owner && !principal.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "只能删除自己的评论");
        }
        String trackId = comment.getTrackId();
        // MyBatis 直接通过 JDBC 执行 DELETE 并返回受影响行数，无需 JPA flush()
        commentMapper.deleteById(commentId);
        trackMapper.decrementCommentCount(trackId);
    }

    /**
     * 将联表查询出的 CommentRowDTO 转换为接口响应 DTO，并根据当前登录人计算 canDelete。
     *
     * @param row       评论联表行
     * @param principal 当前登录用户（游客为 null）
     * @return 评论接口响应对象
     */
    private CommentVO toResponse(CommentRowDTO row, AppUserPrincipal principal) {
        boolean canDelete = principal != null && (principal.isAdmin()
                || row.getAuthorId().equals(principal.id()));
        return new CommentVO(
                row.getId(),
                row.getTrackId(),
                row.getContent(),
                new CommentAuthorVO(row.getAuthorId(), row.getAuthorDisplayName(), row.getAuthorAvatarUrl()),
                DateTimeFormatter.ISO_INSTANT.format(row.getCreatedAt()),
                canDelete
        );
    }

    /**
     * 将刚插入的评论实体与已查出的作者对象组装为响应 DTO（发表成功场景无需再次查库）。
     *
     * @param comment   新插入的评论实体
     * @param author    作者用户实体
     * @param principal 当前登录用户
     * @return 评论接口响应对象
     */
    private CommentVO toResponse(CommentDO comment, UserDO author, AppUserPrincipal principal) {
        boolean canDelete = principal != null && (principal.isAdmin()
                || author.getId().equals(principal.id()));
        return new CommentVO(
                comment.getId(),
                comment.getTrackId(),
                comment.getContent(),
                new CommentAuthorVO(author.getId(), author.getDisplayName(), author.getAvatarUrl()),
                DateTimeFormatter.ISO_INSTANT.format(comment.getCreatedAt()),
                canDelete
        );
    }
}
