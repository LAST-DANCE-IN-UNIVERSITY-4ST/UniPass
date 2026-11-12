# UNI-81 — SESSION

> Key đổi từ UNI-80 sang UNI-81 ngày 2026-11-12 (UNI-80 đã thuộc task khác trên develop).

- Jira: UNI-81
- Title: Implement chức năng notification cho hệ thống
- Session: 2026-11-11
- Status: ui-review
- Updated: 2026-11-11

## Task

Kiên (owner) yêu cầu implement notification. Quyết định của người dùng trong cuộc trao đổi bước 0 (2026-11-11):

- UNI-81 đưa vào phạm vi **P1**, owner Kiên (lời người dùng: "UNI-81 có đưa vào phạm vi P1, Kien owner").
- Phương án B: Postgres làm nguồn sự thật, Redis pub/sub đẩy tín hiệu, web nhận qua SSE.
- Kênh làm thật: `IN_APP` và `EMAIL`. `PUSH`, `SMS`, `WEBHOOK` là "designed, not built".
- Đồng ý dùng Redis (container và thư viện Spring Data Redis).
- Đồng ý cập nhật `00-danh-gia-va-pham-vi.md`, `SPECS.md`, `DELIVERY.md`.
- Báo Tuấn Anh vì thêm container `redis` vào `docker-compose.yml` (người dùng báo, agent không nhắn ai).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-11 | 0 | opened | Gate file tạo, mode auto. Nhánh feat/UNI-81, working tree sạch |
| 2026-11-11 | 1 | analyze | Đọc docs/database/09, 11, 00, srs-09, 03-giao-dien-module, code hiện có. SPECS.md viết xong, có 16 câu hỏi |
| 2026-11-11 | 1 | awaiting-1 | Chờ Answer và `approve 1` |
| 2026-11-11 | 1 | answers | Q1–Q16 đã có Answer. Q6 đổi sang B theo lời sau của người dùng |
| 2026-11-11 | 1→2 | approve 1 | Người dùng gửi `approve 1`. Gate: step 2, approvedThrough 1 |
| 2026-11-11 | 2 | plan | Đọc mã hiện có (service bù trừ, ví, vé, tap, frontend). PLAN.md và TEST.md bản nháp. Thêm Q17–Q20 vào SPECS.md (mã×kênh, RIDE_CHARGED, kết quả duyệt, TICKET_ACTIVATED) |
| 2026-11-11 | 2 | awaiting-2 | Dừng vì câu hỏi mới. Chờ Answer Q17–Q20 và `approve 2` |
| 2026-11-11 | 2→3 | approve 2 | Người dùng gửi "duyệt approve 2". Q17–Q20 ghi là "duyệt" (đề xuất R). Auto-advance: approvedThrough 2, bắt đầu bước 3 |
| 2026-11-11 | 3 | implement | Backend: V35, entity, repository, service, calculator, controller, mapper, Redis, SSE, 6 điểm gắn publisher. `mvnw compile` thành công (không chạy test) |
| 2026-11-11 | 3 | redis-pin | Image `redis:8.8.3-alpine` (tag đẩy 2026-10-26, hơn hai tuần so với 2026-11-11), tra Docker Hub API công khai |
| 2026-11-11 | 3a | ui-review | Frontend: chuông, hộp thư, cài đặt, i18n vi/en. `npx tsc --noEmit` sạch lỗi. `"ui": "pending"`. Chờ `approve ui` |
| 2026-11-11 | 3a | ui change | Người dùng chưa duyệt UI: (1) phải tải lại trang mới thấy badge, (2) "Nên có cho xem chi tiết thông báo", (3) lưu cài đặt báo lỗi (cảnh báo antd tĩnh), (4) chưa rõ ý "text bị đổi hết sang xanh". Sửa 1–3, thêm Q21, T22, T23. Mục 4 làm rõ: giờ yên tĩnh chỉ hiện khi bật email |
| 2026-11-11 | 3a | ui change | Mục 4: khối giờ yên tĩnh chỉ hiện, bắt buộc và lưu khi công tắc email bật; tắt email thì lưu giờ yên tĩnh rỗng. `npx tsc --noEmit` sạch lỗi. Chờ `approve ui` |
| 2026-11-11 | 3a | scope | Người dùng bổ sung các sự kiện: hồ sơ gửi cho nhân viên và hành khách, bước kỳ bù trừ (tính, tính lại, trình duyệt, ký, từ chối, xác nhận và từ chối sao kê), mua vé, hủy vé, nạp ví thất bại; viết lại nội dung chi tiết; làm lại giao diện. Ghi ở SPECS Q22 đến Q32 |
| 2026-11-11 | 3a | git | `git stash push -u`, `git pull origin develop` (đến 23c2033), `git stash pop` có xung đột ở 9 file, đã giải quyết giữ cả hai phía. V35 đổi thành V37 (develop dùng V33 đến V36), thêm KEYS vào `scripts/init-env.mjs`, gắn WALLET_TOPUP vào luồng ZaloPay. Stash vẫn còn ở `stash@{0}` |
| 2026-11-11 | 3a | key-conflict | `.vibe/UNI-80` đã thuộc task của anhnt9 (giao diện màn Tuấn Anh). `PLAN.md` và `SESSION.md` của task đó bị ghi nhầm khi pop, đã khôi phục từ develop bằng `git checkout HEAD`. Dừng chờ key đúng |
| 2026-11-12 | 3a | rekey | Người dùng chốt UNI-81. Dựng `.vibe/UNI-81/`, đổi gate, đổi chú thích `UNI-80` thành `UNI-81` ở 54 file mới và các dòng đã thêm của 21 file có sẵn (số `UNI-80` của task kia trong file có sẵn không đổi) |
| 2026-11-12 | 3a | ui-approved | Người dùng gửi "appove ui" (lỗi gõ của `approve ui`, đọc là `approve ui`); `"ui": "approved"` |
| 2026-11-12 | 3 | checks | `check-i18n` đạt (1513 khóa); `check-design-tokens` không báo file nào của task (500 chỗ thuộc màn cũ); ESLint theo cấu hình có sẵn lỗi thiếu plugin `react-hooks`, chạy lại trên file của task với cấu hình tạm bỏ rule đó: không có cảnh báo; `npx tsc --noEmit` và `mvnw compile` đạt |
| 2026-11-12 | 3 | review | Rà soát tĩnh, cập nhật SPECS mục 6 (`CHƯA CHẠY TEST`). Dừng chờ `approve 3` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Thiết kế bảng thông báo | docs/database/09-dispute-notification-report.md §4.4–4.6 | Ba bảng đã thiết kế. `tblNotification` partition theo `BusinessDate`, khóa ghép. Index ghi theo `CreatedAt` nhưng bảng không có cột này |
| Phạm vi | docs/database/00-danh-gia-va-pham-vi.md §3 | Không có bảng thông báo trong P0. Không có mức "P1" nào được định nghĩa |
| Mâu thuẫn phạm vi | docs/specs/shared/srs-09-khieu-nai.md UP-DSP-01; docs/specs/kien/man-hinh-ky-duyet-sao-ke.md dòng 46; docs/specs/architecture/01-tong-quan.md dòng 28 | Cả ba ghi thông báo ngoài đợt này hoặc không gửi thư |
| Outbox | docs/database/11-system-audit.md §4.2 | `tblOutboxMessage` có thiết kế riêng, nằm ngoài P0 (00 §3 bảng "Nền") |
| Tham số | docs/database/11-system-audit.md dòng 147 | `NOTIFICATION_RETENTION_DAYS` = 90 |
| Giao diện module | docs/specs/architecture/03-giao-dien-module.md | Module gọi nhau bằng hàm in-process qua interface ở tầng service |
| Mã hiện có | server/.../security/MailOtpSender, TopUpReceiptMailer; frontend AppHeader (nút chuông chưa có chức năng) | Đã có đường gửi email. Nút chuông là giữ chỗ |
| Redis | Spring Data Redis, Redis image | Chưa tìm tài liệu chính thức. Làm ở bước 2 khi ghim phiên bản |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Redis (container) và Spring Data Redis (`spring-boot-starter-data-redis`) | tool + library | https://docs.spring.io/spring-boot/reference/data/nosql.html#data.nosql.redis và https://redis.io/docs/ | Có, 2026-11-11 ("Chọn B", "2 đúng") | Đã duyệt. Phiên bản ghim ở bước 2. Chưa ghi vào bảng "Approved" của docs/agent/orchestrator.md, làm ở bước 2 |

## approve 4 (2026-11-12)

Người dùng viết "approve 4" sau khi auto-review và auto-review-docs xong. Vòng auto-review-round2 được bỏ theo yêu cầu của người dùng. REVIEW F1–F7 và 6 câu hỏi CRITICAL vẫn mở (REVIEW.md, SPECS.md §6.1). approvedThrough nâng lên 4, sang bước 5.
