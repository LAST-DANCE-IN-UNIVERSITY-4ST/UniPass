# Spec: UNI-103 — Xác thực danh tính hành khách (ảnh → duyệt → COUNTER_VERIFIED)

Status: `APPROVED` (`approve 1` 2026-11-06; Answers Q1–Q12)
Database: `docs/database/03-passenger-identity-entitlement.md`; P0 `docs/database/00-danh-gia-va-pham-vi.md` §3; RBAC `docs/database/01-iam-rbac.md`; vận hành `docs/database/can-cu-qd-3316.md` §5.3
P0: **có** — `tblPassenger`, `tblPassengerIdentity` nằm trong P0 Hành khách (`00` §3)
SRS: `docs/specs/bao/srs-03-hanh-khach.md` (UP-PAX-01 giấy tờ; chưa mô tả luồng upload ảnh COUNTER)
Owner: Bảo (Đo)
Overview đã đọc: `docs/overview/chuong-{1,2,3}-*/bao/uni-102-cap-nhat-mien-giam.md` — **chưa** có trang UNI-103
Phụ thuộc: UNI-102 Q6 **b** — API entitlement chặn nộp trừ khi `VerificationLevel ∈ {EKYC_ID, COUNTER_VERIFIED}`

## 1. Behavior (chỉ câu đã có nguồn — phần còn lại = Answer)

1.1 **Mức xác thực** (`03` §4.1): `VerificationLevel` ∈ `NONE`, `EMAIL_OTP`, `PHONE_OTP`, `EKYC_ID`, `COUNTER_VERIFIED`. Đăng ký app tạo `EMAIL_OTP` (srs-01 UP-IAM-18).

1.2 **Ngưỡng đăng ký ưu tiên/miễn phí** (`03` §4.1 bảng hành động; UNI-102 Q6 **b**): tối thiểu `EKYC_ID` hoặc `COUNTER_VERIFIED`. Code hiện tại: `PassengerEntitlementApplicationServiceImpl.assertVerifiedEnough`.

1.3 **COUNTER_VERIFIED** (`03` §4.1): «nhân viên đối chiếu giấy tờ». **Không** phải eKYC chip.

1.4 **Giấy tờ định danh** (`03` §4.2): `tblPassengerIdentity` — `IdentityType` ∈ CCCD/CMND/PASSPORT/BIRTH_CERT/OTHER; `IdNumberHash`/`IdNumberEnc`/`IdNumberLast4` **NN**; `VerifiedAt`/`VerifiedMethod`/`VerifiedBy` nullable; `VerifiedMethod` ∈ `EKYC_CHIP_NFC`, `COUNTER_MANUAL`. Migration `V05` đã tạo bảng; **chưa** có JPA entity / API identity.

1.5 **Vận hành** (`can-cu-qd-3316.md` §5.3): sau xác thực CCCD, nếu thuộc ưu tiên/miễn phí thì nộp giấy tờ đăng ký đối tượng.

1.6 **IAM entitlement review** (`01` ma trận; UNI-102 Q7 **c**): `ENTITLEMENT:REVIEW` gán SUPPORT_AGENT + SYS_ADMIN (seed V27). Ma trận `01` **không** có permission `IDENTITY:REVIEW`.

1.7 **UNI-102 UI** (Q11 **a**): form entitlement nhúng `/profile`; màn duyệt entitlement `/entitlements/review`. Human UNI-103: section xác thực identity **trong Profile**; form miễn giảm **disabled** đến khi identity được staff/admin duyệt (Answer Q8 / Q10).

1.8 **Phạm vi ticket (human, binding — copy Answer):** luồng đơn giản passenger upload ảnh giấy tờ → staff/admin review → gán `COUNTER_VERIFIED` trên `tblPassenger`. Chỉ sau `COUNTER_VERIFIED` mới được upload minh chứng miễn giảm. Map `VerifiedMethod = COUNTER_MANUAL`. **Không** invent `EKYC_ID` / không làm NFC eKYC. Người duyệt: staff **và** admin (cần chốt quyền — Q3).

