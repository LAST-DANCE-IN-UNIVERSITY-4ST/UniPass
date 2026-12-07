# Session: UNI-97

| Field | Value |
|---|---|
| Jira key | UNI-97 |
| Title | UniPass Guard: AI chống gian lận (chấm điểm rủi ro quẹt thẻ, registry model, Train/Retrain, duyệt cảnh báo, màn AI Ops) |
| Opened | 2026-11-30 |
| Status | step 3 (implement) |
| Mode | auto |
| Requested by | Tuấn Anh (human) |
| Done means | Q1 (a): chấm điểm bằng model, registry có version, Train và Retrain, shadow, thăng cấp có người duyệt khác, duyệt cảnh báo của nhân viên, màn AI Ops, dữ liệu mô phỏng, kiến trúc chuẩn production |

## Lifecycle

| When | Step | Action |
|---|---|---|
| 2026-11-30 | 0 | Open task UNI-97. `.cursor/agent-gate.json` đang giữ UNI-96 (step 4, approvedThrough 4, mode manual) nên ghi đè bằng UNI-97 (UNI-96 đã merge PR #107, `git log` a9f8623) |
| 2026-11-30 | 1 | Viết `SPECS.md` (Question table Q1–Q26). Chờ Answer và `approve 1` |
| 2026-11-30 | 1 | Nhận Answer một phần của Q1–Q26. Đọc đề xuất ngoài người dùng dán, phản biện ở hướng dẫn mục 12, thêm Q27–Q31 (SPECS 4.6) và G11–G13. Vẫn chờ Answer đầy đủ và `approve 1` |
| 2026-12-01 | 1 | Người dùng gửi ảnh Điều 6 Thông tư 38/2024 (`image.png`): buýt 60/50 trong và 70/60 ngoài khu đông dân cư. Sửa nhận định sai (Điều 7 không phải buýt), cập nhật hướng dẫn mục 9.3, 12.8, thêm Q32. 8 ô Answer vẫn là yêu cầu đề xuất (Q7, Q8, Q9, Q12, Q15, Q16, Q24, Q31). Chưa `approve 1` |
| 2026-12-01 | 1 | Q32 = 70 (người dùng ghi "70 m/h", hiểu 70 km/h). Ghi đề xuất cho Q5/Q6/Q7/Q8/Q9/Q12/Q15/Q16/Q19/Q24/Q31 vào SPECS mục 4.7 (không phải Answer) để người dùng chọn. Chưa `approve 1` |
| 2026-12-01 | 1 | Người dùng: "oke đồng ý hết đề xuất ... approve 1". Chép đề xuất mục 4.7 vào ô Answer Q6, Q7, Q8, Q9, Q12, Q15, Q16, Q19, Q24, Q31, Q32. 32 câu đã có Answer. SPECS Status APPROVED |
| 2026-12-01 | 2 | auto-advance: covered by approve 1 (`approvedThrough` 0 sang 1, step 2) |
| 2026-12-01 | 2 | Đọc code để lập `PLAN.md` (migration V51 kế tiếp, `AiModelRegistry` entity chỉ đọc, `FraudAlertController` chỉ GET, FastAPI chỉ router recommendation, FE `features/fraud`). Phát hiện 4 chỗ spec im lặng, thêm Q33 đến Q36 (SPECS 4.8). Chưa viết `PLAN.md`. `awaitingApproval: true` |
| 2026-12-01 | 2 | `git fetch origin develop` (không merge). develop có UNI-91 và UNI-98 của Kiên: màn `/ai-models`, kho model dạng tệp, quyền `AI:READ` và `AI:MANAGE` (V51). Gộp không xung đột. Thêm Q37 đến Q39 (SPECS 4.9), G18; đổi V51 thành V52 trong Q33 |
| 2026-12-01 | 2 | Người dùng đã merge develop (e0b0fc9). Ghi Q37 (b), Q38 (a), Q39 (a) theo lời người dùng, Kiên đã đồng ý. Q33 đến Q36 vẫn trống, chờ xác nhận rõ |
| 2026-12-01 | 2 | Q33 đến Q36 đồng ý theo đề xuất; Q33 thêm seed tài khoản `fmc.ai-trainer`, `fmc.ai-approver`. Viết `PLAN.md` (V52, 11 mục) và `TEST.md` (T1–T28, U1–U19, S1–S6). Thêm Q40 đến Q42 (SPECS 4.10: quyền theo tổ chức, ma trận trạng thái, ngưỡng `DUPLICATE_TAP`). `awaitingApproval: true` chờ Q40 đến Q42 |
| 2026-12-01 | 2 | Người dùng: "Q40 a, Q41 a, Q42 a". Ghi vào SPECS 4.10. Mọi câu Q1–Q42 đã có Answer |
| 2026-12-01 | 3 | auto-advance: covered by approve 1 (step 2 sang 3, `approvedThrough` 1 sang 2). Bắt đầu viết mã theo `PLAN.md` |
| 2026-12-01 | 3 | Backend xong và biên dịch được (`mvnw -o compile`): migration V52, cấu hình `AiGuardProperties`, entity, repository, calculator, feature builder, scoring service, review service, model service, mô phỏng, hai controller, `StaffSeeder` (+2 tài khoản), luật `DUPLICATE_TAP` thay luật 60 giây. FastAPI xong và qua `py_compile`: 6 module domain, 4 application, router, schema. Chưa chạy kiểm thử (bước 3 cấm) |
| 2026-12-01 | 3 | Còn lại ở bước 3: frontend (`/fraud-alerts` nâng cấp, `/ai-models` thêm AI Guard, i18n, nav, tài khoản demo), tài liệu quy tắc đổi lược đồ |
| 2026-12-02 | 3 | `approve ui` của người dùng. `ui` = approved. Chạy `eslint` trên file đổi (0 lỗi), `check-i18n` OK (2620 khóa), `check-design-tokens` không báo file nào của UNI-97 (473 vi phạm cũ ở màn khác, ngoài phạm vi). `npm run lint` toàn cục lỗi cấu hình sẵn có (thiếu plugin react-hooks), không thuộc UNI-97 |
| 2026-12-02 | 4 | auto-advance: UniBot auto mode (`approve 1` đã cho chế độ tự chạy bước 2 đến 4), `approvedThrough` 2 sang 3, step 4. Bắt đầu kiểm thử |
| 2026-12-04 | 3 | Người vận hành: "sửa luôn ở UNI 97", chọn hướng (a) và mã 409. Merge `origin/feat/baod/fix-comment` (chưa commit). Sửa gate/express/BuyTicketFlow, thêm `FreeRideNotice`, backend chặn `createOrder` khi có `FREE`. Ghi Q75 đến Q80 (SPECS 4.11). `tsc` sạch, vitest vé 18 test qua, `mvnw compile` và `test-compile` qua. Scenario test chưa chạy (cần Postgres) |
| 2026-12-04 | 1 | Người vận hành đề xuất tách model và cảnh báo theo phương tiện và nhà vận hành. Ghi Q53 đến Q67 (SPECS 4.13) từ các bảng người vận hành dán; sửa hai chỗ không khớp tài liệu (loại cảnh báo `VELOCITY`, tên `REGULATOR` là Sở GTVT). `approve 1` |
| 2026-12-04 | 2 | Lập kế hoạch lát tách theo phương tiện (PLAN §13, TEST bổ sung T29 đến T44, U20 đến U24, U15b, S7 đến S9). Đối chiếu code, phát hiện spec im lặng: thêm Q68 đến Q73 (nhãn theo phương tiện, trường của cảnh báo do luật, tên mã model, nơi lưu k, quyền `REGULATOR` và tổ chức hai tài khoản AI, biên cửa sổ luật cấp thẻ). `.cursor/agent-gate.json` đang ghi step 4, `approvedThrough` 3 của đợt trước: **không sửa**, chờ `approve 2` mới. Chờ Answer Q68 đến Q73 |
| 2026-12-04 | 2 | Người vận hành: Q72 (a) `REGULATOR` xem và duyệt (bỏ ví dụ khóa thẻ vì Q21 a); Q68 đến Q71, Q73, Q74 theo gợi ý; Q72 (b) giữ `FMC-007`, `FMC-008` ở `FMC`, không sửa `StaffSeeder`, sửa chữ ở Q64. Mọi Answer mục 4.13 đã đầy. Thêm D24, D25 vào PLAN §13.11. Chờ người vận hành rà `PLAN.md` mục 13, `TEST.md` và `approve 2` |
| 2026-12-07 | 0 | Người vận hành xin thêm FK `tblRoute.ModeId` → `tblTransportMode` (chọn Jira key UNI-97, chỉ `tblRoute`). **Trạng thái cổng trước đó** (để khôi phục): `step 4, approvedThrough 3, awaitingApproval false, mode auto, ui approved`. Đặt lại `step 1, approvedThrough 0, awaitingApproval true` cho lát này |
| 2026-12-07 | 1 | Ghi SPECS 4.14, Q92 đến Q96 (Q92 người vận hành trả lời, Q93 đến Q95 có nguồn, Q96 chờ người vận hành chạy truy vấn). Đối chiếu: thiết kế `02` §5 dòng 246 đã có quan hệ; V03 bỏ sót; 9 file test chèn `tblRoute`, 5 file dùng `ModeId` biến, chưa truy hết giá trị (xem mục 5 Gap G-FK1). Chưa `approve 1` |
| 2026-12-07 | 1 | `approve 1` nhận được; Q96 đã có kết quả (0 dòng lệch). G-FK1 đã truy xong: mọi test và seeder dùng ModeId 1 hoặc 2 |
| 2026-12-07 | 2 | Ghi PLAN §14 và TEST (T-FK1 đến T-FK6). `auto-advance: covered by approve 1` (approvedThrough 1 sang 2, step 3) |
| 2026-12-07 | 3 | Tạo `V55__route_mode_fk.sql` (FK_tblRoute_Mode ON DELETE RESTRICT + IX_tblRoute_Mode). Rà tĩnh: không đổi entity, không sửa V03, FK có index (rule backend). Không có câu hỏi CRITICAL mới. `auto-advance: covered by approve 1` (approvedThrough 2 sang 3, step 4) |
| 2026-12-07 | 4 | Thêm 4 test vào `SchemaMigrationTest` (31/31 qua) và đổi phiên bản Flyway "54" sang "55"; 15 lớp scenario có chèn `tblRoute` 265/265 qua. Review chuỗi: `auto-review` KHỚP SPEC lát §4.14 (F1 sửa test `uni97TFk3`, F3 sửa chủ bảng thành Tuấn Anh), `auto-review-docs` ghi SPECS 6.5, overview, nhật ký `02` §7, `auto-review-round2` 3/3. Chờ `approve 4` |

## Source search

| Topic | Where read | Outcome |
|---|---|---|
| Đề xuất AI và ví dụ tính | `docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md`, `de-xuat-ai-unipass-guard.md` | Là **đề xuất**, không phải quyết định. Mọi ô `[Q#]`, `[U#]` còn mở |
| Thiết kế DB domain AI | `docs/database/10-ai.md` §1 đến §4.3 | Quy tắc AI không nằm trên đường tiền; cột `tblAiModelRegistry`, `tblFraudAlert` |
| P0 | `docs/database/00-danh-gia-va-pham-vi.md` dòng 48 | `tblAiModelRegistry` vào P0 ngày 02/11/2026 theo UNI-37, **chỉ một dòng cho model gợi ý vé** |
| SRS cảnh báo gian lận | `docs/specs/bao/srs-10b-canh-bao-gian-lan.md` §1.4, §3, §5.2 | UP-AI-01, UP-AI-03. **Isolation Forest và kho mô hình nằm ngoài phạm vi**. Chưa có ngưỡng số |
| Quyết định trước | `.vibe/UNI-58/SPECS.md` Q7 (d), `.vibe/UNI-100/SPECS.md` Q1 (a) | Ngưỡng 60 giây là giá trị demo của UNI-100, không có căn cứ ngoài |
| Code hiện có | `FraudTravelAlertServiceImpl`, `FraudAlertController`, `AiModelRegistry`, `api/app/main.py`, `RecommendationScoringClient` | Xem SPECS §1.2 |
| Nguồn ngoài (tra 26/11/2026) | Tạp chí Công nghiệp Mỏ số 4/2024; JICA HAIDEP; Microsoft Entra ID Protection | 80 km/h có nguồn. Tốc độ buýt, Thông tư 38/2024, điểm 0,75: **không có nguồn**. Xem file hướng dẫn mục 9 |
| Nguồn của D9 (hai ngưỡng) | scikit-learn 1.6 `classification_threshold` và ví dụ `plot_cost_sensitive_learning`; Fraud Detection Handbook (ULB) chương Precision top-k và Summary; bibliography | Hai nửa của D9 có nguồn, không có nguồn nào nêu tên "hai ngưỡng". Tìm ra lỗi D9b (chọn và đo ngưỡng trên cùng tập kiểm). Chi tiết: hướng dẫn mục 12.5.1. Hai bài Dal Pozzolo chưa mở |
| Trang chi tiết phiên bản model (02/12/2026) | docs.aws.amazon.com/sagemaker/latest/dg/model-registry-details.html; mlflow.org/docs/latest/ml/model-registry/ và /workflow/; docs.cloud.google.com/vertex-ai/docs/model-registry/introduction và /versioning | SageMaker (Studio Classic): tab Activity, Model quality, Explainability, Bias, Inference recommender, Load test, Inference specification, Information; Studio: Training, Evaluate, Audit, Deploy. MLflow: version, aliases, tags, description, source run, creation timestamp, signature. Vertex AI: version ID, alias, status, description, labels, evaluate/deploy/batch. Các trang **không** nêu đầy đủ nhãn từng trường của trang chi tiết; trang UniPass lấy các nhóm Tổng quan, Hiệu năng, Dữ liệu và đặc trưng, Điều kiện thăng cấp, Lịch sử cho gần các registry này, **không tuyên bố giống từng chữ**. Lịch sử chỉ dựa trên 4 mốc thời gian trong `tblAiModelRegistry` (không có bảng sự kiện). |
| Mã HTTP cho lỗi quyền (04/12/2026) | MDN `409 Conflict` (trích RFC 9110 §15.5.10), RFC 9110 §15.5.21 (422) qua kết quả tìm kiếm; `.claude/rules/unipass-backend.md` bảng lỗi | 409: xung đột trạng thái hiện tại. 422: sai ngữ nghĩa. Quy ước repo dùng 422 cho lỗi quy tắc quyền; người vận hành chọn 409 (Q76). Chưa đối chiếu trực tiếp văn bản RFC |
| Miễn vé cho người cao tuổi, khuyết tật, người có công, hộ nghèo (04/12/2026) | Báo Đầu tư, VnBusiness (cấp thẻ miễn phí), Nhà đầu tư (hạn thẻ), repo `03` §4.5 | Là **thẻ**, không phải vé mua (mức C, báo chí). Hạn thẻ mâu thuẫn giữa các nguồn nên không dùng (Q47). Văn bản gốc chưa lấy được (403) |

## References

| Name | Kind | URL / path | Asked user | Decision |
|---|---|---|---|---|
| `scikit-learn==1.6.0`, `numpy==2.2.1`, `joblib==1.4.2` | library | `api/pyproject.toml` | Không (đã có trong repo từ UNI-37) | Đã có. Dùng được nếu Q17 xác nhận |
| `shap` | library | https://github.com/shap/shap | Có (Q17) | **Chưa duyệt.** Không dùng cho tới khi có Answer |
