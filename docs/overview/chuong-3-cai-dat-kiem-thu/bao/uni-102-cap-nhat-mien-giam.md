Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-102
Nguồn tham chiếu: Kết quả kiểm thử, kế hoạch thực hiện, bản đặc tả và bản đánh giá của chức năng cập nhật miễn giảm (`.vibe/UNI-102/TEST.md`, `.vibe/UNI-102/PLAN.md`, `.vibe/UNI-102/SPECS.md`, `.vibe/UNI-102/REVIEW.md`)

# Chương 3 — Cài đặt và thử nghiệm: Cập nhật đối tượng miễn giảm và ưu tiên

## 3.1. Cách triển khai

Cơ sở dữ liệu. Một bản di chuyển tạo bảng lưu minh chứng của hồ sơ và thêm quyền duyệt hồ sơ vào bảng quyền [1] [2].

Máy chủ. Một dịch vụ nộp hồ sơ kiểm tra mức xác thực, loại đối tượng, tệp ảnh, hồ sơ chờ duyệt và hồ sơ đã duyệt còn hiệu lực. Một dịch vụ duyệt xử lý danh sách chờ duyệt, duyệt, từ chối và tải ảnh. Tệp ảnh được lưu qua lớp lưu trữ minh chứng đã có; kiểm thử dùng bản lưu trong bộ nhớ [2].

Giao diện. Trang hồ sơ có biểu mẫu chọn đối tượng, chọn tỉnh và trường cho sinh viên, và tải ảnh. Trang duyệt hồ sơ cho nhân viên có quyền hiện danh sách chờ duyệt cùng nút duyệt và từ chối. Chữ hiển thị có hai bản vi và en [1] [2].

## 3.2. Giao diện và giao tiếp

Hành khách mở trang hồ sơ, chọn đối tượng, với sinh viên chọn tỉnh và trường, nhập thông tin, tải một ảnh và gửi. Khi còn hồ sơ đã duyệt hiệu lực cùng loại, máy chủ từ chối với lỗi 409. Nhân viên mở trang duyệt hồ sơ để xem hàng đợi và duyệt hoặc từ chối. Giao diện đã được duyệt ngày 05/11/2026 [3].

Bảng 3.1. Các lời gọi của chức năng

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy danh sách đối tượng cần minh chứng | GET /entitlement-types | Hành khách đã đăng nhập |
| Xem lịch sử hồ sơ của mình | GET /passengers/me/entitlements | Hành khách đã đăng nhập |
| Nộp hồ sơ kèm ảnh | POST /passengers/me/entitlements | Hành khách đã đăng nhập |
| Xem hàng đợi hồ sơ chờ duyệt | GET /entitlements | Nhân viên có quyền duyệt hồ sơ |
| Xem chi tiết một hồ sơ | GET /entitlements/{id} | Nhân viên có quyền duyệt hồ sơ |
| Tải ảnh minh chứng | GET /entitlements/{id}/evidence/{mã minh chứng}/download | Nhân viên có quyền duyệt hồ sơ |
| Duyệt hồ sơ | POST /entitlements/{id}/approve | Nhân viên có quyền duyệt hồ sơ |
| Từ chối hồ sơ kèm lý do | POST /entitlements/{id}/reject | Nhân viên có quyền duyệt hồ sơ |

## 3.3. Kiểm thử

Máy chủ được kiểm bằng Maven trên PostgreSQL thật, giao diện được kiểm bằng Vitest với lời gọi giả. Các ca ghi ngày 06/11/2026. Máy chủ chạy 19 bài kiểm thử và cả 19 đạt [4]. Giá trị mong đợi lấy từ bản đặc tả [1].

