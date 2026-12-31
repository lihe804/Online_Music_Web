package com.soundemotion.controller;

import com.soundemotion.model.vo.CommentPageMetaVO;
import com.soundemotion.model.vo.CommentVO;
import com.soundemotion.model.dto.CommentCreateDTO;
import com.soundemotion.common.result.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.result.ApiEnvelopes.ListEnvelope;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.soundemotion.service.CommentService;

/**
 * 评论控制器：提供作品评论分页查询（公开）、发表评论（需登录）、删除评论（作者或管理员）3 个接口。
 */
@RestController
@RequestMapping("/api/v1")
public class CommentController {

    private final CommentService commentService;

    /**
     * 构造评论控制器。
     *
     * @param commentService 评论业务服务
     */
    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /**
     * GET /api/v1/tracks/{trackId}/comments：游标分页查询某作品的评论（注意路径参数是曲目主键 trk_xxx，不是 slug）。
     *
     * @param trackId 曲目主键
     * @param cursor  分页游标（首页不传）
     * @param limit   每页条数，默认 20，范围 1–50
     * @return 当前页评论列表与分页 meta
     */
    @GetMapping("/tracks/{trackId}/comments")
    public ListEnvelope<CommentVO, CommentPageMetaVO> list(@PathVariable String trackId,
                                                               @RequestParam(required = false) String cursor,
                                                               @RequestParam(defaultValue = "20") int limit) {
        return commentService.list(trackId, cursor, limit);
    }

    /**
     * POST /api/v1/tracks/{trackId}/comments：发表一条新评论（需登录态与 CSRF Token）。
     *
     * @param trackId 曲目主键
     * @param body    评论内容请求体（经 Bean Validation 校验）
     * @return HTTP 201 与创建成功的评论对象
     */
    @PostMapping("/tracks/{trackId}/comments")
    public ResponseEntity<DataEnvelope<CommentVO>> create(@PathVariable String trackId,
                                                                @Valid @RequestBody CommentCreateDTO body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.create(trackId, body));
    }

    /**
     * DELETE /api/v1/comments/{commentId}：删除指定评论（需本人或管理员）。
     *
     * @param commentId 评论主键（cmt_xxx）
     * @return HTTP 204 无内容响应
     */
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable String commentId) {
        commentService.delete(commentId);
        return ResponseEntity.noContent().build();
    }
}
