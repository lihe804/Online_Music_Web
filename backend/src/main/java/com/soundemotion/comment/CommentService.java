package com.soundemotion.comment;

import com.soundemotion.comment.dto.CommentDtos.CommentAuthorResponse;
import com.soundemotion.comment.dto.CommentDtos.CommentPageMeta;
import com.soundemotion.comment.dto.CommentDtos.CommentResponse;
import com.soundemotion.comment.dto.CommentDtos.CreateCommentRequest;
import com.soundemotion.common.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.ApiEnvelopes.ListEnvelope;
import com.soundemotion.common.ApiException;
import com.soundemotion.security.AppUserPrincipal;
import com.soundemotion.track.TrackEntity;
import com.soundemotion.track.TrackRepository;
import com.soundemotion.user.UserEntity;
import com.soundemotion.user.UserRepository;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final TrackRepository trackRepository;
    private final UserRepository userRepository;
    private final CursorCodec cursorCodec;

    public CommentService(CommentRepository commentRepository, TrackRepository trackRepository,
                          UserRepository userRepository, CursorCodec cursorCodec) {
        this.commentRepository = commentRepository;
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
        this.cursorCodec = cursorCodec;
    }

    @Transactional(readOnly = true)
    public ListEnvelope<CommentResponse, CommentPageMeta> list(String trackId, String cursor, int limit) {
        if (limit < 1 || limit > 50) {
            throw ApiException.validation("limit", "评论分页大小必须在 1–50 之间");
        }
        if (trackRepository.findByIdAndPublishedTrue(trackId).isEmpty()) {
            throw ApiException.trackNotFound();
        }

        AppUserPrincipal principal = AppUserPrincipal.current();
        Pageable pageable = PageRequest.of(0, limit + 1);
        List<CommentEntity> fetched;
        if (cursor == null) {
            fetched = commentRepository.findFirstPage(trackId, pageable);
        } else {
            CursorCodec.DecodedCursor decoded = cursorCodec.decode(cursor);
            fetched = commentRepository.findAfterCursor(trackId, decoded.createdAt(), decoded.lastId(), pageable);
        }

        boolean hasMore = fetched.size() > limit;
        List<CommentEntity> pageItems = hasMore ? fetched.subList(0, limit) : fetched;
        List<CommentResponse> data = pageItems.stream().map(item -> toResponse(item, principal)).toList();
        String nextCursor = hasMore && !pageItems.isEmpty()
                ? cursorCodec.encode(pageItems.get(pageItems.size() - 1).getCreatedAt(), pageItems.get(pageItems.size() - 1).getId())
                : null;

        return new ListEnvelope<>(data, new CommentPageMeta(nextCursor, hasMore));
    }

    @Transactional
    public DataEnvelope<CommentResponse> create(String trackId, CreateCommentRequest body) {
        AppUserPrincipal principal = AppUserPrincipal.current();
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录后再发表评论");
        }
        String content = body.content();
        if (content == null || content.isBlank() || content.length() > 500) {
            throw ApiException.validation("content", "评论长度必须为 1–500 个字符");
        }

        TrackEntity track = trackRepository.findByIdAndPublishedTrue(trackId).orElseThrow(ApiException::trackNotFound);
        UserEntity author = userRepository.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "登录状态已失效"));

        CommentEntity comment = new CommentEntity(
                "cmt_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20),
                track,
                author,
                content,
                Instant.now().truncatedTo(ChronoUnit.MILLIS)
        );
        CommentEntity saved = commentRepository.save(comment);
        trackRepository.incrementCommentCount(trackId);
        return new DataEnvelope<>(toResponse(saved, principal));
    }

    @Transactional
    public void delete(String commentId) {
        AppUserPrincipal principal = AppUserPrincipal.current();
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "请先登录后再操作");
        }
        CommentEntity comment = commentRepository.findById(commentId).orElseThrow(ApiException::commentNotFound);
        boolean owner = comment.getAuthor().getId().equals(principal.id());
        if (!owner && !principal.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "只能删除自己的评论");
        }
        String trackId = comment.getTrack().getId();
        commentRepository.delete(comment);
        commentRepository.flush();
        trackRepository.decrementCommentCount(trackId);
    }

    private CommentResponse toResponse(CommentEntity comment, AppUserPrincipal principal) {
        boolean canDelete = principal != null && (principal.isAdmin()
                || comment.getAuthor().getId().equals(principal.id()));
        UserEntity author = comment.getAuthor();
        return new CommentResponse(
                comment.getId(),
                comment.getTrack().getId(),
                comment.getContent(),
                new CommentAuthorResponse(author.getId(), author.getDisplayName(), author.getAvatarUrl()),
                DateTimeFormatter.ISO_INSTANT.format(comment.getCreatedAt()),
                canDelete
        );
    }
}