1.9 **Hiện trạng code:** gate entitlement đã chặn EMAIL_OTP; Profile có `EntitlementApplyForm` + DOB; `EvidenceStorage`/`EvidenceFileStore` (JPEG/PNG ≤5 MB, UNI-102 Q10 **a**); `PhotoStorageService` (physical card); **không** có hàng đợi / API duyệt identity.

## 2. Out of scope (trừ khi Answer bắt buộc)

- Full eKYC chip NFC (`EKYC_CHIP_NFC` / gán `EKYC_ID`) — human: ngoài scope; không invent `EKYC_ID`.
- Đổi công thức giá / hold-release / DTi; đổi logic duyệt entitlement UNI-102 (trừ disable FE + giữ assertVerifiedEnough).
- Job DOB `FREE_ELDERLY` / `FREE_CHILD_UNDER6` (chỉ hưởng lợi gián tiếp khi đã COUNTER_VERIFIED — `03` §6.1).
- `tblGuardianLink`, `tblPassengerConsent`.
- Native app; chỉ web `frontend/`.

## 3. Data

| Nguồn                                  | Đọc / ghi                                                                      | P0 / ghi chú                                             |
| -------------------------------------- | ------------------------------------------------------------------------------ | -------------------------------------------------------- |
| `tblPassenger.VerificationLevel`       | Đọc trước upload; ghi `COUNTER_VERIFIED` khi duyệt                             | P0                                                       |
| `tblPassengerIdentity`                 | Có thể ghi khi nộp/duyệt — *cột Id NN**; chưa có chỗ lưu ảnh trong schema §4.2 | P0 bảng; ảnh = Answer Q1/Q2                              |
| Object storage                         | File ảnh giấy tờ                                                               | `EvidenceStorage` hoặc `PhotoStorageService` — Answer Q2 |
| `tblStaff` / `tblUserAccount`          | `VerifiedBy` trên identity (docs: FK UserAccount)                              | P0 IAM                                                   |
| `tblPassengerEntitlement` / evidence   | Không đổi schema; FE disable + BE đã chặn                                      | UNI-102                                                  |
| Bảng/cột mới cho pending + storage key | **Không** có trong `03` §4.2                                                   | Answer Q1 — schema change nếu cần                        |

## 4. Questions