Bảng 3.2. Kết quả kiểm thử cập nhật đối tượng

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Lấy danh sách đối tượng khi đã nạp danh mục | Chỉ đối tượng cần minh chứng, không có người cao tuổi và trẻ em dưới 6 tuổi | Câu trả lời về danh mục [1] | Đúng như mong đợi | Đạt |
| Hành khách mới xác thực bằng thư điện tử nộp hồ sơ sinh viên kèm ảnh | Lỗi 422, chưa xác thực đủ | Câu trả lời về mức xác thực [1] | Đúng như mong đợi | Đạt |
| Hành khách xác thực tại quầy nộp họ tên, ngày sinh lần đầu, số điện thoại, đối tượng sinh viên, tên trường, một ảnh PNG | Hồ sơ chờ duyệt, kênh ứng dụng, một minh chứng, thông tin hành khách được cập nhật | Câu trả lời về thông tin nộp [1] | Đúng như mong đợi | Đạt |
| Nộp ảnh thứ hai hoặc thiếu ảnh | Lỗi 422 về số tệp hoặc tệp rỗng | Câu trả lời về số ảnh [1] | Đúng như mong đợi | Đạt |
| Nhân viên có quyền duyệt hồ sơ sinh viên | Đã duyệt, có người duyệt và thời điểm, hiệu lực từ ngày duyệt đến sau 12 tháng | Câu trả lời về duyệt [1] | Đúng như mong đợi | Đạt |
| Sau khi duyệt, kiểm tra quyền ưu tiên còn hiệu lực | Đúng | Câu trả lời về áp dụng sau duyệt [1] | Đúng như mong đợi | Đạt |
| Từ chối hồ sơ kèm lý do | Trạng thái từ chối, lý do được lưu | Câu trả lời về từ chối [1] | Đúng như mong đợi | Đạt |
| Từ chối không kèm lý do | Lỗi 400 | Câu trả lời về từ chối [1] | Đúng như mong đợi | Đạt |
| Người duyệt xem chi tiết và tải ảnh | Trả 200; nội dung ảnh khớp mã băm | Câu trả lời về lưu minh chứng [1] | Đúng như mong đợi | Đạt |
| Hành khách không có quyền gọi lời gọi duyệt | Lỗi 403 | Câu trả lời về quyền duyệt [1] | Đúng như mong đợi | Đạt |
| Trang hồ sơ: chọn đối tượng sinh viên | Hiện tỉnh và trường; đối tượng khác ẩn phần này | Câu trả lời về danh sách trường [1] | Đúng như mong đợi | Đạt |
| Trang duyệt hồ sơ với quyền | Thấy hồ sơ chờ duyệt, nút duyệt và từ chối | Câu trả lời về màn hình [1] | Đúng như mong đợi | Đạt |
| Nộp lại khi đã có hồ sơ đã duyệt còn hiệu lực cùng loại | Lỗi 409 | Câu trả lời về gia hạn [1] | Đúng như mong đợi | Đạt |
| Hành vi: hành khách mới xác thực bằng thư điện tử nộp | Bị từ chối vì chưa xác thực đủ | Câu trả lời về mức xác thực [1] | Đúng như mong đợi | Đạt |
| Hành vi: đối tượng cấp tự động theo ngày sinh | Không được nộp | Câu trả lời về danh mục [1] | Đúng như mong đợi | Đạt |
| Hành vi: tệp PDF | Bị từ chối vì chỉ nhận JPEG và PNG | Câu trả lời về loại tệp [1] | Đúng như mong đợi | Đạt |
| Hành vi: duyệt ngày 05/11/2026 với thời hạn mặc định 12 tháng | Hiệu lực đến 05/11/2027 | Câu trả lời về duyệt [1] | Đúng như mong đợi | Đạt |
| Hành vi: từ chối kèm lý do "thiếu giấy" | Trạng thái từ chối, lý do đúng | Câu trả lời về từ chối [1] | Đúng như mong đợi | Đạt |
| Hành vi: ngày sinh đã có, nộp ngày sinh khác | Ngày sinh không đổi, vẫn tạo hồ sơ chờ duyệt | Thiết kế mục 6.1 nhóm 03 và câu trả lời [1] [5] | Đúng như mong đợi | Đạt |
| Hành vi: chuyển hồ sơ sang dữ liệu trả về | Đủ trường bắt buộc | Kế hoạch thực hiện [2] | Đúng như mong đợi | Đạt |
| Hành vi: đã có hồ sơ đã duyệt còn hiệu lực, nộp cùng loại | Lỗi hồ sơ đã duyệt còn hiệu lực | Câu trả lời về gia hạn [1] | Đúng như mong đợi | Đạt |

