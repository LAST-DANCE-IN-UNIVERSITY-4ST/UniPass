Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo (Tuấn Anh/anhnt9 sửa hộ theo yêu cầu, ghi ở `docs/report/00-phan-cong.md`)
Mã Jira: UNI-80
Nguồn tham chiếu: `.vibe/UNI-80/SPECS.md` Q1, Q8; `.vibe/UNI-80/TEST.md` T10–T16; `docs/database/07-afc-events-rides.md`

# Chương 3 — Lọc lịch sử chuyến đi của hành khách

## 3.1. Kiến trúc

Không đổi bảng `tblRide`. Thêm bộ lọc tuỳ chọn cho `GET /rides/mine`. `RideHistoryFilter` (record trong `domain/ride`) chuyển bộ lọc xuống `RideJdbcRepository`; repository không phụ thuộc DTO.

## 3.2. Cài đặt

| Tham số | Ý nghĩa |
|---|---|
| `from`, `to` | Chuyến lên xe trong khoảng này (ISO có múi giờ). `from` sau `to` trả 400 `INVALID_KEY` |
| `mode` | `METRO` giữ chuyến metro; `BUS` giữ các loại còn lại (cùng cách đọc `ModeId` như `RideHistoryMapper`) |
| `q` | 2–100 ký tự sau khi cắt khoảng trắng; ngắn hơn hoặc dài hơn trả 400; toàn khoảng trắng coi như không lọc. So khớp `ILIKE` với mã tuyến, tên tuyến, tên điểm lên, tên điểm xuống. `%`, `_` và `\` được thoát nên chỉ khớp chính chúng |

`totalElements`, `totalPages` và trang trả về dùng chung một bộ lọc. Truy vấn văn bản dùng câu con (`RouteId in (...)`, `OriginStopId in (...)`) nên không có cột nào bị trùng tên. Thứ tự: `BoardedAt` giảm dần, rồi `RideId` giảm dần.

## 3.3. Chạy thử nghiệm

`RideHistoryFilterScenarioTest` (10 ca) chạy trên PostgreSQL thật:

| Ca | Nội dung | Kết quả |
|---|---|---|
| T10 | Khoảng ngày ngược → 400 | Đạt |
| T11 | `mode=METRO` giữ 2 trong 5 chuyến, `BUS` giữ 3; tổng theo bộ lọc | Đạt |
| T12 | Một ngày `+07:00`: 2 chuyến (kể cả 23:59) vào, 3 chuyến ngoài ra | Đạt |
| T13 | Tìm theo từng trong 4 trường, hai kiểu chữ | Đạt |
| T14 | `%%`, `__` không khớp mọi dòng; 1 ký tự và 101 ký tự → 400; toàn khoảng trắng = không lọc | Đạt |
| T15 | Chuyến đang mở (chưa quẹt xuống) vẫn trả về | Đạt |
| T16 | Chuyến của người khác không lộ | Đạt |

Phía giao diện, `rideFilter.test.ts` và Playwright `trips-filters.spec.ts` kiểm bộ lọc gửi đúng `q` và `mode`.

## 3.4. Việc còn mở từ rà soát

Các ca T10–T16 đạt. `auto-review` ghi các việc Minor chưa sửa: `ModeId = 2` là số cứng cho Metro, `BUS` là mọi `ModeId` khác nên thêm mode thứ ba (xe du lịch) sẽ lọc sai mà không báo (F7); nhánh 400 (`from` sau `to`, độ dài `q`) mới ghi `log.warn`, chưa ghi `tblSystemLog` (F9); `RideJdbcRepository` import `RouteUsage` từ `dto`, chưa rõ có từ trước UNI-80 hay không (F8, nghi ngờ). Chưa có ca cho ký tự `\` trong `q`.

