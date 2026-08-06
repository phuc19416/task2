# Purchase Analytics Service

Spring Boot 3 / Java 21 service nhận purchase event từ Kafka topic
`purchase-events`, lưu cục bộ trong RocksDB và trả thống kê qua REST API.
Không dùng SQL database, Redis hoặc cache ngoài RocksDB.

## Yêu cầu

- JDK 21
- Maven 3.9+
- Kafka (mặc định `localhost:9092`)

Khởi động Kafka local nhanh bằng Docker:

```bash
docker run --rm --name purchase-kafka -p 9092:9092 apache/kafka:3.7.1
```

Nếu Kafka không chạy tại local, đặt biến môi trường
`KAFKA_BOOTSTRAP_SERVERS`, ví dụ `kafka.internal:9092`.

## Chạy service

```bash
mvn test
mvn spring-boot:run
```

Cấu hình mặc định nằm tại
[`application.yml`](src/main/resources/application.yml):

- `app.timezone=Asia/Ho_Chi_Minh`
- `app.retention.mode=DAY`
- `app.retention.test-block-minutes=5`
- `app.rocksdb.path=./data/purchase-analytics-rocksdb`

RocksDB được đóng cùng lifecycle của Spring. Giữ nguyên đường dẫn RocksDB
giúp dữ liệu tồn tại qua lần restart, miễn là retention window chưa hết hạn.

## Retention

`DAY` là mode mặc định. Window là ngày lịch hiện tại theo
`Asia/Ho_Chi_Minh`: `[00:00, 00:00 ngày kế tiếp)`. Event ngoài ngày hiện
tại bị từ chối. Scheduler xóa các window cũ, đồng thời API luôn chỉ đọc
window hiện tại nên không lộ dữ liệu quá hạn kể cả trước tick scheduler.

Để thử window 5 phút:

```bash
mvn spring-boot:run "-Dspring-boot.run.arguments=--app.retention.mode=TEST_BLOCK --app.retention.test-block-minutes=5"
```

`TEST_BLOCK` căn theo block thời gian thực (ví dụ 10:15:00–10:20:00).
Khi có event đầu tiên của block mới hoặc scheduler chạy, toàn bộ key của
block cũ bị xóa.

## Gửi fake data

Fake producer chỉ tồn tại khi bật profile `fake-data`; production mặc định
không bật profile này. Nó gửi event hợp lệ vào `purchase-events`.

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=fake-data" "-Dspring-boot.run.arguments=--app.fake-data.event-count=20 --app.fake-data.interval-ms=1000"
```

`event-count` là tổng số event phát, còn `interval-ms` là khoảng cách giữa
hai event.

## REST API

Sau khi app chạy, thử:

```bash
curl http://localhost:8080/api/analytics/summary
curl "http://localhost:8080/api/analytics/top-products?limit=5"
curl "http://localhost:8080/api/analytics/top-buyers?limit=5"
```

Khi window trống, summary trả `200` với các số `0`; hai endpoint top trả
`[]`. `limit` chỉ nhận 1–100. Ví dụ `limit=0` trả:

```json
{
  "error": "BAD_REQUEST",
  "message": "limit phải nằm trong khoảng từ 1 đến 100",
  "timestamp": "2026-08-06T10:20:00+07:00"
}
```

## Luồng và tính nhất quán

```
Kafka raw JSON
  -> PurchaseEventConsumer
  -> PurchaseEventValidator
  -> PurchaseStorageService / RetentionPolicy
  -> RocksDbRepository
  -> AnalyticsService
  -> /api/analytics/*
```

RocksDB lưu các prefix:

- `event:{windowId}:{orderId}`
- `buyer:{windowId}:{buyerId}`
- `product:{windowId}:{productId}`
- `summary:{windowId}`
- `meta:{windowId}`

Repository kiểm tra duplicate `orderId` trong cùng một local lock, sau đó
ghi event, buyer aggregate, product aggregate, summary và metadata trong một
RocksDB `WriteBatch`. Vì vậy duplicate không cộng lại số liệu; nếu Kafka
redeliver sau khi process restart, event key đã có sẽ bị bỏ qua. Một
`WriteBatch` được commit nguyên tử, tránh aggregate nửa chừng khi native
write lỗi. API chỉ scan prefix aggregate buyer/product khi cần top list, không
scan event hay toàn bộ database.

## Test

```bash
mvn test
```

Suite gồm validator, cả hai retention policy, storage/analytics service,
consumer, RocksDB integration (bao gồm restart, cleanup và idempotency), và
MockMvc controller contract.
