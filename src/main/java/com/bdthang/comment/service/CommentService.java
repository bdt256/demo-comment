package com.bdthang.comment.service;

import com.bdthang.comment.dto.CommentEvent;
import com.bdthang.comment.dto.CommentRequest;
import com.bdthang.comment.dto.CommentResponse;
import com.bdthang.comment.entity.Comment;
import com.bdthang.comment.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommentService {

    private final CommentRepository commentRepository;
    private final RedisService redisService;
    private final KafkaProducerService kafkaProducerService;

    /**
     * Tạo comment mới
     */
    @Transactional
    public CommentResponse createComment(CommentRequest request) {
        log.info("Creating comment for post: {}", request.getPostId());

        Comment comment = Comment.builder()
                .postId(request.getPostId())
                .userId(request.getUserId())
                .userName(request.getUserName())
                .content(request.getContent())
                .status("ACTIVE")
                .build();

        Comment savedComment = commentRepository.save(comment);
        
        // Increment comment count in Redis
        String countKey = "post:comment:count:" + request.getPostId();
        redisService.increment(countKey);

        // Publish Kafka event
        CommentEvent event = CommentEvent.builder()
                .eventType("COMMENT_CREATED")
                .commentId(savedComment.getId())
                .postId(savedComment.getPostId())
                .userId(savedComment.getUserId())
                .userName(savedComment.getUserName())
                .content(savedComment.getContent())
                .likeCount(savedComment.getLikeCount())
                .timestamp(LocalDateTime.now())
                .build();
        kafkaProducerService.publishCommentEvent(event);

        log.info("Comment created successfully: {}", savedComment.getId());
        return CommentResponse.fromEntity(savedComment);
    }

    /**
     * Lấy danh sách comments của post
     */
    public List<CommentResponse> getCommentsByPostId(Long postId) {
        log.info("Fetching comments for post: {}", postId);
        
        List<Comment> comments = commentRepository.findByPostIdAndStatusOrderByCreatedAtDesc(postId, "ACTIVE");
        
        return comments.stream()
                .map(CommentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Đếm số comments của post
     */
    public Long countCommentsByPostId(Long postId) {
        // Try Redis first
        String countKey = "post:comment:count:" + postId;
        Long count = redisService.get(countKey, Long.class);
        
        if (count == null) {
            // Fallback to database
            count = commentRepository.countByPostIdAndStatus(postId, "ACTIVE");
            redisService.set(countKey, count, 3600);
        }
        
        return count;
    }

    /**
     * Like comment
     */
    @Transactional
    public CommentResponse likeComment(Long commentId) {
        log.info("Liking comment: {}", commentId);

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        // Increment like count in Redis
        String likeKey = "comment:like:" + commentId;
        Long likes = redisService.increment(likeKey);
        
        // Update entity for response
        comment.setLikeCount(likes);

        // Publish Kafka event
        CommentEvent event = CommentEvent.builder()
                .eventType("COMMENT_LIKED")
                .commentId(comment.getId())
                .postId(comment.getPostId())
                .userId(comment.getUserId())
                .userName(comment.getUserName())
                .likeCount(likes)
                .timestamp(LocalDateTime.now())
                .build();
        kafkaProducerService.publishCommentEvent(event);

        log.info("Comment liked successfully: {}", commentId);
        return CommentResponse.fromEntity(comment);
    }

    /**
     * Xóa comment (soft delete)
     */
    @Transactional
    public void deleteComment(Long commentId) {
        log.info("Deleting comment: {}", commentId);

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        comment.setStatus("DELETED");
        commentRepository.save(comment);

        // Decrement comment count in Redis
        String countKey = "post:comment:count:" + comment.getPostId();
        redisService.decrement(countKey);

        // Publish Kafka event
        CommentEvent event = CommentEvent.builder()
                .eventType("COMMENT_DELETED")
                .commentId(comment.getId())
                .postId(comment.getPostId())
                .userId(comment.getUserId())
                .userName(comment.getUserName())
                .timestamp(LocalDateTime.now())
                .build();
        kafkaProducerService.publishCommentEvent(event);

        log.info("Comment deleted successfully: {}", commentId);
    }

    /**
     * Lấy chi tiết 1 comment
     */
    public CommentResponse getCommentById(Long commentId) {
        log.info("Fetching comment: {}", commentId);
        
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        return CommentResponse.fromEntity(comment);
    }
}
