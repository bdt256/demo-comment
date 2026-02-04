package com.bdthang.comment.controller;

import com.bdthang.comment.dto.CommentRequest;
import com.bdthang.comment.dto.CommentResponse;
import com.bdthang.comment.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
@Slf4j
public class CommentController {

    private final CommentService commentService;

    /**
     * Tạo comment mới
     * POST /api/comments
     */
    @PostMapping
    public ResponseEntity<CommentResponse> createComment(@Valid @RequestBody CommentRequest request) {
        log.info("Creating new comment for post: {}", request.getPostId());
        CommentResponse response = commentService.createComment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Lấy danh sách comments của post
     * GET /api/comments/post/{postId}
     */
    @GetMapping("/post/{postId}")
    public ResponseEntity<Map<String, Object>> getCommentsByPost(@PathVariable Long postId) {
        log.info("Fetching comments for post: {}", postId);
        
        List<CommentResponse> comments = commentService.getCommentsByPostId(postId);
        Long totalComments = commentService.countCommentsByPostId(postId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("comments", comments);
        response.put("total", totalComments);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Lấy chi tiết 1 comment
     * GET /api/comments/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<CommentResponse> getCommentById(@PathVariable Long id) {
        log.info("Fetching comment: {}", id);
        CommentResponse response = commentService.getCommentById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Like comment
     * POST /api/comments/{id}/like
     */
    @PostMapping("/{id}/like")
    public ResponseEntity<CommentResponse> likeComment(@PathVariable Long id) {
        log.info("Liking comment: {}", id);
        CommentResponse response = commentService.likeComment(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Xóa comment
     * DELETE /api/comments/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteComment(@PathVariable Long id) {
        log.info("Deleting comment: {}", id);
        commentService.deleteComment(id);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Comment deleted successfully");
        
        return ResponseEntity.ok(response);
    }

    /**
     * Đếm số comments của post
     * GET /api/comments/post/{postId}/count
     */
    @GetMapping("/post/{postId}/count")
    public ResponseEntity<Map<String, Long>> countCommentsByPost(@PathVariable Long postId) {
        log.info("Counting comments for post: {}", postId);
        
        Long count = commentService.countCommentsByPostId(postId);
        
        Map<String, Long> response = new HashMap<>();
        response.put("count", count);
        
        return ResponseEntity.ok(response);
    }
}
