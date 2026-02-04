package com.bdthang.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentRequest {

    @NotNull(message = "Post ID is required")
    private Long postId;

    private Long userId;

    @NotBlank(message = "User name is required")
    private String userName;

    @NotBlank(message = "Content is required")
    private String content;
}
