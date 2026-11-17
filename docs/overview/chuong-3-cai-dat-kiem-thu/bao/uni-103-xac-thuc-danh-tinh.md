Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-103
Nguồn tham chiếu: Kết quả kiểm thử, kế hoạch thực hiện, bản đặc tả và bản đánh giá của chức năng xác thực danh tính (`.vibe/UNI-103/TEST.md`, `.vibe/UNI-103/PLAN.md`, `.vibe/UNI-103/SPECS.md`, `.vibe/UNI-103/REVIEW.md`)

# Chương 3 — Cài đặt và thử nghiệm: Xác thực danh tính tại quầy

## 3.1. Cách triển khai

Cơ sở dữ liệu. Hai bản di chuyển: bản đầu thêm bốn thông tin vào hồ sơ giấy tờ, bản sau thêm ràng buộc một hồ sơ chờ duyệt cho mỗi hành khách [1] [2].

Máy chủ. Một dịch vụ nhận hồ sơ, trả trạng thái, liệt kê hàng đợi, duyệt và từ chối. Số căn cước được băm và mã hóa trước khi lưu. Bộ chuyển đổi dữ liệu dựng phản hồi gồm bốn số cuối, trạng thái duyệt và mức xác thực [1] [3].

Giao diện. Trang hồ sơ có phần xác thực danh tính và khóa biểu mẫu miễn giảm khi hành khách chưa đủ mức. Trang duyệt danh tính dành cho nhân viên. Chữ hiển thị có hai bản vi và en [1].

## 3.2. Giao diện và giao tiếp

Hành khách mở trang hồ sơ, thấy phần xác thực danh tính và cảnh báo khóa biểu mẫu miễn giảm, nhập số căn cước và tải ảnh. Sau khi được duyệt, trang hiện trạng thái đã xác thực. Nhân viên mở trang duyệt danh tính để xem hàng đợi, ảnh, rồi duyệt hoặc từ chối [1] [4].

Bảng 3.1. Các lời gọi của chức năng

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Xem mức xác thực và hồ sơ gần nhất | GET /passengers/me/identity | Hành khách đã đăng nhập |
| Nộp số căn cước và ảnh | POST /passengers/me/identity | Hành khách đã đăng nhập |
| Xem hàng đợi hồ sơ xác thực | GET /identities | Nhân viên có quyền duyệt |
| Xem chi tiết một hồ sơ | GET /identities/{id} | Nhân viên có quyền duyệt |
| Tải ảnh giấy tờ | GET /identities/{id}/photo/download | Nhân viên có quyền duyệt |
| Duyệt hồ sơ | POST /identities/{id}/approve | Nhân viên có quyền duyệt |
| Từ chối hồ sơ kèm lý do | POST /identities/{id}/reject | Nhân viên có quyền duyệt |

## 3.3. Kiểm thử

Máy chủ được kiểm bằng 21 bài kiểm thử Maven, giao diện bằng hai bài Vitest. Các ca ghi ngày 06/11/2026 và tất cả đạt [5]. Giá trị mong đợi lấy từ câu trả lời trong bản đặc tả [3].

Bảng 3.2. Kết quả kiểm thử xác thực danh tính

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Hành khách mức thư điện tử nộp số căn cước và một ảnh PNG dưới 5 MB | Hồ sơ chờ duyệt, có khóa ảnh, mức xác thực giữ nguyên | Câu trả lời về nộp hồ sơ [3] | Đúng như mong đợi | Đạt |
| Nộp lần hai khi còn hồ sơ chờ duyệt | Lỗi 409 | Câu trả lời về một hồ sơ chờ duyệt [3] | Đúng như mong đợi | Đạt |
| Hành khách mức thư điện tử nộp hồ sơ miễn giảm | Lỗi 422, cần xác thực | Quy tắc ngưỡng của chức năng miễn giảm [3] | Đúng như mong đợi | Đạt |
| Nhân viên có quyền duyệt hồ sơ chờ duyệt | Đã duyệt; cách xác thực là đối chiếu thủ công; hành khách có mức xác thực tại quầy | Câu trả lời về duyệt [3] | Đúng như mong đợi | Đạt |
| Sau khi duyệt, hành khách nộp hồ sơ miễn giảm | Không còn lỗi do chưa xác thực | [3] | Đúng như mong đợi | Đạt |
| Từ chối hồ sơ kèm lý do | Trạng thái từ chối, lý do lưu, mức xác thực không đổi | Câu trả lời về từ chối [3] | Đúng như mong đợi | Đạt |
| Sau khi bị từ chối, nộp lại | Hồ sơ chờ duyệt mới | [3] | Đúng như mong đợi | Đạt |
| Từ chối thiếu lý do | Lỗi 400 | [3] | Đúng như mong đợi | Đạt |
| Duyệt hồ sơ không ở trạng thái chờ duyệt | Lỗi 409 | [3] | Đúng như mong đợi | Đạt |
| Hành khách không có quyền gọi lời gọi xem hàng đợi | Lỗi 403 | Câu trả lời về quyền duyệt [3] | Đúng như mong đợi | Đạt |
| Nộp tệp PDF hoặc tệp lớn hơn 5 MB | Lỗi 422 | Câu trả lời về loại tệp [3] | Đúng như mong đợi | Đạt |
| Nhân viên tải ảnh của hồ sơ chờ duyệt | Trả 200, nội dung ảnh | Câu trả lời về duyệt [3] | Đúng như mong đợi | Đạt |
| Hành khách đã có mức eKYC, được duyệt hồ sơ khác | Mức eKYC không bị hạ | [3] | Đúng như mong đợi | Đạt |
| Trang hồ sơ của hành khách chưa xác thực | Hiện phần xác thực; biểu mẫu miễn giảm bị khóa | Câu trả lời về màn hình [3] | Đúng như mong đợi | Đạt |
| Trang duyệt danh tính của nhân viên | Hàng chờ duyệt và nút duyệt, từ chối | [3] | Đúng như mong đợi | Đạt |
| Hành vi: nộp xong, mức vẫn là thư điện tử | Hồ sơ chờ duyệt, mức giữ nguyên | [3] | Đúng như mong đợi | Đạt |
| Hành vi: duyệt hồ sơ | Mức tại quầy, cách xác thực đối chiếu thủ công, có thời điểm xác thực | [3] | Đúng như mong đợi | Đạt |
| Hành vi: duyệt khi đã có mức eKYC | Mức eKYC giữ nguyên | [3] | Đúng như mong đợi | Đạt |
| Hành vi: từ chối kèm lý do | Trạng thái từ chối, mức không đổi | [3] | Đúng như mong đợi | Đạt |
| Hành vi: nộp khi đã có hồ sơ chờ duyệt | Lỗi hồ sơ chờ duyệt đã tồn tại | [3] | Đúng như mong đợi | Đạt |
| Hành vi: tệp không phải JPEG hoặc PNG, hoặc lớn hơn 5 MB | Lỗi ảnh không hợp lệ | [3] | Đúng như mong đợi | Đạt |
| Hành vi: loại giấy tờ khác căn cước | Lỗi loại giấy tờ không được nhận | [3] | Đúng như mong đợi | Đạt |
| Hành vi: dựng phản hồi trạng thái | Có bốn số cuối, trạng thái duyệt và mức xác thực | Kế hoạch thực hiện [1] | Đúng như mong đợi | Đạt |

