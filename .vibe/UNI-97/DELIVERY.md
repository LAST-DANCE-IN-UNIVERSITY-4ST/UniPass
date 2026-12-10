# UNI-97 Delivery

## Mục 4.16 đến 4.18: đăng ký miễn giảm không mất dữ liệu, hồ sơ chờ duyệt vẫn mua vé, nhân viên duyệt từng phần (10/12/2026)

- **Có đổi lược đồ (thêm cột, không bỏ gì):** migration `V58__entitlement_evidence_review.sql` thêm `ReviewStatus` (`ACCEPTED`, `REJECTED`, cho phép rỗng, có CHECK) và `RejectReason` (varchar(300)) vào `tblEntitlementEvidence`. Không xóa hay đổi tên cột nào. Chức năng gốc (duyệt, từ chối kèm lý do, lưu minh chứng) giữ nguyên; thêm khả năng từ chối từng phần. Ghi ở `docs/database/03-passenger-identity-entitlement.md` §4.6 và §7.
- **Hành vi:**
  - Nháp đăng ký lưu trong IndexedDB của trình duyệt (khóa theo tài khoản, 7 ngày, xóa khi nộp xong, đăng xuất hoặc khi server đã có hồ sơ); vào lại mở thẳng màn xác nhận (Q109, Q115).
  - Hồ sơ `PENDING` không chặn mua vé: bỏ chặn ở `createOrder`, `payOrder`, bỏ mã lỗi `ENTITLEMENT_REVIEW_PENDING` và cờ `blockedByPendingReview` của kệ giá; giá phổ thông không đổi. `FREE_*` `APPROVED` vẫn 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS`. Thay quyết định UNI-90 E2, E6, E9 (Q110, Q111, Q113). Ghi ở `docs/database/06-ticket-sales.md` §1.1 và §7.
  - Nhân viên chấm ba phần (căn cước, minh chứng, ảnh khuôn mặt), mỗi phần Đạt hoặc Không đạt kèm ghi chú riêng; duyệt khi mọi phần Đạt và duyệt luôn căn cước đang `PENDING`; từ chối theo `parts` (Q125 đến Q130).
  - Khách nộp lại chỉ phần Không đạt; server chép file không bị từ chối (`reuseFromEntitlementId`, Q129, Q137). Nộp dở (hồ sơ có mà ảnh mặt chưa tới) thì chỉ gửi lại ảnh.
  - Căn cước eKYC tự duyệt ở mọi luồng, người từ 60 tuổi chờ nhân viên (Q134). Từ chối căn cước ở mức service thì hồ sơ miễn giảm `PENDING` bị từ chối theo (Q123; chưa có đường HTTP vì không có controller `/identities`, Q136).
  - Ảnh căn cước cho nhân viên: chỉ khi hồ sơ `PENDING`, mỗi lần tải ghi `tblSystemLog` (Q133, Q135).
  - Giao diện: thông báo ngắn ở màn mua vé, nút con mắt xem hồ sơ đã nộp, màn đã nộp chỉ có trạng thái và nút "Về trang chủ", màn nhân viên ba khung; bỏ câu giới thiệu và hai dòng chữ ở màn chọn vé; mua vé tự sang chọn vé khi eKYC vừa duyệt căn cước.
- **Endpoint đổi** (đã xuất `docs/api/`, `check=ok`): `POST /entitlements/{id}/reject` nhận `parts` (vẫn nhận `rejectReason` cho client cũ); `POST /passengers/me/entitlements` nhận `reuseFromEntitlementId`; `GET /ticket-products/shelf` bỏ `blockedByPendingReview`; `GET /entitlements/{id}/id-photo/{side}` chỉ cho hồ sơ `PENDING`; mã lỗi mới `ENTITLEMENT_REJECT_PART_INVALID` (422), `ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING` (409), `ENTITLEMENT_REUSE_INVALID` (422).
- **Lệnh và kết quả (10/12/2026):**
  - `bash scripts/unipass.sh test TicketOrderPendingReviewScenarioTest` 8 ca; `EntitlementReviewPartsTest,EntitlementReviewSeniorTest,EntitlementPartReviewScenarioTest,EntitlementApplicationScenarioTest,IdentityRejectCascadeTest` 35 ca; `PassengerFacePhotoIdDownloadTest` 3 ca; `SchemaMigrationTest` 31 ca (V58 trên CSDL rỗng): đạt.
  - `bash scripts/unipass.sh test` toàn bộ: 1532 ca, còn 8 hỏng và 4 không dựng được ngữ cảnh, đều ngoài lát này (`Uni95Journey*`; `TicketDemoSeedScenarioTest` vì luật vé dài hạn cần căn cước đã xác thực của lát 4.15).
  - Web: `npx tsc --noEmit` sạch; `check-i18n` OK (3123 khóa); Vitest các file mới và liên quan đạt; toàn bộ 710 đạt, 20 hỏng ở 10 file đã hỏng từ trước.
  - `bash scripts/unipass.sh docs`: `export=ok`, `check=ok`.
  - Review: `REVIEW.md` vòng 1 `KHÔNG KHỚP` ban đầu (2 Major), đã sửa R2, R4, R5, R7, R11, R12 và Q135; `REVIEW-2.md` điểm nhẹ 1/3, không Blocker hay Major, đã sửa N1 đến N3.
- **Chưa có test tự động:** vào lại mở thẳng màn xác nhận (T-DR5), nộp xong xóa nháp (T-DR7), nhãn và thông báo của người cao tuổi (T-RJ8), phục hồi nộp dở (T-FL1), giá ưu tiên ở mức màn (T-PN4).
- **Còn mở:** N4 (người từ 60 tuổi có căn cước còn chờ nhận `PERIOD_PASS_IDENTITY_REQUIRED` khi mua vé ngày, tuần, tháng, theo Q100; người vận hành xác nhận); R6 (nháp chỉ bị xóa khi đăng xuất, không khi phiên hết hạn); R13 (hai thông báo khi từ chối khung căn cước); quét chip căn cước bằng NFC trên app `mobile/` là hướng phát triển, chưa xây dựng.
- **Rủi ro khi triển khai:** server phải chạy lại để Flyway áp V58 (chỉ thêm cột, dữ liệu cũ giữ nguyên). Không có biến môi trường mới. Hồ sơ cũ có `ReviewStatus` rỗng được coi là chưa chấm.
- **Cảnh báo ngoài lát này:** `npm run build` biên dịch, kiểm kiểu và sinh trang đều qua rồi dừng vì Next.js 16.4.3 báo phiên bản có lỗ hổng bảo mật đã biết; nâng phiên bản là đổi thư viện nên cần người vận hành duyệt.
- **Người sở hữu bảng cần biết:** Bảo (identity, entitlement) vì đổi cách duyệt hồ sơ và thêm cột `tblEntitlementEvidence`; Tuấn Anh (vé, kệ giá).
- Ghi tại: `docs/database/03-passenger-identity-entitlement.md` §4.6 và §7, `06-ticket-sales.md` §1.1 và §7, `docs/specs/tuan-anh/flow-dang-ky-ve-va-duyet-mien-giam.md`, `dti-ve-mien-phi-nghiep-vu.md`, overview `uni-97-dang-ky-mien-giam.md` (ba chương) và ghi chú ở ba trang `uni-90-hoan-tien-mien-giam.md`, `.vibe/UNI-97/SPECS.md` §4.16 đến §4.18 và §6.7, tệp này.
- **Còn phải làm bởi người sở hữu sơ đồ luận văn:** sơ đồ tuần tự `seq-thu-05`, `seq-thu-06` (và `.vpp`) còn vẽ lời gọi `hasPendingApplication` đã bỏ khỏi `createOrder`, `payOrder`; chưa vẽ lại vì ngoài phạm vi lát này.
- **Không đưa vào commit này** (thuộc việc khác hoặc không phải của task): `docs/report/**`, `docs/specs/tuan-anh/seq/**` và `uc/**` (ảnh, `.vpp`), `.cursor/skills/unipass-graduation-report/**`, `docs/overview/**/kien/**`, `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-97-unipass-guard.md`, `frontend/package-lock.json`, việc xóa `assets/`.

### Câu commit đề xuất

```text
UNI-97: save the concession registration draft in the browser, let pending applicants buy tickets, review each part of an application on its own
```

## Thêm khóa ngoại `tblRoute.ModeId` tới `tblTransportMode` (07/12/2026)

- **Thay đổi:** migration `V55__route_mode_fk.sql` thêm `FK_tblRoute_Mode` (`ON DELETE RESTRICT`) và chỉ mục `IX_tblRoute_Mode`. Thiết kế `02-organization-network.md` §5 đã có quan hệ này, `V03` bỏ sót (SPECS §4.14, Q92 đến Q96).
- **Không đổi, không bỏ cột hay bảng.** Không sửa `V03`, entity, seeder. Không có endpoint, màn hình hay biến môi trường; `docs/api/` không đổi.
- **Chưa làm (câu hỏi mở G-FK2):** `tblRide`, `tblVehicle`, `tblPassAllocationLine` cũng thiếu FK `ModeId`.
- **Rủi ro khi triển khai:** nếu DB nào có `tblRoute.ModeId` không có trong `tblTransportMode`, Flyway V55 lỗi và server không khởi động. Kiểm trước: `select r.ModeId, count(*) from tblRoute r left join tblTransportMode m on m.ModeId = r.ModeId where m.ModeId is null group by r.ModeId;` (DB local: 0 dòng).
- **Test:** `SchemaMigrationTest` 31/31 (`uni97TFk1` đến `uni97TFk4`, phiên bản Flyway "55"); 15 lớp scenario có chèn `tblRoute` 265/265. Lệnh: `bash scripts/unipass.sh test SchemaMigrationTest`. Review: `KHỚP SPEC` lát này, vòng 2 đạt 3/3.
- **Người sở hữu bảng cần biết:** Tuấn Anh (tuyến và trạm).
- Ghi tại: `docs/database/02-organization-network.md` §7, overview `uni-59-mang-luoi-seed.md`, `.vibe/UNI-97/SPECS.md` §4.14 và §6.5, tệp này.

## Thay đổi thiết kế: người được miễn tiền vé không mua vé (04/12/2026)

- **Quy tắc:** người có quyền `FREE` đang hiệu lực (APPROVED, `ValidTo` rỗng hoặc chưa qua, giờ Việt Nam) không mua vé và không có vé 0 đồng. Cước 0 thực hiện ở lần quẹt (`03` §4.5). Thay Answer cũ của UNI-90 Q16.
- **Không đổi lược đồ.** Không migration. Chức năng gốc giữ nguyên.
- **Backend:** `createOrder` trả 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS`, ghi `tblSystemLog`. Thêm `EntitlementService.hasValidFreeEntitlement` (mặc định `false`).
- **Frontend:** màn `FreeRideNotice` thay bộ chọn vé; hồ sơ `FREE` đang `PENDING` thấy cảnh báo chờ duyệt; mua nhanh chỉ cho `PRIORITY`.
- **Chưa có Answer:** hạn quyền `FREE_POOR`, thời gian duyệt, `FREE_TALENT` và Hòa Lạc (SPECS Q79, Q80).
- **Người sở hữu bảng cần biết:** Bảo (identity, entitlement) vì đổi lời thông báo duyệt CCCD và thêm hàm vào `EntitlementService`; Tuấn Anh (vé).
- Ghi tại: `docs/database/03-passenger-identity-entitlement.md` §7, `.vibe/UNI-97/SPECS.md` §4.11, tệp này.

## Đồng ý chính sách bảo mật khi gửi CCCD và hồ sơ miễn giảm (04/12/2026)

- **Giao diện:** khối `PrivacyConsent` (ô tích mặc định chưa tích, link mở cửa sổ chính sách tại chỗ, nút "Đã hiểu") đặt trên nút gửi ở `IdentityVerifySection` và `EntitlementApplyForm`; dòng ghi chú `PhotoPrivacyNote` dưới vùng ảnh. Nút gửi chỉ bật khi đã tích và đã chọn ảnh. Toast chỉ báo kết quả.
- **Backend:** `POST /passengers/me/identity` và `POST /passengers/me/entitlements` nhận `policyAccepted`, `policyVersion`; thiếu thì 400 `POLICY_CONSENT_REQUIRED`; ghi `tblPassengerConsent` và `tblSystemLog` sau khi hồ sơ được nhận.
- **Schema:** migration `V53__passenger_consent.sql` (bảng đã thiết kế ở `03` §4.7). Ghi tại `03` §7, `00-danh-gia-va-pham-vi.md`, SPECS Q81 đến Q84.
- **WEBP:** thêm cho ảnh CCCD, minh chứng, ảnh mặt; kho ảnh dùng chung nên ảnh thẻ cứng cũng nhận WEBP.
- **Cần chạy lại:** `node scripts/export-openapi.mjs` để cập nhật `docs/api/` (cần server chạy), và scenario test cần Postgres.
- **Chưa làm:** rút lại đồng ý (`WithdrawnAt`), số năm lưu dữ liệu, ô đồng ý riêng ở bước ảnh khuôn mặt (người vận hành chốt giữ như hiện tại: tải ảnh lên, dùng ô đồng ý đã tích trước đó).
- **Không làm:** luồng người giám hộ đăng ký quyền miễn cho trẻ dưới 6 tuổi (SPECS Q85). `tblGuardianLink` giữ ngoài P0, không đổi schema.
- **Đã báo và được đồng ý (04/12/2026):** Bảo (consent, `EntitlementService`, 409, thông báo CCCD) và Kiên (RBAC lọc cảnh báo, `AI:FRAUD_REVIEW` cho `REGULATOR_APPROVER`). SPECS Q91.

## Mục 4.15: thẻ ảo không kiểm số dư, vé dài hạn cần căn cước và ảnh mặt, duyệt người cao tuổi, bảng giá (07/12/2026)

- **Không đổi lược đồ, không migration.** Chức năng gốc giữ nguyên.
- **Hành vi:**
  - Mở mã QR (`APP_QR`) không kiểm số dư hay vé (Q97). 8.000đ vẫn kiểm ở cổng metro.
  - Vé ngày, tuần, tháng cần căn cước `APPROVED` có ảnh, hoặc hồ sơ ưu tiên `APPROVED` còn hiệu lực có ảnh mặt (Q99, Q101, Q107, Q108). Lỗi 422 `PERIOD_PASS_IDENTITY_REQUIRED`.
  - Duyệt `FREE_ELDERLY`: nhân viên sửa được ngày sinh, đủ 60 tuổi tính đến ngày duyệt, duyệt cả căn cước `PENDING`; từ chối cũng từ chối căn cước `PENDING` (Q102, Q104, D34, D35). Lỗi 422 mới `ENTITLEMENT_SENIOR_UNDER_AGE`.
  - `GET /ticket-products/shelf` trả giá theo người đăng nhập, gom một truy vấn giá.
  - Web: cổng QR không còn khóa theo số dư (REVIEW-2 N1); chữ cảnh báo số dư mới ở web và mobile.
- **Lệnh và kết quả (07/12/2026):**
  - `bash scripts/unipass.sh test EntitlementReviewSeniorTest,TicketOrderIdentityScenarioTest,TicketShelfScenarioTest,ActivateAppQrWithoutBalanceScenarioTest`: qua.
  - Hồi quy 12 lớp, 93 ca qua (`FareMedium`, `TicketThenActivateAppQr`, `TicketOrder*`, `TicketLifecycle`, `PassAllocation`, `ConcessionRefundAllocation`, `SalesQuery`, `EntitlementApplication`, `EntitlementReviewRefundFailure`).
  - Web: `npx tsc --noEmit`, `check-i18n` (3090 khóa), `eslint` file đổi 0 lỗi, Vitest `qrPassGate.test.ts` 5 ca.
  - `bash scripts/unipass.sh docs`: `export=ok`, `check=ok`.
  - Review: `REVIEW.md` không Blocker hay Major; `REVIEW-2.md` 2/3 trước khi sửa N1 (chưa chạy lại).
- **Không đạt, có từ trước:** `frontend/tests/components/entitlement/EntitlementReviewPanel.test.tsx` T12 (hỏng cả với bản panel gốc); mobile `npm run typecheck` 2 lỗi ở `TopUpForm.tsx`.
- **Chưa có test tự động:** khách nộp lại sau khi bị từ chối (D8, D9), 403/404 của mở QR (N5), số truy vấn giá của bảng giá (T-SH3, kiểm bằng đọc code).
- **Rủi ro đã chấp nhận:** D1, D2, D6, D12 (xem `REVIEW.md` §5).
- **Triển khai:** không có biến môi trường mới. Chỉ cần build lại server và frontend. Không cần migration.
- **Còn mở:** số văn bản TRAMOC cho Q99 (người vận hành cung cấp); khối "khóa QR" trong `MyCardPanel.tsx` thành mã không còn chạy, giữ để diff nhỏ.
- **Người sở hữu bảng cần biết:** Bảo (identity, entitlement), Tuấn Anh (vé, bảng giá, thẻ).
- Ghi tại: `docs/database/03-passenger-identity-entitlement.md` §7, `06-ticket-sales.md` §7, overview `uni-28`, `uni-30`, `uni-102` (chương 2 và 3), `.vibe/UNI-97/SPECS.md` §4.15, §6.6, tệp này.
- **Không đưa vào commit này** (thuộc việc khác hoặc không phải của task): `docs/report/**`, `scripts/gdocs.mjs`, `frontend/package-lock.json`.