| Id  | Docs checked                                             | Question                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | Answer                                                                                                                                                    |
| --- | -------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Q1  | `03` §4.2; V05; human «upload ảnh»                       | **CRITICAL — Mô hình dữ liệu hồ sơ chờ duyệt.** `tblPassengerIdentity` **không** có `StorageKey`/`ApprovalStatus`; `IdNumberHash`/`Enc`/`Last4` **NOT NULL**. Chọn: **(a)** Tái dùng `tblPassengerIdentity`: passenger nộp kèm **số giấy tờ** + `IdentityType` + 1 ảnh; thêm cột nullable (vd. `PhotoStorageKey`, `PhotoSha256`, `ReviewStatus` PENDING/APPROVED/REJECTED, `RejectReason`) — **mở rộng schema** ghi nhật ký `03`. Verified* chỉ set khi duyệt; lúc duyệt set `COUNTER_VERIFIED` + `VerifiedMethod=COUNTER_MANUAL`. **(b)** Bảng mới P0 (nêu tên, cột) cho hàng đợi ảnh; khi duyệt mới ghi `tblPassengerIdentity` + nâng VerificationLevel. **(c)** Chỉ lưu path trên `tblPassenger` (cột mới) + không tạo identity đến khi staff nhập số giấy tờ lúc duyệt. **(d)** Khác — mô tả. | a                                                                                                                                                         |
| Q2  | `EvidenceStorage`; UNI-102 Q3/Q10; `PhotoStorageService` | **CRITICAL — Lưu file ảnh giấy tờ.** Chọn: **(a)** Tái dùng `EvidenceStorage` + `EvidenceFileStore` (prefix key riêng, vd. `identity/…`) như minh chứng entitlement. **(b)** Tái dùng `PhotoStorageService` / `PHYSICAL_CARD_UPLOAD_DIR`. **(c)** Khác.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           | a — human 06/11/2026: «cho cccd lưu trên supabase luôn cho đồng bộ với ảnh minh chứng» (PhotoStorageService → EvidenceStorage, key `photos/…`)                                                                                                                                                         |
| Q3  | `01` ma trận; UNI-102 Q7 **c**; human «staff AND admin»  | **CRITICAL — Ai được duyệt identity.** Docs không có `IDENTITY:REVIEW`. Chọn: **(a)** **Tái dùng** `ENTITLEMENT:REVIEW` (SUPPORT_AGENT + SYS_ADMIN như UNI-102 Q7 **c**) cho cả duyệt identity. **(b)** Thêm permission mới `IDENTITY:REVIEW`, gán SUPPORT_AGENT + SYS_ADMIN (seed riêng; không gộp với entitlement). **(c)** Chỉ SYS_ADMIN. **(d)** Khác (nêu RoleCode / PermissionCode).                                                                                                                                                                                                                                                                                                                                                                                                        | a                                                                                                                                                         |
| Q4  | `03` §4.1 VerificationLevel enum                         | **Trạng thái chờ duyệt trên passenger.** Enum **không** có PENDING. Chọn: **(a)** Giữ `EMAIL_OTP`/`PHONE_OTP` đến khi duyệt; trạng thái pending chỉ trên bản ghi identity/hàng đợi (Q1). **(b)** Thêm giá trị VerificationLevel mới (nêu mã, vd. `COUNTER_PENDING`) — **đổi CK** + enum. **(c)** Khác.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            | a                                                                                                                                                         |
| Q5  | `03` §4.2 IdentityType; human «ảnh»                      | **Form passenger nộp gì ngoài ảnh.** Chọn: **(a)** Ảnh + `IdentityType` + số giấy tờ (để hash/enc/last4). **(b)** Chỉ ảnh (staff nhập số giấy tờ khi duyệt — buộc Q1 c hoặc staff update). **(c)** Ảnh + IdentityType, không nhập số (placeholder hash demo — **không khuyến nghị**, lệch NN + chống trùng). **(d)** Khác.                                                                                                                                                                                                                                                                                                                                                                                                                                                                        | a                                                                                                                                                         |
| Q6  | `03` §4.2; UNI-102 Q8                                    | **Từ chối / nộp lại.** Chọn: **(a)** Duyệt và từ chối; bắt buộc `RejectReason` khi từ chối; passenger được nộp lại sau REJECTED (1 pending tại một thời điểm). **(b)** Chỉ duyệt trong UNI-103; từ chối ngoài scope. **(c)** Khác.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                | a                                                                                                                                                         |
| Q7  | UNI-102 Q10 **a**; `EvidenceFileStore`                   | **Luật ảnh.** Chọn: **(a)** Giống UNI-102: đúng 1 ảnh/lần nộp; `image/jpeg`|`image/png`; max 5 MB. **(b)** Khác (nêu số ảnh / MIME / size).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | a                                                                                                                                                         |
| Q8  | Profile; human «trong Profile»; nav UNI-102              | **Route duyệt staff** (Profile passenger + disable entitlement = binding human — không hỏi lại). Chọn: **(a)** Route mới `/identity/review` (hoặc `/admin/identity-review`), nav chỉ hiện khi có quyền Q3. **(b)** Cùng trang `/entitlements/review` thêm tab Identity. **(c)** Khác — nêu path.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  | Profile: section xác thực trong passenger Profile; form miễn giảm disabled đến khi staff/admin duyệt identity (human). Route staff: a                     |
| Q9  | `03` §4.1–4.2; human COUNTER_MANUAL                      | **Khi APPROVE.** Xác nhận: **(a)** Set `tblPassenger.VerificationLevel = COUNTER_VERIFIED`; trên identity set `VerifiedAt=now`, `VerifiedMethod=COUNTER_MANUAL`, `VerifiedBy=userAccountId` reviewer; **không** ghi `EKYC_ID`. Nếu passenger đã `EKYC_ID` thì không hạ level. **(b)** Khác.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | a — human: gán COUNTER_VERIFIED; map COUNTER_MANUAL; không invent EKYC_ID                                                                                 |
| Q10 | UNI-102 form; human «disabled»                           | **Form miễn giảm trên Profile.** Chọn: **(a)** FE disable/`EntitlementApplyForm` ẩn hoặc khóa + message đến khi `VerificationLevel ∈ {EKYC_ID, COUNTER_VERIFIED}` (BE vẫn `assertVerifiedEnough`). Passenger đã đủ ngưỡng: ẩn/bỏ qua block upload identity (hoặc chỉ hiện trạng thái đã xác thực). **(b)** Chỉ dựa BE (form vẫn hiện, submit lỗi). **(c)** Khác.                                                                                                                                                                                                                                                                                                                                                                                                                                  | a — human: «Until staff/admin approves identity, keep the entitlement/concession form disabled»; chỉ sau COUNTER_VERIFIED mới upload minh chứng miễn giảm |
| Q11 | `unipass-unit-test`; UNI-102 Q12                         | **Kiểm thử.** Chọn: **(a)** Spring scenario + unit; FE Vitest component (mock API); không Playwright. **(b)** Thêm Playwright. **(c)** Chỉ thủ công `approve ui` + BE tests.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      | a                                                                                                                                                         |
| Q12 | Human «simple photo»                                     | **Loại giấy tờ mặc định demo.** Chọn: **(a)** Cho chọn đủ `IdentityType` §4.2. **(b)** Demo chỉ `CCCD` (cố định hoặc mặc định). **(c)** Khác.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | b                                                                                                                                                         |

