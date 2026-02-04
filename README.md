# Comment Service - Microservice

Service độc lập để quản lý comments và reactions cho posts.

## Tính năng

- ✅ Tạo comment cho post
- ✅ Xem danh sách comments
- ✅ Like/React comment
- ✅ Xóa comment (soft delete)
- ✅ Đếm số comments theo post
- ✅ Redis caching cho counter

## Công nghệ

- **Spring Boot 3.2.1**
- **PostgreSQL** - Database
- **Redis** - Counter caching
- **Kafka** - Event streaming
- **Java 17**

## Port

Service chạy trên port **8081**

## API Endpoints

### Tạo comment
```http
POST /api/comments
Content-Type: application/json

{
  "postId": 1,
  "userId": 123,
  "userName": "John Doe",
  "content": "This is a comment"
}
```

### Lấy comments của post
```http
GET /api/comments/post/{postId}
```

Response:
```json
{
  "comments": [
    {
      "id": 1,
      "postId": 1,
      "userId": 123,
      "userName": "John Doe",
      "content": "This is a comment",
      "likeCount": 5,
      "createdAt": "2026-02-04T10:00:00",
      "updatedAt": "2026-02-04T10:00:00"
    }
  ],
  "total": 1
}
```

### Lấy chi tiết comment
```http
GET /api/comments/{id}
```

### Like comment
```http
POST /api/comments/{id}/like
```

### Xóa comment
```http
DELETE /api/comments/{id}
```

### Đếm comments của post
```http
GET /api/comments/post/{postId}/count
```

Response:
```json
{
  "count": 42
}
```

## Cấu trúc Database

### Table: comments

| Column | Type | Description |
|--------|------|-------------|
| id | BIGINT | Primary Key |
| post_id | BIGINT | ID của post (foreign reference) |
| user_id | BIGINT | ID của user |
| user_name | VARCHAR(255) | Tên user |
| content | TEXT | Nội dung comment |
| like_count | BIGINT | Số lượt like |
| created_at | TIMESTAMP | Thời gian tạo |
| updated_at | TIMESTAMP | Thời gian cập nhật |
| status | VARCHAR(20) | ACTIVE/DELETED |

## Redis Keys

- `post:comment:count:{postId}` - Số lượng comments của post
- `comment:like:{commentId}` - Số lượt like của comment

## Kafka Events

Service này publish các events sau lên Kafka topic `comment-events`:

### COMMENT_CREATED
```json
{
  "eventType": "COMMENT_CREATED",
  "commentId": 1,
  "postId": 1,
  "userId": 123,
  "userName": "John Doe",
  "content": "Great post!",
  "likeCount": 0,
  "timestamp": "2026-02-04T10:00:00"
}
```

### COMMENT_LIKED
```json
{
  "eventType": "COMMENT_LIKED",
  "commentId": 1,
  "postId": 1,
  "userId": 123,
  "userName": "John Doe",
  "likeCount": 5,
  "timestamp": "2026-02-04T10:05:00"
}
```

### COMMENT_DELETED
```json
{
  "eventType": "COMMENT_DELETED",
  "commentId": 1,
  "postId": 1,
  "userId": 123,
  "userName": "John Doe",
  "timestamp": "2026-02-04T10:10:00"
}
```

**Use cases cho consumers:**
- **Notification Service**: Gửi thông báo cho author khi có comment mới
- **Analytics Service**: Track user engagement, trending posts
- **Post Service**: Update comment count, user activity
- **Search Service**: Re-index posts với comment count mới

## Prerequisites

### Kafka Setup
```bash
# Start Zookeeper
bin/zookeeper-server-start.sh config/zookeeper.properties

# Start Kafka
bin/kafka-server-start.sh config/server.properties

# Create topic (optional - auto-created by app)
bin/kafka-topics.sh --create --topic comment-events --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1
```

## Chạy service

```bash
cd comment
mvn clean install
mvn spring-boot:run
```

Service sẽ chạy tại: http://localhost:8081

## Kiến trúc Microservices

Service này độc lập hoàn toàn và có thể:
- Deploy riêng
- Scale riêng
- Có database riêng (hoặc shared với Post Service)
- Giao tiếp với Post Service qua REST API

## Tích hợp với Post Service

Comment Service có thể gọi Post Service để:
- Verify post tồn tại trước khi tạo comment
- Lấy thông tin post khi cần

```java
// Ví dụ: Gọi Post Service
RestTemplate restTemplate = new RestTemplate();
String postServiceUrl = "http://localhost:8080/api/posts/" + postId;
Post post = restTemplate.getForObject(postServiceUrl, Post.class);
```

## Future Enhancements

- [ ] Kafka events khi có comment mới
- [ ] Notification service integration
- [ ] Reply to comments (nested comments)
- [ ] Comment moderation
- [ ] Rate limiting per user
