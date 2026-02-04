package com.bdthang.comment.repository;

import com.bdthang.comment.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    
    List<Comment> findByPostIdAndStatus(Long postId, String status);
    
    List<Comment> findByPostIdAndStatusOrderByCreatedAtDesc(Long postId, String status);
    
    Long countByPostIdAndStatus(Long postId, String status);
}
