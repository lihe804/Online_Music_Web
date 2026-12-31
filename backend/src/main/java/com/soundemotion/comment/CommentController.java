package com.soundemotion.comment;

import com.soundemotion.comment.dto.CommentDtos.CommentPageMeta;
import com.soundemotion.comment.dto.CommentDtos.CommentResponse;
import com.soundemotion.comment.dto.CommentDtos.CreateCommentRequest;
import com.soundemotion.common.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.ApiEnvelopes.ListEnvelope;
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

@RestController
@RequestMapping("/api/v1")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/tracks/{trackId}/comments")
    public ListEnvelope<CommentResponse, CommentPageMeta> list(@PathVariable String trackId,
                                                               @RequestParam(required = false) String cursor,
                                                               @RequestParam(defaultValue = "20") int limit) {
        return commentService.list(trackId, cursor, limit);
    }

    @PostMapping("/tracks/{trackId}/comments")
    public ResponseEntity<DataEnvelope<CommentResponse>> create(@PathVariable String trackId,
                                                                @Valid @RequestBody CreateCommentRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.create(trackId, body));
    }

    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable String commentId) {
        commentService.delete(commentId);
        return ResponseEntity.noContent().build();
    }
}