## 5. References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Next.js + Ant Design + Tailwind + Zustand | Approved stack | `orchestrator.md` | No | approved |
| Spring Boot 3.4 layered | Approved stack | `orchestrator.md` | No | approved |
| `EvidenceStorage` / `EvidenceFileStore` | existing | UNI-102; clearing | Q2 | **rejected Q2 b** — không dùng cho identity photo |
| `PhotoStorageService` / `PHYSICAL_CARD_UPLOAD_DIR` | existing | UNI-32 physical card | Q2 | **approved Q2 b** |
| Permission `IDENTITY:REVIEW` | new? | `01` im lặng | Q3 | **rejected Q3 a** — tái dùng `ENTITLEMENT:REVIEW` (SUPPORT_AGENT + SYS_ADMIN) |
| Schema mở rộng identity photo | schema | `03` §4.2 + Q1 **a** | Q1 | **approved Q1 a** — cột `PhotoStorageKey`, `PhotoSha256`, `ReviewStatus`, `RejectReason` trên `tblPassengerIdentity`; nhật ký `03` |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q1 a cột Review/Photo | `V28__passenger_identity_review.sql`; `PassengerIdentity` | T1 | Đạt (đọc mã) | Đạt |
| Q2 b PhotoStorage | `LocalPhotoStorageService.loadAsResource`; IdentityReview download | T12 | Đạt (đọc mã) | Đạt |
| Q3 a ENTITLEMENT:REVIEW | `IdentityReviewController` `@PreAuthorize` | T10 | Đạt (đọc mã) | Đạt |
| Q4 a giữ EMAIL_OTP đến duyệt | `PassengerIdentityApplicationServiceImpl.submit` không đổi level | T1 / U1 | Đạt (đọc mã) | Đạt |
| Q5 a + Q7 a + Q12 b CCCD | submit idNumber + 1 JPEG/PNG ≤5MB; type cố định CCCD | T1, T11 / U6, U7 | Đạt (đọc mã) | Đạt |
| Q6 a reject + resubmit + 1 PENDING | reject/resubmit; `existsBy…PENDING` + `V29` unique partial | T6–T8 / U4, U5 | Đạt (đọc mã; race DB = F1) | Đạt (F1 đã sửa V29) |
| Q8 a Profile + `/identity/review` | `IdentityVerifySection`; `identity/review/page` | T14, T15 | Đạt (UI `approve ui`) | Đạt |
| Q9 a COUNTER_VERIFIED + COUNTER_MANUAL; không hạ EKYC | `IdentityReviewServiceImpl.approve` | T4, T13 / U2, U3 | Đạt (đọc mã) | Đạt |
| Q10 a FE khóa entitlement | `EntitlementApplyForm` default `verificationUnlocked=false`; BE `assertVerifiedEnough` | T3, T14 | Đạt (đọc mã + UI) | Đạt (F4 default fail-closed) |
| Mapper | `PassengerIdentityMapper` | U8 | Đạt (đọc mã) | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt (layered + MapStruct; FE i18n; PhotoStorage Q2 b) | Đạt (trừ Minor mở F2–F3, F5–F6) |
| Logic | Đạt (CRITICAL Q1/Q2/Q3/Q9 đã Answer; không Blocker) | Đạt (F1 Major đã sửa; không Blocker/Major mở) |
| Ca trong TEST.md | Chưa chạy | Đạt (T1–T15) |
| Unit test | Chưa chạy | Đạt (U1–U8) |

