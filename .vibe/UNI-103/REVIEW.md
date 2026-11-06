# REVIEW — UNI-103 (round 1 / auto-review)

Skill: `unipass-review` §2–6 + `references/checklist.md`.  
Đã đọc: `.vibe/UNI-103/{SPECS,PLAN,TEST}.md`; `docs/overview/chuong-{1,2,3}-*/bao/uni-103-xac-thuc-danh-tinh.md`; `docs/database/03-passenger-identity-entitlement.md` §4.1–4.2 §7; mã `V28`, `PassengerIdentity*`, `IdentityReview*`, `PhotoStorageService`/`LocalPhotoStorageService`, FE Profile + `/identity/review`; kết quả T1–T15 / U1–U8 trong `TEST.md` (Đạt).

## 1. Verdict

`KHÔNG KHỚP`

Lý do: còn **1 Major (Mã)** mở (thiếu ràng buộc DB «tối đa 1 PENDING / passenger» theo Q6 **a**). Mọi Result T/U đã Đạt; không Blocker xác nhận; CRITICAL Answers Q1–Q12 đã có.

---

## 2. Câu hỏi cho người

Không có câu CRITICAL mới bắt buộc trả lời trước khi UniBot sửa Major F1. Các Answer Q1–Q12 / R1–R4 bước 3 vẫn giữ.

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| — | — | Không | — | — | — | — |

(Ghi chú không chặn verdict: khi duyệt, mã gọi `clearPrimaryForPassenger` + `setPrimary(true)` — `IdentityReviewServiceImpl.java:111-112` — trong khi Q9 **a** chỉ nêu VerificationLevel / VerifiedMethod / VerifiedBy. Cột `IsPrimary` có trong `03` §4.2. Nếu anh/chị muốn **không** đụng IsPrimary lúc approve COUNTER, nói rõ để chỉnh; mặc định giữ hành vi hiện tại.)

---

## 3. Phát hiện

### Blocker (Mã) — UniBot sửa trước

Không có.

### Major (Mã) — UniBot sửa trước

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận | **Mã** | `PassengerIdentityApplicationServiceImpl.java:72-75` + `V28__passenger_identity_review.sql:14-16` (chỉ `IX`, không UNIQUE partial) | SPECS Q6 **a** «1 pending tại một thời điểm»; PLAN §1 Q6 a | Hai `POST /passengers/me/identity` song song cùng passenger: cả hai qua `existsByPassengerIdAndReviewStatus` rồi `save` → hai hàng `PENDING` → staff có thể duyệt hai hồ sơ | Thêm unique partial index `UNIQUE (PassengerId) WHERE ReviewStatus = 'PENDING'` (migration mới; nhật ký ngắn trong `03` §7); giữ check service; bổ sung ca race hoặc unique-violation → 409 nếu cần |

### Minor / khác

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F2 | Minor | Xác nhận | Mã | `frontend/src/components/layout/navConfig.ts:86-92` + `identity/review/page.tsx:15-28` | Q3 **a** / Q8 **a** | Mọi STAFF thấy nav `/identity/review`; thiếu `ENTITLEMENT:REVIEW` mới 403 trên trang | Lọc nav theo permission (giống đề xuất UNI-102) |
| F3 | Minor | Xác nhận | Mã | `PassengerIdentityApplicationServiceImpl.java:129-136` | PLAN §5 mapper | `identity == null` → builder DTO tay (không map entity) | Chấp nhận hoặc `mapper.emptyStatus(level, enough)` |
| F4 | Minor | Xác nhận | Mã | `EntitlementApplyForm.tsx:32` default `verificationUnlocked = true` | Q10 **a** | Dùng form không truyền prop → form mở (fail-open); Profile hiện truyền đúng | Đổi default `false` (fail-closed) |
| F5 | Minor | Xác nhận | Mã | `IdentityReviewServiceImpl.java:171-176` `parseStatus` | PLAN list filter | `reviewStatus` sai → `ErrorCode.UNAUTHORIZED` (403) | Đổi sang mã 400 (input) |
| F6 | Minor | Xác nhận | Mã | `ErrorCode.IDENTITY_TYPE_NOT_ALLOWED` không throw; submit cố định CCCD | Q12 **b** | Dead error code; U7 chỉ assert enum tồn tại | Bỏ mã thừa hoặc validate nếu sau này nhận type từ client |
| F7 | Minor | Xác nhận | Tài liệu | `SPECS.md` §6 cột bước 4 còn `—` / kết luận cũ `CHƯA CHẠY TEST` | TEST.md T1–T15 U1–U8 Đạt | Spec đối chiếu lệch kết quả chạy | `auto-review-docs` cập nhật §6 + overview ch.3 |

---

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Seed demo passenger `EMAIL_OTP` + ảnh mẫu PENDING | — | Fixture/seeder cho demo duyệt | S | Có |
| P2 | Audit khi đọc `IdNumberEnc` | `03` §4.2 «Mỗi lần đọc bản mã hóa ghi tblAuditLog» | Hiện API chỉ trả `last4` — OK; nếu sau này decrypt cho quầy thì thêm `tblSystemLog` / audit | S | Buffer |
| P3 | Passenger tự tải lại ảnh đã nộp | — | GET own photo (ownership) | S | Có |
| P4 | Phân trang `GET /identities` | PLAN list không PageResponse | `PageResponse` khi hàng đợi lớn | S | Buffer |
| P5 | N+1 `list` → `findById` passenger từng dòng | — | Batch load / join fetch tên passenger | S | Có |

