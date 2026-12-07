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