Ghi chú: `approve ui` 2026-11-06. T/U Đạt theo `TEST.md`. Major F1 (unique partial PENDING) sửa bằng `V29` + nhật ký `03` §7. Minor F4: `EntitlementApplyForm` default `verificationUnlocked=false`. `docs/api/do.md` Identity đã export (check=ok). Không Blocker; CRITICAL R1–R4 đã Answer.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Schema mở rộng identity | Q1 a | V28 | Giữ cột Review/Photo trên `tblPassengerIdentity`? | **a** (đã Answer) |
| R2 | CRITICAL | Lưu ảnh | Q2 b | `PhotoStorageService` | Dùng PhotoStorage / PHYSICAL_CARD_UPLOAD_DIR? | **b** (đã Answer) |
| R3 | CRITICAL | Ai duyệt | Q3 a | `@PreAuthorize ENTITLEMENT:REVIEW` | Tái dùng ENTITLEMENT:REVIEW? | **a** (đã Answer) |
| R4 | CRITICAL | Sau approve | Q9 a | `approve` set COUNTER_VERIFIED + COUNTER_MANUAL | Không invent EKYC_ID; không hạ EKYC? | **a** (đã Answer) |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Major | Đã sửa | V28 thiếu UNIQUE PENDING; service check-then-act | Q6 a | Hai POST song song → hai PENDING | `V29` unique partial + nhật ký `03` §7 |
| F2 | Minor | Xác nhận | `navConfig` vs page guard | Q3 a / Q8 a | Mọi STAFF thấy nav `/identity/review`; thiếu quyền mới 403 trên trang | Lọc nav theo `ENTITLEMENT:REVIEW` |
| F3 | Minor | Xác nhận | `PassengerIdentityApplicationServiceImpl.toStatus` khi null identity | PLAN §5 | Builder DTO tay (không map entity) | Chấp nhận hoặc `mapper.emptyStatus` |
| F4 | Minor | Đã sửa | `EntitlementApplyForm` default | Q10 a | Default trước đó `true` (fail-open) | Default `verificationUnlocked=false` |
| F5 | Minor | Xác nhận | `IdentityReviewServiceImpl.parseStatus` | PLAN list filter | `reviewStatus` sai → `UNAUTHORIZED` (403) | Đổi sang mã 400 |
| F6 | Minor | Xác nhận | `ErrorCode.IDENTITY_TYPE_NOT_ALLOWED` | Q12 b | Mã không throw; submit cố định CCCD | Bỏ mã thừa hoặc validate type từ client |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Seed demo passenger EMAIL_OTP + ảnh mẫu cho review | — | Seeder / fixture demo | S | Có |
| P2 | Audit khi staff đọc IdNumberEnc | `03` §4.2 | `tblSystemLog` / audit nếu decrypt quầy | S | Buffer |
| P3 | Passenger tự tải lại ảnh đã nộp | — | GET own photo (ownership) | S | Có |
| P4 | Phân trang `GET /identities` | PLAN list không PageResponse | `PageResponse` khi hàng đợi lớn | S | Buffer |
| P5 | N+1 `list` → `findById` passenger | — | Batch load / join fetch tên | S | Có |
