package com.bdthang.comment.service;

import com.bdthang.comment.dto.CommentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    @Value("${spring.kafka.topics.comment-events}")
    private String eventsTopic;

    private final KafkaTemplate<String, CommentEvent> kafkaTemplate;

    /**
     * Publish comment event to Kafka
     */
    public void publishCommentEvent(CommentEvent event) {
        log.info("Publishing comment event: {} for comment ID: {}", event.getEventType(), event.getCommentId());

        CompletableFuture<SendResult<String, CommentEvent>> future = 
            kafkaTemplate.send(eventsTopic, event.getCommentId().toString(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish comment event: {}", event.getEventType(), ex);
            } else {
                log.info("Comment event published successfully: {} - Partition: {}, Offset: {}",
                        event.getEventType(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
