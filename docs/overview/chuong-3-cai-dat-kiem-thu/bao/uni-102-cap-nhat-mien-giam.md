Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-102
Nguồn tham chiếu: `.vibe/UNI-102/TEST.md`, `PLAN.md`, `SPECS.md` R1 **a**, `.vibe/UNI-102/REVIEW.md`

# Chương 3 — Cài đặt và thử nghiệm: Cập nhật miễn giảm / ưu tiên (UNI-102)

## 3.1 Kiến trúc

BE: `PassengerEntitlementController`, `EntitlementReviewController`, application/review services, `EvidenceStorage` (@Primary in-memory trong scenario). FE: form profile + `/entitlements/review`.

## 3.2 Server API

| Method | Path | Ghi chú |
|---|---|---|
| GET | `/entitlement-types` | Chỉ RequiresEvidence |
| GET/POST | `/passengers/me/entitlements` | Lịch sử / nộp multipart; 409 nếu PENDING trùng hoặc APPROVED còn hiệu lực (R1 **a**, `ENTITLEMENT_ACTIVE_EXISTS`) |
| GET | `/entitlements` | Hàng đợi PENDING |
| GET | `/entitlements/{id}` | Chi tiết |
| GET | `/entitlements/{id}/evidence/{evidenceId}/download` | Tải ảnh |
| POST | `/entitlements/{id}/approve` | `ENTITLEMENT:REVIEW` |
| POST | `/entitlements/{id}/reject` | Bắt buộc RejectReason |

## 3.3 Client UI

`/profile` — select đối tượng, cascade SV, upload ảnh. `/entitlements/review` — duyệt/từ chối. i18n `entitlement.*`. `approve ui` 2026-11-05.

## 3.4 Test cases

Lệnh BE: `cd server && .\mvnw.cmd -B "-Dtest=EntitlementApplicationScenarioTest,EntitlementApplicationUnitTest" test` (Postgres Docker `POSTGRES_PORT=5434`).

FE: `cd frontend && npm run test -- tests/components/entitlement`.

| Id | Mô tả | Result |
|---|---|---|
| T1 | Catalog chỉ RequiresEvidence | Đạt |
| T2 | EMAIL_OTP bị chặn nộp | Đạt |
| T3 | COUNTER_VERIFIED nộp PENDING + evidence | Đạt |
| T4 | Thiếu file → lỗi | Đạt |
| T5 | Approve STUDENT ValidTo = today+12m | Đạt |
| T6 | hasValidPriorityEntitlement = true | Đạt |
| T7 | Reject + reason | Đạt |
| T8 | Reject không reason → 400 | Đạt |
| T9 | Download evidence | Đạt |
| T10 | Passenger approve → 403 | Đạt |
| T11 | Form catalog + cascade | Đạt |
| T12 | Review panel PENDING | Đạt |
| T13 | APPROVED còn hiệu lực → 409 ENTITLEMENT_ACTIVE_EXISTS (R1 a) | Đạt |
| U1–U8 | Unit behaviors | Đạt (8/8) |

`npm run build` (frontend): OK 2026-11-05.

### Đối chiếu spec

Kết luận: `KHÔNG KHỚP` — F1 Đã sửa theo R1 **a**; T1–T13 / U1–U8 Đạt; chờ `auto-review-round2` trước khi ghi `KHỚP SPEC`. Xem `.vibe/UNI-102/REVIEW.md`.

| Spec | Ca | Kết quả |
|---|---|---|
| Q1 a | T1 | Đạt |
| Q6 b | T2 / U1 | Đạt |
| Q5 a, Q10 a | T3 / U6 | Đạt |
| Q10 a empty | T4 / U3 | Đạt |
| Q8 b, Q7 c, Q9 a | T5 / U4 | Đạt |
| Q9 a PRIORITY | T6 | Đạt |
| Q8 b reject | T7 / U5 | Đạt |
| Q8 reason | T8 | Đạt |
| Q3 b evidence | T9 | Đạt |
| Q7 RBAC | T10 | Đạt |
| Q4 a / Q11 a UI | T11 / T12 | Đạt |
| R1 a chặn nộp khi APPROVED hiệu lực | T13 / U8 | Đạt |

## 3.5 Giao diện kết quả

Passenger thấy form đối tượng trên hồ sơ; staff thấy hàng đợi PENDING và nút duyệt/từ chối. Nộp lại cùng type khi còn APPROVED hiệu lực bị API từ chối 409 (R1 **a**).

**Kết đoạn.** T1–T13 và U1–U8 Đạt; F1/R1 a đã đóng; UI đã `approve ui`; trạng thái dán giữ Chưa khớp spec đến sau REVIEW-2 / `approve 4`.
