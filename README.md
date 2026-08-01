# Gold Price API

REST API Spring Boot đọc giá vàng từ H2 theo luồng phân tầng:

`Controller -> Service -> Repository -> GoldPrice Entity -> GoldPriceMapper -> GoldPriceResponse DTO -> JSON`

## Yêu cầu và cách chạy

- JDK 21
- Maven 3.9+

```bash
mvn clean test
mvn spring-boot:run
```

Ứng dụng mặc định chạy tại `http://localhost:8080`. Database H2 in-memory được tạo lại
và nạp `data.sql` mỗi lần ứng dụng khởi động. H2 Console có tại
[http://localhost:8080/h2-console](http://localhost:8080/h2-console), JDBC URL là
`jdbc:h2:mem:goldpricedb`, user `sa`, password để trống.

## API contract

### Lấy giá vàng theo ngày

```http
GET /api/gold-prices?date=2026-07-02
```

- `date` bắt buộc, định dạng ISO `yyyy-MM-dd`.
- Trả `200 OK` cùng danh sách tăng dần theo `updatedAt`, rồi theo `brand` nếu trùng giờ.
- Trả `404 NOT_FOUND` khi ngày không có dữ liệu.

### Lấy giá vàng theo brand và ngày

```http
GET /api/gold-prices/{brand}?date=2026-07-02
```

- `brand` chỉ nhận chữ cái ASCII, chữ số, `-` và `_`; tìm kiếm không phân biệt hoa/thường.
- Trả `200 OK` cùng danh sách tăng dần theo `updatedAt`.
- Trả `404 NOT_FOUND` khi brand/ngày không có dữ liệu.

Mỗi phần tử thành công có đúng bảy field, không có `id`:

```json
{
  "name": "Vàng miếng SJC",
  "brand": "SJC",
  "buyPrice": 80000000,
  "sellPrice": 82000000,
  "currency": "VND",
  "weightUnit": "lượng",
  "updatedAt": "2026-07-02T00:00:00"
}
```

Lỗi validation/binding trả `400 BAD_REQUEST`; không tìm thấy dữ liệu trả
`404 NOT_FOUND`. Cả hai dùng đúng schema:

```json
{
  "error": "BAD_REQUEST",
  "message": "...",
  "timestamp": "2026-08-01T12:00:00"
}
```

### Health check

```http
GET /health
```

Trả `200 OK` khi ứng dụng đang chạy.

## Link test nhanh

- [Giá ngày 2026-07-02](http://localhost:8080/api/gold-prices?date=2026-07-02)
- [Giá SJC, truy vấn brand viết thường](http://localhost:8080/api/gold-prices/sjc?date=2026-07-02)
- [Ngày không có dữ liệu](http://localhost:8080/api/gold-prices?date=2026-07-03)
- [Thiếu date](http://localhost:8080/api/gold-prices)
- [Health](http://localhost:8080/health)

## Dữ liệu seed

`src/main/resources/data.sql` chứa đúng 15 bản ghi ngày `2026-07-02`, mỗi giờ một
bản ghi từ `00:00:00` đến `14:00:00`. Tất cả dùng `VND`, đơn vị `lượng`, giá dương
và giá bán không thấp hơn giá mua.

| Giờ | Brand | Giá mua | Giá bán |
|---:|:---|---:|---:|
| 00:00 | SJC | 80,000,000 | 82,000,000 |
| 01:00 | DOJI | 79,900,000 | 81,900,000 |
| 02:00 | PNJ | 79,800,000 | 81,800,000 |
| 03:00 | BTMC | 79,700,000 | 81,700,000 |
| 04:00 | MIHONG | 79,600,000 | 81,600,000 |
| 05:00 | PHUQUY | 79,500,000 | 81,500,000 |
| 06:00 | BTMH | 79,400,000 | 81,400,000 |
| 07:00 | DOJI | 79,300,000 | 81,300,000 |
| 08:00 | SJC | 79,200,000 | 81,200,000 |
| 09:00 | PNJ | 79,100,000 | 81,100,000 |
| 10:00 | BTMC | 79,000,000 | 81,000,000 |
| 11:00 | MIHONG | 78,900,000 | 80,900,000 |
| 12:00 | PHUQUY | 78,800,000 | 80,800,000 |
| 13:00 | BTMH | 78,700,000 | 80,700,000 |
| 14:00 | DOJI | 78,600,000 | 80,600,000 |

Trong 15 bản ghi có đúng hai bản ghi `SJC` tại 00:00 và 08:00.

## Test

Các test được tách theo trách nhiệm từng tầng:

- `GoldPriceMapperTest`: mapping Entity sang DTO.
- `GoldPriceServiceTest`: orchestration repository, khoảng ngày và nhánh not-found.
- `GoldPriceRepositoryTest`: query nửa mở `[start, end)` và tính toàn vẹn 15 seed record.
- `GoldPriceControllerTest`: HTTP status, validation và JSON contract.

Chạy riêng từng tầng:

```bash
mvn -Dtest=GoldPriceMapperTest test
mvn -Dtest=GoldPriceServiceTest test
mvn -Dtest=GoldPriceRepositoryTest test
mvn -Dtest=GoldPriceControllerTest test
```

Chạy toàn bộ:

```bash
mvn test
```
