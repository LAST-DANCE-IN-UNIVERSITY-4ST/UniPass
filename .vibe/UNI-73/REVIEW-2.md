# REVIEW UNI-73 (vòng 2, auto-review-round2)

## 1. Tổng điểm: 0/3

Điểm chỉ để tham khảo, không chặn `approve 4`. Không có Blocker mới. Không có Major mới. Hai tiêu chí đầu chưa đạt chỉ vì các ca có CSDL T1-T34 chưa chạy (máy không có Postgres). Tiêu chí 3 chưa đạt vì `docs/api/` chưa tạo lại và còn vài chỗ tên cũ.

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker, Major của `REVIEW.md` đã sửa hoặc có câu trả lời của người | Chưa đạt | F1, F2 đã sửa; R1-R5 có trả lời (`SPECS.md:102-106`). F3 (Major) còn mở: `TEST.md:11-44` toàn "Chưa chạy". Thiếu duy nhất là CSDL, không có lỗi mã nào còn lại |
| 2 | Mỗi câu hành vi của `SPECS.md` có mã và dòng `TEST.md` đã chạy đạt | Chưa đạt | Mã có cho B1-B22 (`SPECS.md:124-134`). Unit 51/51 đạt (`TEST.md:70-73`). T1-T34 chưa chạy (`TEST.md:74`, `SPECS.md:140-143`) nên không ghi Đạt |
| 3 | `docs/overview/`, mục 6 `SPECS.md`, `docs/api/` khớp mã | Chưa đạt | `docs/api/` không có `decision-evidence`, `settlement-tasks`, `CONCURRENT_UPDATE` (grep 0 kết quả); trang UNI-68 còn `SXD` (mục 4) |

## 2. Kiểm lại các sửa sau vòng 1 (đọc mã)

| Phát hiện | Kết luận | Chỗ xem |
|---|---|---|
| F2 (giao dịch từng sao kê) | Đã sửa đúng. Lấy danh sách id trong một giao dịch, rồi mỗi sao kê một `transactionTemplate.execute`, bắt `RuntimeException` ghi log rồi bỏ qua; sao kê đã trả lời bị bỏ qua vì kiểm lại `DRAFT` | `OperatorStatementServiceImpl.java:266-306` |
| R4 / Q16 (409) | Đã sửa. `ObjectOptimisticLockingFailureException` map sang `CONCURRENT_UPDATE` (409) | `GlobalExceptionHandler.java:34-38`, `ErrorCode.java:123` |
| F4 (chữ thường) | Đã sửa. Lưu `getContentType().toLowerCase()`, khớp validator | `EvidenceFileStore.java:58`, `EvidenceValidator.java:43` |
| F1 (`demoStaffEmails.ts`) | Đã sửa theo `overview ... chuong-3 ... uni-73:37`; trong mã không còn `sxd.` ở `frontend/src/features/auth` (grep không thấy) |
| Mốc hạn Q13 | Mã dùng `CalculatedAt` + 5 ngày (`OperatorStatementServiceImpl.java:261-263`), khớp Q13 |
| Phạm vi | Không thấy đụng DTi, mạng lưới, ví, vé |

## 3. Phát hiện mới của vòng 2

Không có Blocker, không có Major mới.

| # | Mức | Loại | Vị trí | Tình huống | Cách sửa |
|---|---|---|---|---|---|
| N1 | Minor | Tài liệu | `docs/overview/chuong-1-co-so/kien/uni-68-trinh-duyet-va-duyet.md:40` | Ghi "Sở Giao thông Vận tải (`SXD`)": tên mới nhưng mã cũ, mã nay là `SGTVT`. Hai chỗ chương 2 (`.../chuong-2-.../kien/uni-68-...md:51,170`) và chương 3 (`:68,82,90,102-109`) còn `SXD` (chương 3 là kết quả lịch sử, cần chú thích) | Đổi `SXD` thành `SGTVT`; thêm chú thích lịch sử ở chương 3. Đây là F10 vòng 1 vẫn chưa sửa |
| N2 | Minor | Tài liệu | `docs/report/01-mo-dau.md:31` | Còn "Sở Xây dựng" cho cấp 2. Bảo giữ bút, không tự sửa | Ghi `DELIVERY.md` để Bảo đổi |
| N3 | Minor | Mã | `frontend/src/app/(dashboard)/profile/page.tsx:271` | Chữ "Quy trình duyệt 2 cấp Sở Xây dựng & HPTC". Q1 loại chân trang khỏi phạm vi, nhưng dòng này là mô tả quy trình, không phải tên đơn vị công bố; `vi.json:256` cũng vậy ("sau đó Sở Xây dựng") | Hỏi người; nếu đổi cần thêm vào `PLAN.md` |
| N4 | Minor | Tài liệu | `docs/specs/kien/00-module-chia.md:146` | Dòng Q58/Q59 vẫn liệt kê mã `SXD` (là ghi chép lịch sử UNI-13) mà không nói đã đổi | Thêm ghi chú "đổi thành `SGTVT` ngày 04/11/2026 (Q102)" |
| N5 | Minor | Tài liệu | `SPECS.md:152-160` so với `REVIEW.md` | F5-F9, F11-F13 vẫn "Chưa sửa", đều Minor, không chặn | Ghi `DELIVERY.md` mục tồn đọng |

## 4. Docs

- `docs/api/`: chưa tạo lại (cần server chạy). Phải chạy `scripts/unipass.sh docs` đến `check=ok` ở máy có Postgres rồi stage `docs/api/`.
- Ba trang overview UNI-73 và `man-hinh-ky-duyet-sao-ke.md` có mặt. Mục 6 `SPECS.md` trung thực (`KHÔNG KHỚP`, 51/51 unit, T1-T34 chưa chạy).
- Nhật ký đổi thiết kế đã ghi ở `docs/database/08-revenue-clearing.md:572`.

## 5. Câu hỏi cho người

Không có CRITICAL chưa trả lời. Một câu thường (không chặn): N3, có đổi hai chuỗi giao diện "Sở Xây dựng" ở `profile/page.tsx:271` và `vi.json:256` không?

## 6. Để chuyển lên 3/3

1. Chạy T1-T34 (`scripts/unipass.sh test`, Postgres, hai biến `STATEMENT_AUTO_CONFIRM_*`), điền Result thật, không đổi giá trị mong đợi.
2. Chạy `scripts/unipass.sh docs`, stage `docs/api/`.
3. Sửa N1, N4; ghi N2, N5 vào `DELIVERY.md`.