Tổng: 21 đạt, 0 không đạt, 0 chưa chạy [4].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (nộp hồ sơ với một ảnh và thông tin liên hệ): đạt, theo ca nộp hồ sơ, ca thiếu ảnh và ca danh mục [4]. Mục tiêu 2 (chặn nộp khi chưa xác thực, khi có hồ sơ trùng): đạt, theo ca xác thực thư điện tử và ca nộp lại hồ sơ còn hiệu lực [4]. Mục tiêu 3 (duyệt, từ chối có lý do): đạt, theo ca duyệt, từ chối và từ chối không lý do [4]. Mục tiêu 4 (hiệu lực và áp dụng sau duyệt): đạt, theo ca duyệt và ca kiểm tra quyền ưu tiên [4].

Bản đặc tả ghi kết luận đối chiếu là khớp spec sau khi lỗi nộp chồng đã sửa [1]. Điểm vòng hai là 2 trên 3, chỉ để tham khảo [6].

## 3.5. Giới hạn

Rà soát ghi các việc nhỏ chưa sửa [3]. Danh sách hồ sơ gọi cơ sở dữ liệu nhiều lần cho mỗi dòng khi hàng đợi dài. Mục điều hướng "Duyệt miễn giảm" hiện cho mọi nhân viên, trong khi trang chỉ cho người có quyền duyệt vào, người khác nhận lỗi 403. Tài liệu API của các lời gọi mới chưa được xuất tại lần đánh giá vòng hai [6]. Không có kiểm thử trên trình duyệt thật, chỉ có kiểm thử thành phần giao diện [1].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Dịch vụ nộp hồ sơ | PassengerEntitlementApplicationServiceImpl | server/src/main/java/vn/unipass/service/impl |
| Dịch vụ duyệt hồ sơ | EntitlementReviewServiceImpl | server/src/main/java/vn/unipass/service/impl |
| Lời gọi của hành khách | PassengerEntitlementController | server/src/main/java/vn/unipass/controller |
| Lời gọi duyệt | EntitlementReviewController | server/src/main/java/vn/unipass/controller |
| Quyền duyệt hồ sơ | ENTITLEMENT:REVIEW | Bản di chuyển V27 |
| Bảng minh chứng | tblEntitlementEvidence, V27__entitlement_evidence_and_review.sql | server/src/main/resources/db/migration |
| Lớp lưu tệp minh chứng | EvidenceStorage | server/src/main/java/vn/unipass |
| Biểu mẫu nộp hồ sơ | EntitlementApplyForm | frontend/src/features/entitlement |
| Trang duyệt | EntitlementReviewPanel | frontend/src/features/entitlement |
| Lớp kiểm thử | EntitlementApplicationScenarioTest, EntitlementApplicationUnitTest | server/src/test/java |

**Kết đoạn.** Chương này gồm cách triển khai ở ba tầng, tám lời gọi, bảng 21 ca đạt, đối chiếu bốn mục tiêu, các việc nhỏ chưa sửa và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Cập nhật miễn giảm (hồ sơ) và duyệt", mục 4 và mục 6 (câu trả lời duyệt ngày 05/11/2026). (`.vibe/UNI-102/SPECS.md`)
[2] Kế hoạch thực hiện chức năng, mục 1 đến mục 3. (`.vibe/UNI-102/PLAN.md`)
[3] Bản đánh giá vòng một và gói giao hàng của chức năng, mục các phát hiện mức nhỏ. (`.vibe/UNI-102/REVIEW.md`)
[4] Kết quả kiểm thử của chức năng, bảng ca, bảng chạy đơn vị và nhật ký chạy, ngày 05 và 06/11/2026. (`.vibe/UNI-102/TEST.md`)
[5] Thiết kế cơ sở dữ liệu nhóm 03, mục 6.1 (khóa ngày sinh). (`docs/database/03-passenger-identity-entitlement.md`)
[6] Bản đánh giá vòng hai của chức năng, tổng điểm và tiêu chí 3. (`.vibe/UNI-102/REVIEW-2.md`)
