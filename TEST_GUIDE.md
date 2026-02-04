# 🧪 Testing Guide - Comment Service

## Prerequisites

Đảm bảo các service đang chạy:
- ✅ PostgreSQL (Neon Cloud)
- ✅ Redis (Cloud)
- ✅ Kafka (Local port 9092)
- ✅ Comment Service (Port 8081)

## 📋 Test Data

Service sẽ tự động tạo table `comments` khi khởi động.

## 🚀 Quick Start Testing

### Option 1: VS Code REST Client

1. Install **REST Client** extension
2. Open `test-api.http`
3. Click "Send Request" trên mỗi request

### Option 2: cURL Commands

```bash
# Create Comment
curl -X POST http://localhost:8081/api/comments \
  -H "Content-Type: application/json" \
  -d '{
    "postId": 1,
    "userId": 123,
    "userName": "John Doe",
    "content": "Great post! Very helpful."
  }'

# Get Comments by Post
curl "http://localhost:8081/api/comments/post/1"

# Like Comment
curl -X POST http://localhost:8081/api/comments/1/like

# Count Comments
curl "http://localhost:8081/api/comments/post/1/count"

# Delete Comment
curl -X DELETE http://localhost:8081/api/comments/1
```

### Option 3: Postman

Import file `test-api.http` hoặc tạo collection với các endpoints trên.

## 🔍 Testing Scenarios

### Scenario 1: Create & Get Comments
```
1. POST /api/comments - Tạo 3 comments cho post ID 1
2. GET /api/comments/post/1 - Xem danh sách comments
3. Verify: Có 3 comments, sorted by createdAt DESC
4. Check Kafka: Event "COMMENT_CREATED" đã được publish
```

### Scenario 2: Like Comment
```
1. POST /api/comments/1/like (5 lần)
2. GET /api/comments/1 - Verify likeCount = 5
3. Check Redis: Key "comment:like:1" = 5
4. Check Kafka: 5 events "COMMENT_LIKED" đã được publish
```

### Scenario 3: Delete Comment
```
1. DELETE /api/comments/1
2. GET /api/comments/post/1 - Comment không còn trong list
3. GET /api/comments/post/1/count - Count giảm 1
4. Check Redis: Counter đã giảm
5. Check Kafka: Event "COMMENT_DELETED" đã được publish
```

### Scenario 4: Redis Counter Cache
```
1. POST /api/comments (3 comments cho post 1)
   → Redis key "post:comment:count:1" = 3
2. GET /api/comments/post/1/count
   → Cache HIT from Redis
3. DELETE /api/comments/1
   → Redis counter decremented to 2
```

### Scenario 5: Event-Driven Flow
```
1. POST /api/comments - Create comment
   → Kafka event published
   → Notification Service gửi email cho post author
   → Analytics Service track engagement
   → Post Service update comment count
```

## 🛠️ Monitoring

### Check Redis Cache
```bash
# Connect to Redis
redis-cli -h redis-11076.c252.ap-southeast-1-1.ec2.cloud.redislabs.com -p 11076 -a qy1O0DjpFsbK2AtvU6dzJprlOxkBRXeh --tls

# Check comment count
GET post:comment:count:1

# Check like count
GET comment:like:1

# List all comment-related keys
KEYS *comment*
```

### Check Kafka Events
```bash
# Start Kafka console consumer
bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic comment-events --from-beginning

# Expected output:
# {"eventType":"COMMENT_CREATED","commentId":1,"postId":1,...}
# {"eventType":"COMMENT_LIKED","commentId":1,"postId":1,"likeCount":1,...}
# {"eventType":"COMMENT_DELETED","commentId":1,"postId":1,...}
```

### Check Database
```sql
-- View all comments
SELECT * FROM comments ORDER BY created_at DESC;

-- Count comments by post
SELECT post_id, COUNT(*) as total 
FROM comments 
WHERE status = 'ACTIVE' 
GROUP BY post_id;

-- View deleted comments
SELECT * FROM comments WHERE status = 'DELETED';
```

## 📊 Performance Testing

### Load Test với Apache Bench
```bash
# Create 1000 comments
ab -n 1000 -c 10 -p comment.json -T application/json \
  http://localhost:8081/api/comments

# Like comment 1000 times
ab -n 1000 -c 10 -X POST \
  http://localhost:8081/api/comments/1/like
```

### Stress Test với JMeter
1. Create Thread Group: 100 users, 10 loops
2. Add HTTP Requests:
   - Create Comment
   - Get Comments
   - Like Comment
3. Add Listeners: View Results Tree, Summary Report

## 🐛 Troubleshooting

### Issue: Comments không xuất hiện
**Solution:**
1. Check DB: `SELECT * FROM comments WHERE status = 'ACTIVE'`
2. Check application logs for errors
3. Verify postId tồn tại

### Issue: Kafka events không publish
**Solution:**
1. Check Kafka running: `jps | grep Kafka`
2. Check topic exists: `bin/kafka-topics.sh --list --bootstrap-server localhost:9092`
3. Check application.yml kafka config

### Issue: Redis counter không đúng
**Solution:**
1. Clear Redis: `FLUSHDB`
2. Restart service để rebuild counters
3. Check Redis connection in logs

## ✅ Validation Checklist

- [ ] Create comment → DB inserted, Redis counter++, Kafka event published
- [ ] Get comments → Return sorted by created_at DESC
- [ ] Like comment → Redis counter++, Kafka event published
- [ ] Delete comment → Soft delete (status=DELETED), Redis counter--, Kafka event
- [ ] Count comments → Redis cache hit/miss working
- [ ] Kafka consumers receiving events properly

## 🚀 Integration with Other Services

### Post Service Integration
```bash
# Verify post exists before creating comment
curl http://localhost:8080/api/posts/1

# Create comment if post exists
curl -X POST http://localhost:8081/api/comments \
  -H "Content-Type: application/json" \
  -d '{"postId": 1, "userName": "User", "content": "Comment"}'
```

### Consumer Service (Example)
```java
@KafkaListener(topics = "comment-events", groupId = "notification-service")
public void handleCommentEvent(CommentEvent event) {
    if (event.getEventType().equals("COMMENT_CREATED")) {
        // Send notification to post author
        notificationService.notifyAuthor(event.getPostId(), event.getUserName());
    }
}
```

## 📈 Metrics to Monitor

1. **Response Time**: < 200ms for GET, < 500ms for POST
2. **Cache Hit Rate**: > 80% for comment counts
3. **Kafka Event Delivery**: 99.9% success rate
4. **Database Connections**: Monitor connection pool usage
5. **Redis Memory**: Track memory usage for counters

## 🔄 Continuous Testing

### Run Tests on Every Deploy
```bash
#!/bin/bash
# test-suite.sh

# Start services
docker-compose up -d

# Wait for services to be ready
sleep 10

# Run API tests
newman run comment-api-tests.json

# Check results
if [ $? -eq 0 ]; then
    echo "✅ All tests passed"
else
    echo "❌ Tests failed"
    exit 1
fi
```

## 📝 Test Coverage Goals

- Unit Tests: > 80%
- Integration Tests: > 70%
- API Tests: 100% endpoint coverage
- Load Tests: Handle 1000 req/sec
- Kafka Event Tests: All events validated

---

**Happy Testing! 🎉**

For issues or questions, check the main README.md or logs.
