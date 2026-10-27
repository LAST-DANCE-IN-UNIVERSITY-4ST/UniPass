Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-15
Nguồn tham chiếu: `.vibe/UNI-15/SPECS.md`, `docs/database/02-organization-network.md`, `docs/specs/bao/srs-02-mang-luoi.md`

# Chương 1 — Cơ sở: Mạng lưới tuyến và điểm dừng

## 1.1 Khảo sát liên quan
Metro Hà Nội tuyến 2A (Cát Linh – Hà Đông) và mạng buýt Transerco là hai nguồn sự thật về ga/điểm dừng và nhà vận hành. UniPass không tính cước từ khoảng cách đường chim bay; cự ly lấy từ cự ly tích lũy trên biến thể lộ trình (`CumulativeDistanceM`).

## 1.2 Bài toán chức năng
Module Đo cung cấp danh mục tổ chức, tuyến, biến thể, điểm dừng (có `ZoneCode` RING1/OUTSIDE) và thiết bị AFC. Giao diện `NetworkQuery` cho phép module khác đọc cự ly mét, vùng điểm và `OrganizationId` của tuyến mà không gọi trực tiếp bảng mạng.

## 1.3 Cấp thiết
Không có seed mạng chuẩn thì không kiểm chứng được 8.595đ / 18.625đ (metro) và bài hold buýt 6 km; miễn Vành đai 1 cũng cần điểm `RING1`.

## 1.4 Công nghệ
Spring Boot 3.4, JPA, PostgreSQL, Flyway V03 (schema đã có). Seed idempotent trong `DataSeeder`. REST chỉ đọc, yêu cầu đăng nhập.
