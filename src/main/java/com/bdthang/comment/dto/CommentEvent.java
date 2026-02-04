package com.bdthang.comment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentEvent {

    private String eventType; // COMMENT_CREATED, COMMENT_LIKED, COMMENT_DELETED
    
    private Long commentId;
    private Long postId;
    private Long userId;
    private String userName;
    private String content;
    private Long likeCount;
    
    private LocalDateTime timestamp;
}