---

## 5. Trace nhanh (A) — hành vi chính

| Spec | Mã | Ca | Result |
|---|---|---|---|
| Q1 a cột Review/Photo | `V28`; `PassengerIdentity.java:71-83` | T1 | Đạt |
| Q2 b PhotoStorage | `LocalPhotoStorageService.loadAsResource`; download | T12 | Đạt |
| Q3 a `ENTITLEMENT:REVIEW` | `IdentityReviewController` `@PreAuthorize` | T10 | Đạt |
| Q4 a giữ EMAIL_OTP | `submit` không đổi level | T1 / U1 | Đạt |
| Q5 a + Q7 a + Q12 b CCCD | submit idNumber + JPEG/PNG ≤5MB; type CCCD | T1, T11 / U6, U7 | Đạt |
| Q6 a reject + resubmit | reject / resubmit cùng hash | T6–T8 / U4, U5 | Đạt (race DB = F1) |
| Q8 a Profile + `/identity/review` | `IdentityVerifySection`; review page | T14, T15 | Đạt |
| Q9 a COUNTER_VERIFIED + COUNTER_MANUAL; không hạ EKYC | `approve` `IdentityReviewServiceImpl.java:105-119` | T4, T13 / U2, U3 | Đạt |
| Q10 a FE khóa entitlement | Profile `verificationUnlocked`; BE `assertVerifiedEnough` | T3, T14 | Đạt |
| Mapper | `PassengerIdentityMapper` | U8 | Đạt |

## 6. Nhóm kiểm (tóm tắt)

| Nhóm | Kết quả |
|---|---|
| A Trace | Khớp trừ lỗ hổng concurrent Q6 (F1) |
| B Locked figures | Không đụng fare / DTi / hold |
| C Tiền | N/A |
| D Layered + MapStruct | Đạt; empty-status builder = F3 Minor |
| E Giao dịch / race | **F1 Major** — check-then-act không có UNIQUE partial PENDING |
| F Bảo mật | Auth + ownership `/me`; staff `@PreAuthorize`; response chỉ last4 |
| G Dữ liệu | P0 `tblPassengerIdentity`; V28 + nhật ký `03` §7 Q1 a |
| H Lỗi / log | ErrorCode IDENTITY_*; SystemLog trên submit/approve/reject |
| I Test | T1–T15, U1–U8 Đạt theo `TEST.md` |
| J Gap | P1–P5 đề xuất |

## 7. Hạng mục tổng

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code | Đạt (trừ Minor F2–F6) | layered, MapStruct, PhotoStorage Q2 b |
| Logic khớp spec | Không đạt (F1) | Q6 a một PENDING |
| Ca trong TEST.md | Đạt hết | T1–T15 |
| Unit test | Đạt | U1–U8 |

**Kết luận ngắn:** Luồng ảnh → duyệt → `COUNTER_VERIFIED` / `COUNTER_MANUAL`, FE khóa entitlement, và test đã Đạt; **chưa** `KHỚP SPEC` vì thiếu unique partial 1 PENDING/passenger (F1 Major). UniBot sửa F1 rồi chạy lại test trước `approve 4`.

---

## Cập nhật docs

Skill: `auto-review-docs` (sau UniBot sửa Major F1 + Minor F4). SPECS §6 → `KHỚP SPEC` (T1–T15 / U1–U8 Đạt; F1 đã sửa; không Blocker/Major mở).

| # | Loại / nguồn | File cập nhật | Ghi chú |
|---|---|---|---|
| F1 | Major Mã → đã sửa | `docs/overview/chuong-1-co-so/bao/uni-103-xac-thuc-danh-tinh.md` | Thêm V29 unique partial PENDING (Q6 a) |
| F1 | Major Mã → đã sửa | `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-103-xac-thuc-danh-tinh.md` | Nghiệp vụ + CSDL: V29 / UX PENDING; ghi F4 fail-closed |
| F1 | Major Mã → đã sửa | `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-103-xac-thuc-danh-tinh.md` | V28+V29; trace T/U Đạt; Kết đoạn KHỚP SPEC |
| F1 | Major Mã → đã sửa | `docs/database/03-passenger-identity-entitlement.md` §4.2 | Bổ sung dòng ràng buộc UX PENDING (nhật ký §7 đã có từ UniBot) |
| F4 | Minor Mã → đã sửa | overview ch.2 / ch.3 + SPECS §6 | Ghi `EntitlementApplyForm` default `verificationUnlocked=false` |
| F7 | Tài liệu | `.vibe/UNI-103/SPECS.md` §6 | Cột bước 4 Đạt; kết luận `KHỚP SPEC`; F1/F4 Đã sửa; P3 unique PENDING gỡ khỏi đề xuất (đã làm) |
| — | API | `docs/api/do.md` (+ openapi) | Không đổi endpoint sau F1; giữ export Identity đã check=ok |
| F2, F3, F5, F6 | Minor mở | — | Chỉ ghi trong SPECS §6.2; không sửa mã (auto-review-docs) |
