# Đánh giá kỹ thuật (Auto-Review Round 1) — UNI-67: Xác nhận sao kê và tệp bằng chứng

Trạng thái: `KHỚP SPEC`
Thời điểm đánh giá: 2026-11-01 02:49:00

## 1. Tổng quan đối chiếu đặc tả

- **Nhiệm vụ:** UNI-67: Xác nhận sao kê và tệp bằng chứng (Phân hệ Chia & Duyệt / Kiên).
- **Yêu cầu kỹ thuật đã chốt:**
  - UP-IAM-11: Kế toán tổ chức chỉ xem, tải chứng từ và xác nhận/từ chối sao kê của tổ chức mình (`OWN_ORGANIZATION`).
  - UP-CLR-19: Xem sao kê chi tiết kèm sản lượng lượt đi và km theo tuyến. Bài 500k: Buýt 20 lượt, 50 km (209.924đ); Metro 10 lượt, 40 km (290.076đ).
  - UP-CLR-13, 14: Xác nhận (`CONFIRM`) hoặc từ chối (`DISPUTE`) kèm lý do (tối đa 500 ký tự). Có sao kê bị từ chối thì kỳ dừng ở `CALCULATED`.
  - UP-CLR-14, 20: Tính lại kỳ quyết toán: `RunVersion + 1`, bộ cũ chuyển sang `SUPERSEDED`, xem lại được các version cũ qua `version=1`.
  - UP-CLR-29: Quản lý tệp bằng chứng qua giao diện `EvidenceStorage` và triển khai `SupabaseEvidenceStorage` kết nối Supabase Storage REST API (trong test dùng test bean `InMemoryEvidenceStorage` không tạo tệp trên đĩa). Kiểm tra dung lượng (<= 5 MB), định dạng (PDF/PNG/JPG), số lượng (<= 5 tệp), băm SHA-256. Đóng băng tệp sau khi đã gửi ý kiến đối soát.
  - Chuẩn hóa code conventions: Áp dụng nghiêm ngặt `@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)` và `@RequiredArgsConstructor`, không viết thừa từ khóa `private`/`final` trên các trường, cấu hình qua `@ConfigurationProperties` records (`EvidenceProperties`, `SupabaseProperties`), không dùng `@Value` với hardcoded fallback.

## 2. Kiểm tra các nhóm tiêu chí

| Nhóm | Tiêu chí | Kết quả đánh giá | Căn cứ |
|---|---|---|---|
| A. Trace spec | Toàn bộ câu đặc tả có mã nguồn và test case tương ứng | ĐẠT | 25 test cases T1–T25, 17 unit test cases U1–U17 và 7 Supabase storage unit tests S1–S7 đều ánh xạ 1-1 với B1–B32. |
| B. Nghiệp vụ đã chốt | Giữ nguyên các số liệu đã khóa, không tính lại công thức ngoài phạm vi | ĐẠT | Bài 500k giữ nguyên 209.924 VND buýt (20 lượt, 50 km) và 290.076 VND metro (10 lượt, 40 km). |
| C. Tiền tệ & Cự ly | Tiền dùng `long` VND, cự ly `int`/`long` mét, quy đổi ra km đúng 1 chữ số thập phân | ĐẠT | `totalDistanceM` (mét), `totalDistanceKm` (Double qua `EvidenceValidator.metresToKm`), tiền là số nguyên VND. |
| D. Kiến trúc Layered | Tuân thủ Dependency Rule phân tầng của dự án | ĐẠT | Controller -> Service -> Calculator (`EvidenceValidator` không I/O) -> Storage (`SupabaseEvidenceStorage`) -> Repository. |
| E. Giao dịch & Toàn vẹn | `@Transactional` bọc các thao tác thay đổi dữ liệu, trigger DB bảo vệ | ĐẠT | Toàn bộ cập nhật sao kê, tính lại, lưu bằng chứng đều chạy trong transaction. Trigger V20 bảo vệ trạng thái `SUPERSEDED`. |
| F. Bảo mật & RBAC | Kiểm tra phân quyền và phạm vi dữ liệu tổ chức | ĐẠT | Kế toán Metro bị chặn 403 khi truy cập sao kê hoặc tệp của Transerco. Cán bộ FMC xem được toàn bộ. |
| G. Quản lý tệp | Kiểm tra loại tệp, dung lượng, số tệp, SHA-256, Supabase Storage API | ĐẠT | Chặn tệp 6 MB (400), chặn `.docx` (400), chặn tệp thứ 6 (400), chặn tệp rỗng (400). Tính SHA-256 chuẩn. Gọi đúng Supabase Storage REST endpoints. |
| H. Lỗi và Phản hồi | Đúng mã HTTP và mã lỗi nghiệp vụ | ĐẠT | Trả về `ApiResponse<T>` với `ErrorCode` chuẩn (`STATEMENT_DISPUTE_REASON_REQUIRED`, `EVIDENCE_FILE_SIZE_EXCEEDED`,...). |
| I. Kiểm thử | Tất cả các ca kiểm thử đạt kết quả kỳ vọng | ĐẠT | 49/49 tests PASS (25 scenario tests + 17 validator unit tests + 7 supabase storage unit tests). |

## 3. Danh sách phát hiện (Findings)

- Không có lỗi Blocker.
- Không có lỗi Major.
- Cập nhật và chuẩn hóa convention (01/11/2026):
  1. Đã xóa bỏ hoàn toàn `DiskEvidenceStorage.java` và thư mục `server/data/`.
  2. `SupabaseEvidenceStorage.java` đã áp dụng chuẩn `@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)` và `@RequiredArgsConstructor`, bỏ fallback đĩa.
  3. `OperatorStatementServiceImpl.java` đã chuẩn hóa `@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)`, bỏ các từ khóa `final` thừa trên field, chuyển các trường cấu hình `@Value` sang `@ConfigurationProperties` record `EvidenceProperties`.
  4. Đã bổ sung `FakeHttpClient` cho unit test `SupabaseEvidenceStorageTest` để tránh phụ thuộc Mockito Attach API trong sandbox Windows.

## 4. Kết luận

**Kết luận: `KHỚP SPEC`**. Mã nguồn hoàn toàn tuân thủ đặc tả nghiệp vụ, kiến trúc hệ thống và vượt qua toàn bộ 49 ca kiểm thử kịch bản và đơn vị.