Tổng: 23 đạt, 0 không đạt, 0 chưa chạy [5].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (nộp hồ sơ xác thực): đạt, theo ca nộp hồ sơ và ca tệp ảnh không hợp lệ [5]. Mục tiêu 2 (duyệt, từ chối có lý do): đạt, theo ca duyệt, từ chối và từ chối thiếu lý do [5]. Mục tiêu 3 (mức tại quầy, không hạ mức eKYC): đạt, theo ca duyệt và ca đã có mức eKYC [5]. Mục tiêu 4 (khóa biểu mẫu miễn giảm): đạt, theo ca trang hồ sơ và ca nộp hồ sơ miễn giảm khi chưa xác thực [5]. Bản đặc tả ghi kết luận đối chiếu là khớp, sau khi lỗi cho phép hai hồ sơ chờ duyệt đồng thời đã được sửa bằng ràng buộc cơ sở dữ liệu [3] [6].

## 3.5. Giới hạn

Chức năng không có eKYC bằng chip hoặc NFC và chỉ nhận căn cước công dân [3]. Nơi lưu ảnh giấy tờ và vai trò được duyệt cần xác nhận, xem mục 2.5 của chương 2. Không có kiểm thử trên trình duyệt thật, chỉ có kiểm thử thành phần giao diện [3].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Thêm cột duyệt và ảnh | V28__passenger_identity_review.sql | server/src/main/resources/db/migration |
| Ràng buộc một hồ sơ chờ duyệt | V29__passenger_identity_pending_unique.sql, UX_tblPassengerIdentity_Passenger_Pending | server/src/main/resources/db/migration |
| Hồ sơ giấy tờ | tblPassengerIdentity | docs/database/03-passenger-identity-entitlement.md |
| Băm và mã hóa số giấy tờ | IdNumberHasher, IdNumberEncryptor | server/src/main/java/vn/unipass |
| Lời gọi của hành khách | PassengerIdentityController | server/src/main/java/vn/unipass/controller/PassengerIdentityController.java |
| Phần xác thực trên hồ sơ | IdentityVerifySection | frontend/src/features/identity/components/IdentityVerifySection.tsx |
| Trang duyệt | IdentityReviewPanel | frontend/src/features/identity/components/IdentityReviewPanel.tsx |
| Lớp kiểm thử | IdentityVerificationScenarioTest, IdentityVerificationUnitTest | server/src/test/java |

**Kết đoạn.** Chương này gồm cách triển khai ở ba tầng, bảy lời gọi, bảng 23 ca đạt, đối chiếu bốn mục tiêu, giới hạn và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Kế hoạch thực hiện chức năng, mục 1 đến mục 5. (`.vibe/UNI-103/PLAN.md`)
[2] Thiết kế cơ sở dữ liệu nhóm 03, mục "Nhật ký thay đổi thiết kế", hai dòng ngày 06/11/2026. (`docs/database/03-passenger-identity-entitlement.md`)
[3] Bản đặc tả chức năng "Xác thực danh tính tại quầy", mục 4 và mục 6 (câu trả lời duyệt ngày 06/11/2026). (`.vibe/UNI-103/SPECS.md`)
[4] Kế hoạch thực hiện chức năng, mục 2 (giao diện). (`.vibe/UNI-103/PLAN.md`)
[5] Kết quả kiểm thử của chức năng, bảng ca và bảng chạy, ngày 06/11/2026. (`.vibe/UNI-103/TEST.md`)
[6] Bản đánh giá vòng một của chức năng, phát hiện về hồ sơ chờ duyệt đồng thời. (`.vibe/UNI-103/REVIEW.md`)
