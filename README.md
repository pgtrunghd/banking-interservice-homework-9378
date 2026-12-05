# Banking Account Service — Bài tập 3

Triển khai mạng Docker nội bộ và lưu dữ liệu PostgreSQL qua các lần khởi động lại bằng Docker Compose.

## Yêu cầu

- Docker Desktop
- JDK 17 nếu cần build ứng dụng trực tiếp

## Chạy ứng dụng

```bash
docker compose up -d --build
docker compose ps
```

Compose tạo mạng bridge `banking-network` và kết nối cả `core-db` với `account-service` vào mạng này. Database chỉ lắng nghe trong mạng Docker, không ánh xạ cổng PostgreSQL ra máy host. API được ánh xạ tại `http://localhost:8080`.

Volume có tên `pg-data` được gắn vào `/var/lib/postgresql/data` để giữ dữ liệu database sau khi xóa và tạo lại container.

## Kiểm tra dữ liệu bền vững

Tạo hoặc truy vấn tài khoản qua API, sau đó chạy:

```bash
docker compose down
docker compose up -d
docker compose ps
```

Gọi lại endpoint GET với ID đã tạo, ví dụ:

```http
GET http://localhost:8080/api/accounts/1
```

Container database sẽ dùng lại volume `pg-data`, vì vậy bản ghi vẫn tồn tại. `docker compose down` không xóa named volume; không thêm `-v` nếu muốn giữ dữ liệu.

## Bằng chứng

- `evidence/bai-3-compose-down-up.png`: kết quả `docker compose down`, `up -d` và trạng thái dịch vụ; PostgreSQL không có ánh xạ cổng host.
- `evidence/bai-3-postman-persistence.png`: Postman trả `200 OK` với tài khoản sau khi khởi động lại dịch vụ.
- Các ảnh và log kiểm tra trước đó của bài Account Service cũng được giữ trong `evidence/`.
