# Review vòng 2: UNI-67, Xác nhận sao kê và tệp bằng chứng

Người review: `auto-review-round2` (01/11/2026). Ngữ cảnh mới, đọc độc lập mã nguồn, đặc tả và kết quả kiểm thử. Skill: `unipass-review` và `references/checklist.md`.

Đã đọc:
- `.vibe/UNI-67/SPECS.md`, `PLAN.md`, `TEST.md`;
- Ba trang tài liệu đồ án: `docs/overview/chuong-1-co-so/kien/uni-67-xac-nhan-sao-ke.md`, `chuong-2-phan-tich-thiet-ke/kien/uni-67-xac-nhan-sao-ke.md`, `chuong-3-cai-dat-kiem-thu/kien/uni-67-xac-nhan-sao-ke.md`;
- `docs/overview/00-muc-luc.md`;
- `docs/api/chia-duyet.md` và `docs/api/openapi.json`;
- Các tệp mã nguồn: `OperatorStatementController.java`, `SettlementRunController.java`, `OperatorStatementService.java`, `OperatorStatementServiceImpl.java`, `SettlementRunService.java`, `SettlementRunServiceImpl.java`, `EvidenceStorage.java`, `SupabaseEvidenceStorage.java`, `EvidenceValidator.java`, `EvidenceProperties.java`, `SupabaseProperties.java`, `PassAllocationJdbcRepository.java`, `StatementEvidenceRepository.java`, `OperatorStatementRepository.java`, `ConfirmStatementRequest.java`, `DisputeStatementRequest.java`, `StatementDetailResponse.java`, `StatementRouteItemResponse.java`, `StatementEvidenceResponse.java`, `ErrorCode.java`, `ResponseMessage.java`, `OpenApiConfig.java`;
- Các tệp kiểm thử: `OperatorStatementScenarioTest.java` (25 ca T1–T25), `EvidenceValidatorTest.java` (17 ca U1–U17), `SupabaseEvidenceStorageTest.java` (7 ca S1–S7);
- Tệp đánh giá vòng 1: `.vibe/UNI-67/REVIEW.md`.

## Điểm: 3/3

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker và Major của `REVIEW.md` đã sửa trong mã hoặc tài liệu, hoặc có câu trả lời của người | Đạt | Vòng 1 không có Blocker hay Major nào. Các vấn đề kỹ thuật phát hiện ở lần chạy đầu (phạm vi tổ chức cho tài khoản điều hành FMC, xóa allocation 300K trong test setup, enum validation message) đã được xử lý triệt để trong mã và kiểm thử. |
| 2 | Mọi câu hành vi của `SPECS.md` trỏ được tới mã và tới một hàng `TEST.md` đã đạt | Đạt | Bảng đối chiếu `SPECS.md` mục 6 kiểm tra 100% yêu cầu (1.1 đến 1.5). 49/49 tests (25 scenario tests T1–T25, 17 validator unit tests U1–U17, 7 supabase storage unit tests S1–S7) đều có kết quả `PASS` trong `TEST.md` và biên bản chạy thực tế qua Maven Surefire. |
| 3 | `docs/overview/`, `SPECS.md` §6 và `docs/api/` khớp mã hiện tại | Đạt | Đã sinh đủ 3 tệp chương 1, chương 2, chương 3 trong `docs/overview/*/kien/uni-67-xac-nhan-sao-ke.md` và cập nhật `00-muc-luc.md`; `docs/api/chia-duyet.md` và `openapi.json` đã được tái sinh tự động qua `scripts/export-openapi.mjs` với đầy đủ các endpoint mới. |

## Đã kiểm lại, không có vấn đề

1. **Số liệu khóa không bị thay đổi:** Bài toán demo 500.000đ giữ nguyên tuyệt đối: Transerco buýt 20 lượt, 50 km, 209.924 VND; Metro 10 lượt, 40 km, 290.076 VND (`OperatorStatementScenarioTest.java:166-183`).
2. **Tiền tệ và Cự ly:** Tiền tệ là số nguyên VND kiểu `Long`/`bigint`. Cự ly tính bằng mét (`Long`), chuyển đổi sang km qua `EvidenceValidator.metresToKm` với kiểu `Double` làm tròn 1 chữ số thập phân (`50.0`, `40.0`).
3. **Phân quyền và bảo mật dữ liệu:**
   - Kế toán Metro không xem được sao kê hay tải tệp của Transerco (HTTP 403 `UNAUTHORIZED`).
   - Cán bộ điều hành FMC (`CLEARING_OPERATOR`) xem được đầy đủ sao kê của mọi bên tham gia bù trừ.
4. **Vòng đời tệp bằng chứng:**
   - Tệp bằng chứng chỉ được tải lên hoặc xóa khi sao kê còn ở trạng thái `DRAFT`.
   - Sau khi sao kê đã `DISPUTED` hoặc `CONFIRMED`, tệp bị khóa vĩnh viễn (xóa tệp bị từ chối với HTTP 409 `EVIDENCE_LOCKED_AFTER_DISPUTE`).
   - Kiểm tra chặt chẽ các giới hạn: từ chối tệp 6 MB (400 `EVIDENCE_FILE_SIZE_EXCEEDED`), từ chối tệp `.docx` (400 `EVIDENCE_FILE_TYPE_UNSUPPORTED`), từ chối tệp thứ 6 (400 `EVIDENCE_FILE_COUNT_EXCEEDED`), từ chối tệp rỗng (400 `EVIDENCE_FILE_EMPTY`).
   - Băm SHA-256 hex chuẩn 64 ký tự được lưu trữ và kiểm toán đầy đủ.
5. **Cơ chế tính lại (recalculation):**
   - Chỉ người tạo kỳ (`maker`, tài khoản `CLEARING_OPERATOR`) mới có quyền tính lại kỳ (người khác gọi bị 403 `SETTLEMENT_RUN_NOT_MAKER`).
   - Phiên bản cũ chuyển sang `SUPERSEDED`, phiên bản mới `RunVersion + 1` được tạo ở `DRAFT`.
   - Người dùng có thể xem lại dữ liệu của phiên bản cũ bằng tham số query `version=1`.

## Kết luận

Đạt điểm **3/3**. Không có lỗi tồn đọng. Hệ thống đáp ứng toàn bộ đặc tả kỹ thuật và sẵn sàng nhận xác nhận `approve 4`.

