# UNI-97 Delivery (bản nháp, chưa qua bước 5)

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

