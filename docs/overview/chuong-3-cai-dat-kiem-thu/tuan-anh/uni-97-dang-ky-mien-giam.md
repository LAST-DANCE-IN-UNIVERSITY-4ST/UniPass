Trạng thái dán: Chưa khớp spec (chưa có `approve 4`; còn lỗi cũ chưa liên quan, xem mục 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm màn duyệt hồ sơ của nhân viên
Người phụ trách: Tuấn Anh
Mã Jira: UNI-97 (lát đăng ký miễn giảm, 10/12/2026)
Nguồn tham chiếu: `.vibe/UNI-97/PLAN.md` mục 16 đến 18; `.vibe/UNI-97/TEST.md` (các mục bổ sung 10/12/2026); `.vibe/UNI-97/SESSION.md`; `docs/api/thu.md`, `docs/api/do.md`

# Chương 3 — Cài đặt và thử nghiệm: đăng ký miễn giảm, mua vé khi chờ duyệt, duyệt từng phần

## 3.1. Cách triển khai

| Phần | Việc làm | Nơi đặt |
|---|---|---|
| Nháp | Lưu ảnh và dữ liệu đã nhập vào IndexedDB của trình duyệt, khóa theo tài khoản, hạn 7 ngày | `frontend/src/lib/storage/registrationDraft.ts`, `EntitlementRegistrationFlow.tsx`; xóa khi đăng xuất ở `authService.ts` |
| Mua vé khi chờ duyệt | Bỏ hai chỗ chặn ở `createOrder`, `payOrder`; bỏ mã lỗi `ENTITLEMENT_REVIEW_PENDING` và cờ `blockedByPendingReview` | `TicketOrderServiceImpl`, `TicketPriceServiceImpl`, `ErrorCode`, `TicketShelfPrice` |
| Thông báo ngắn và nút con mắt | Thẻ "Hồ sơ của bạn đang chờ duyệt"; hộp xem hồ sơ đã nộp | `PendingPurchaseNotice.tsx`, `PendingReviewNotice.tsx`, `FiledApplication.tsx` |
| Duyệt từng phần | Hai cột mới ở `tblEntitlementEvidence` (V58); từ chối theo `parts`; duyệt thì duyệt luôn căn cước đang chờ và bỏ qua file đã xóa mềm | `V58__entitlement_evidence_review.sql`, `EntitlementReviewServiceImpl` |
| Màn nhân viên | Ba khung Đạt / Không đạt, ghi chú riêng từng khung; chỉ xin ảnh căn cước khi căn cước là `APPROVED` hoặc `PENDING` | `EntitlementDecision.tsx`, `EntitlementReviewPanel.tsx`, `ReviewWorkbench.tsx` |
| Nộp lại phần bị từ chối | Tham số `reuseFromEntitlementId`; server chép file không bị từ chối, giữ nguyên ghi chú đối chiếu và hạn giấy tờ cũ (Q137); giấy tờ mới thì cần đủ thông tin liên hệ | `PassengerEntitlementApplicationServiceImpl` |
| Không kẹt màn chờ | Từ chối căn cước thì từ chối hồ sơ miễn giảm đang chờ; chỉ ở mức service, chưa có đường HTTP (Q136) | `IdentityReviewServiceImpl` |
| Xem ảnh căn cước | Chỉ khi hồ sơ `PENDING`; mỗi lần tải ghi `tblSystemLog` (Q135) | `PassengerFacePhotoServiceImpl.downloadIdPhoto` |
| Nộp dở | Hồ sơ đã có mà thiếu ảnh khuôn mặt thì chỉ hỏi lại ảnh đó | `EntitlementRegistrationFlow.tsx` (`recoverFaceFor`) |

Bảng 3.1. Cách triển khai

## 3.2. Giao diện và giao tiếp

| Giao tiếp | Thay đổi |
|---|---|
| `POST /entitlements/{id}/reject` | Nhận `parts` (mỗi phần `part` và `reason`); vẫn nhận `rejectReason` cho client cũ. 409 `ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING`, 422 `ENTITLEMENT_REJECT_PART_INVALID` |
| `POST /passengers/me/entitlements` | Nhận `reuseFromEntitlementId`; có thể bỏ trống họ tên, ngày sinh, điện thoại, minh chứng khi dùng lại. 422 `ENTITLEMENT_REUSE_INVALID` |
| `GET /ticket-products/shelf` | Bỏ trường `blockedByPendingReview` |
| `GET /entitlements/{id}/id-photo/{side}` | Chỉ hồ sơ `PENDING`, quyền `ENTITLEMENT:REVIEW`; hồ sơ đã quyết định thì 404 `EVIDENCE_NOT_FOUND`. Không có route `/identities` (Q136) |
| Danh sách hồ sơ của nhân viên | Thêm `passengerIdentityReviewStatus`; mỗi file minh chứng có `reviewStatus`, `rejectReason` |

Bảng 3.2. Giao tiếp. Nguồn: `docs/api/thu.md`, `docs/api/do.md` (đã xuất lại, `check=ok` theo TEST.md; tôi chỉ đối chiếu, không sửa tay).

## 3.3. Kiểm thử

Số ca lấy từ `.vibe/UNI-97/TEST.md` ("Kết quả chạy lát 10/12/2026", bước 4). Cột "Ca tự động" chỉ ghi số mà TEST.md có.

| Mã | Hành vi | Ca tự động | Kết quả |
|---|---|---|---|
| T-SV1 đến T-SV3 | Hồ sơ `PENDING` mua được vé tháng, thanh toán qua, `FREE_*` vẫn 409 | `TicketOrderPendingReviewScenarioTest`, 8 ca | Đạt |
| T-SV4 | Kệ giá không còn trường `blockedByPendingReview` | Kiểm bằng `docs/api` xuất lại (không phải ca JUnit) | Đạt |
| T-PR1 đến T-PR5 | Từ chối từng phần, căn cước đã duyệt thì 409, phần hoặc ghi chú sai thì 422, duyệt thì duyệt luôn căn cước | `EntitlementReviewPartsTest`, `EntitlementReviewSeniorTest`, `IdentityVerificationUnitTest`: 22 ca chạy chung | Đạt |
| T-PR4b | Ghi chú dài hơn 300 ký tự bị từ chối | `EntitlementReviewPartsTest` | Đạt |
| T-PR6, T-PR6b, T-PR7 | Nộp lại chép phần Đạt; minh chứng cũ bị từ chối thì 422; giấy tờ mới mà thiếu thông tin liên hệ thì bị từ chối; nộp được khi căn cước người từ 60 tuổi còn chờ | `EntitlementPartReviewScenarioTest`, 5 ca (PostgreSQL thật) | Đạt |
| T-RJ7 | Từ chối căn cước thì hồ sơ chờ bị từ chối theo | `IdentityRejectCascadeTest`, 2 ca, chạy gọi thẳng service vì chưa có đường HTTP (Q136) | Đạt (mức service) |
| T-ID1 đến T-ID3 | Ảnh căn cước chỉ trả khi hồ sơ `PENDING`, mỗi lần tải ghi nhật ký; hồ sơ đã quyết định thì 404; căn cước `REJECTED` không bao giờ trả | `PassengerFacePhotoIdDownloadTest` | Đạt (TEST.md không ghi số ca) |
| V58 | Migration chạy trên CSDL rỗng | `SchemaMigrationTest`, 31 ca | Đạt |
| T-DR1 đến T-DR4 | Nháp: đọc lại, khác tài khoản, quá 7 ngày, xóa hết, không có IndexedDB | Vitest `registrationDraft` | Đạt (TEST.md không ghi số ca) |
| T-DR6, T-PN1, T-PN2 | Màn "đã nộp" không có nút nộp; thẻ thông báo cho bấm tiếp; không nhắc hoàn tiền | Vitest `ProductPicker`, `BuyTicketFlow`, màn chờ | Đạt (TEST.md không ghi số ca) |
| T-PN3, T-PN4 | `FREE_*` `APPROVED` ra màn miễn phí; `PRIORITY_*` `APPROVED` vào mua giá ưu tiên | Ca `BuyTicketFlow` có sẵn | Đạt |
| T-PR8 | Ba khung Đạt / Không đạt, ghi chú riêng, "Đã xác thực", nút con mắt | Vitest | Đạt (TEST.md không ghi số ca) |
| T-DR5, T-DR7 | Vào lại mở thẳng màn xác nhận; nộp xong thì xóa nháp | Không có | Chưa có ca tự động |
| T-RJ8 | Nhãn "Ảnh khuôn mặt / Chân dung" và câu thông báo của `FREE_ELDERLY` | Không có | Chưa có ca tự động |
| T-FL1 | Nộp dở thì chỉ gửi lại ảnh khuôn mặt | Không có | Chưa có ca tự động |

Bảng 3.3. Kết quả kiểm thử

Chạy toàn bộ (TEST.md): backend 1532 ca, 8 hỏng và 4 không dựng được ngữ cảnh; frontend 730 ca, 710 đạt, 20 hỏng; `npx tsc --noEmit` sạch; `bash scripts/unipass.sh docs` cho `export=ok`, `check=ok`. Các ca hỏng đều nằm ngoài lát này (xem 3.5).

## 3.4. Kết quả đối chiếu với đặc tả

Chưa kết luận "khớp spec": chưa có `approve 4`, và `REVIEW.md` vòng 1 của lát này ghi `KHÔNG KHỚP`. Hai lỗi Major sau đó: R1 được chốt theo Q136 (giữ ở mức service, không sửa mã) và R2 (nộp dở) đã sửa. Còn bốn hàng chưa có ca tự động (T-DR5, T-DR7, T-RJ8, T-FL1 ở bảng 3.3). Nguồn: `.vibe/UNI-97/REVIEW.md`, mục "Vòng 1: lát §16 đến §18"; `.vibe/UNI-97/SESSION.md`, hàng 10/12/2026 bước 4.

## 3.5. Giới hạn

Điểm đã chốt hoặc còn mở sau rà soát (`REVIEW.md`):

- **R1, Q136:** quy tắc từ chối căn cước thì từ chối hồ sơ chờ (Q123) chỉ chạy ở mức service. Server không có controller `/identities`, nên không gọi được qua HTTP. Chủ sở hữu đã chọn không dùng màn duyệt căn cước riêng. Frontend cũ `IdentityReviewPanel` không nối và các ca test của nó đã hỏng từ trước.
- **R3, Q137:** nộp lại giữ giấy tờ cũ thì server chép nguyên ghi chú đối chiếu và hạn giấy tờ, không kiểm lại. Chủ sở hữu chấp nhận, nhân viên so sánh bằng mắt. Hệ quả: nếu hạn giấy tờ đã qua hoặc căn cước vừa chụp lại có tên khác, hồ sơ vẫn mang kết luận "khớp" của lần trước.
- **R6:** nháp (gồm số căn cước dạng chữ, ảnh căn cước, ảnh minh chứng, ảnh khuôn mặt) nằm trong IndexedDB không mã hóa tối đa 7 ngày. Chỉ bấm Đăng xuất mới xóa hết (`authService.ts`). Khi phiên hết hạn mà không bấm Đăng xuất, nháp còn trên trình duyệt. Mức Minor, chưa sửa. Q115 chỉ nhắc "ảnh căn cước", chưa nhắc số căn cước.
- **R13:** từ chối khung Căn cước gửi hai thông báo cho khách (`IDENTITY_REVIEWED` và `ENTITLEMENT_REVIEWED`). Mức Nit, chưa sửa. Cùng loại với việc đã chấp nhận ở vòng trước.
- **Q135 (đã làm):** ảnh căn cước chỉ tải được khi hồ sơ `PENDING`, mỗi lần ghi `tblSystemLog` (`PassengerFacePhotoServiceImpl.downloadIdPhoto`).
- Theo `SESSION.md` đã sửa: R2, R4, R5, R7, R11, R12. Các ca thiếu của R10 (ví dụ tự đi tiếp khi eKYC duyệt ở `PurchaseIdentityStep`) và R8, R9 chưa được ghi là đã xử lý; tôi không kiểm lại mã.

Giới hạn khác:

- T-DR5, T-DR7, T-RJ8, T-FL1: chưa có ca tự động. Hai ca đầu cần dựng nhiều giả lập cho luồng đăng ký đầy đủ; kiểm bằng tay ở bước duyệt giao diện.
- Toàn bộ test backend còn 8 ca hỏng và 4 ca không dựng được ngữ cảnh, thuộc `Uni95Journey*` và `TicketDemoSeedScenarioTest` (luật vé dài hạn cần căn cước đã xác thực của lát trước), không thuộc lát này.
- Toàn bộ test frontend: 20 ca hỏng ở 10 file (cổng soát vé, menu, thông báo, đăng nhập, `IdentityReviewPanel`), đã hỏng trước lát này.
- `npm run build` dừng ở cảnh báo bảo mật phiên bản Next.js sau khi biên dịch, kiểm kiểu và sinh trang đã qua; không do mã của lát này.
- Quét NFC căn cước: hướng phát triển, chưa xây dựng (Q134).

## 3.6. Tham chiếu mã nguồn

`server/src/main/java/vn/unipass/service/impl/EntitlementReviewServiceImpl.java`, `PassengerEntitlementApplicationServiceImpl.java`, `IdentityReviewServiceImpl.java`, `TicketOrderServiceImpl.java`; `server/src/main/resources/db/migration/V58__entitlement_evidence_review.sql`; `frontend/src/features/entitlement/components/EntitlementDecision.tsx`; `frontend/src/features/home/components/EntitlementRegistrationFlow.tsx`; `frontend/src/lib/storage/registrationDraft.ts`.

## Tài liệu tham chiếu

[1] `.vibe/UNI-97/TEST.md`, các mục bổ sung 10/12/2026.
[2] `docs/api/thu.md`, `docs/api/do.md`.
