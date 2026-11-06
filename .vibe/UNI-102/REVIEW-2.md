# REVIEW-2 — UNI-102

Đã đọc (ngữ cảnh sạch, không tin round 1): `.vibe/UNI-102/SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md` (kèm `Cập nhật docs`); `docs/overview/chuong-{1,2,3}-*/bao/uni-102-cap-nhat-mien-giam.md`; `PassengerEntitlementApplicationServiceImpl`, `PassengerEntitlementRepository.existsActiveApproved`, `EntitlementReviewServiceImpl`, `PassengerEntitlementController`, `ErrorCode.ENTITLEMENT_ACTIVE_EXISTS`; scenario/unit test; `docs/api/do.md` + `openapi.json`.

## Tổng điểm: `2/3`

Điểm tham khảo — **không chặn** `approve 4`. Không còn Blocker / Major / CRITICAL mở.

| # | Tiêu chí | Kết quả | Bằng chứng (`path:line`) |
|---|---|---|---|
| 1 | Mọi Blocker / Major của `REVIEW.md` đã sửa trên mã/docs hoặc có trả lời người | **Đạt** | `REVIEW.md:19-24`: không Blocker; Major **F1** trạng thái Đã sửa; human **R1 a** (`SPECS.md:78`, `SPECS.md:124`). Mã: `PassengerEntitlementApplicationServiceImpl.java:115-118` + `PassengerEntitlementRepository.java:38-54` → `ENTITLEMENT_ACTIVE_EXISTS` (`ErrorCode.java:142`); ca `TEST.md:21` T13 / `EntitlementApplicationUnitTest.java:190-205` U8. Minor F2/F3 còn mở — không thuộc tiêu chí này |
| 2 | Mọi câu behavior `SPECS.md` truy được mã và hàng `TEST.md` Result Đạt | **Đạt** | Trace Answers Q1–Q12 + R1 a trong `SPECS.md:96-106` → mã/ca; `TEST.md:9-21` T1–T13 **Đạt**; overview `chuong-3…uni-102…:36-50` U1–U8 Đạt. R1 a: submit chặn 409 (`…ApplicationServiceImpl.java:115-118`) + T13/U8 |
| 3 | `docs/overview/`, `SPECS.md` §6 và `docs/api/` khớp mã hiện tại | **Chưa đạt** | Overview + §6 khớp R1 a / F1 / T13 (`chuong-1…:15`; `chuong-2…:18`; `chuong-3…:18,49,71`; `SPECS.md:94-115`). **`docs/api/` lệch mã:** `openapi.json` / `do.md` **không** có `/passengers/me/entitlements`, `/entitlements`, approve/reject (chỉ profile DOB cũ — `do.md:204-212`); annotation controller đã có (`PassengerEntitlementController.java:55-65`). Nguyên nhân đã ghi: export `JAVA_HOME` (`REVIEW.md:63`) — **thông tin**, không chặn approve 4; cần chạy lại `unipass docs` trước khi đóng tài liệu API |

## Phát hiện mới (round 1 bỏ sót)

| # | Loại | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| N1 | Tài liệu | Minor | Xác nhận | `TEST.md:40-41`; `.vibe/UNI-102/scenario-last-run.log:175-186` | Q12 a; R1 a | Bảng Unit-test run / log vẫn **17/17** (10 scenario + 7 unit) trong khi mã đã có T13 + U8 (11 + 8) | Cập nhật hàng Result lệnh chạy + log sau khi re-run; không đổi expected |
| N2 | Mã (test) | Minor | Xác nhận | `EntitlementApplicationUnitTest.java:144-157` | U4 / U5 | U4 chỉ `plusMonths(12)`; U5 chỉ assert HTTP 400 của ErrorCode — không gọi review service | Giữ T5/T7 làm oracle thật; tùy chọn siết U4/U5 gọi `approve`/`reject` mock (không chặn) |

Không có Blocker / Major / CRITICAL mới. F2 (N+1 list), F3 (nav không lọc `ENTITLEMENT:REVIEW`) của round 1 vẫn Minor mở. P1–P5 round 1 giữ mức `Đề xuất`.

### Trace nhanh (đối chiếu độc lập)

| Spec / Answer | Mã | Ca TEST.md |
|---|---|---|
| Q1 a catalog RequiresEvidence | `listEvidenceRequiredTypes` (SPECS §6) | T1 — Đạt |
| Q6 b EKYC/COUNTER | `assertVerifiedEnough` | T2 / U1 — Đạt |
| Q5 a + Q10 a nộp 1 ảnh | `submitApplication` | T3 / T4 / U3 / U6 — Đạt |
| Q3 b evidence table | V27 + entity + download | T9 — Đạt |
| Q7 c + Q8 b duyệt/từ chối | `EntitlementReviewServiceImpl` + `@PreAuthorize` | T5–T8 / T10 / U4* / U5* — Đạt |
| Q9 a không đổi công thức | không đụng fare; `hasValidPriorityEntitlement` | T6 — Đạt |
| Q4 a / Q11 a FE | `EntitlementApplyForm`; `/entitlements/review` | T11 / T12 — Đạt |
| R1 a chặn APPROVED hiệu lực | `existsActiveApproved` + 409 | T13 / U8 — Đạt |

\*U4/U5 = oracle mỏng (N2); hành vi nghiệp vụ đã có T5/T7.

## Câu hỏi cho người

Không có. R1 **a** đã trả lời; CRITICAL Q3/Q6/Q7/Q8/Q9 đã có Answer trong `SPECS.md` §4.

### Việc còn mở (không chặn approve 4)

| Mục | Mức | Ghi chú |
|---|---|---|
| `docs/api/` export | Informational / tiêu chí 3 Chưa đạt | Chạy lại export khi có `JAVA_HOME` |
| F2 N+1 list review | Minor | Batch / JOIN FETCH |
| F3 nav mọi staff | Minor | Lọc theo `ENTITLEMENT:REVIEW` |
| N1 bảng run TEST.md | Minor | Đồng bộ 19 test sau re-run |
| N2 U4/U5 oracle mỏng | Minor | Tùy chọn siết unit |
