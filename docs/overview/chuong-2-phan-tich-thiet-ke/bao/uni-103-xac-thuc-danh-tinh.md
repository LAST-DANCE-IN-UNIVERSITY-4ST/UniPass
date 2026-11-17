Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-103
Nguồn tham chiếu: Bản đặc tả chức năng xác thực danh tính tại quầy, kế hoạch thực hiện, thiết kế cơ sở dữ liệu nhóm hành khách và đối tượng (`.vibe/UNI-103/SPECS.md`, `.vibe/UNI-103/PLAN.md`, `docs/database/03-passenger-identity-entitlement.md`)

# Chương 2 — Phân tích và thiết kế: Xác thực danh tính tại quầy

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng xác thực danh tính

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Nộp hồ sơ | Hành khách nộp số căn cước và một ảnh JPEG hoặc PNG tối đa 5 MB | Hành khách | [1] |
| Xem trạng thái | Hành khách xem mức xác thực và trạng thái hồ sơ gần nhất | Hành khách | [2] |
| Nộp lại | Hành khách nộp lại sau khi bị từ chối | Hành khách | [1] |
| Duyệt hồ sơ | Nhân viên có quyền duyệt liệt kê hồ sơ, xem ảnh, duyệt hoặc từ chối kèm lý do | Nhân viên duyệt | [1] [2] |
| Nâng mức xác thực | Sau khi duyệt, hành khách có mức xác thực tại quầy | Hệ thống | [1] |
| Khóa biểu mẫu miễn giảm | Biểu mẫu miễn giảm mở sau khi hành khách đạt mức eKYC hoặc xác thực tại quầy | Hành khách | [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Trạng thái chờ duyệt chỉ nằm trên hồ sơ giấy tờ. Mức xác thực của hành khách vẫn là mức cũ cho đến khi hồ sơ được duyệt [1].

Mỗi hành khách có tối đa một hồ sơ chờ duyệt. Nộp lần hai khi còn hồ sơ chờ duyệt bị từ chối với lỗi 409 [1] [3].

Chỉ nhận căn cước công dân trong demo. Ảnh phải là JPEG hoặc PNG và tối đa 5 MB, loại khác bị từ chối với lỗi 422 [1] [3].

Duyệt hồ sơ chờ duyệt gán mức xác thực tại quầy và ghi cách xác thực là đối chiếu thủ công. Nếu hành khách đã có mức eKYC thì mức này không bị hạ [1] [3]. Duyệt hồ sơ không ở trạng thái chờ duyệt trả lỗi 409 [3].

Từ chối phải có lý do. Từ chối không đổi mức xác thực. Sau khi bị từ chối, hành khách được nộp lại [1] [3].

Hồ sơ không có số tiền hay cự ly, nên không có ví dụ số.

## 2.3. Luồng xử lý

1. Hành khách mở trang hồ sơ, nhập số căn cước, chọn ảnh và gửi [1].
2. Máy chủ kiểm tra giấy tờ, tệp ảnh và việc chưa có hồ sơ chờ duyệt. Nếu đạt, máy chủ lưu hồ sơ ở trạng thái chờ duyệt, mức xác thực giữ nguyên [1] [3].
3. Nhân viên có quyền duyệt mở trang duyệt danh tính, xem danh sách chờ duyệt và ảnh [1] [2].
4. Nhân viên duyệt hoặc từ chối. Nếu duyệt, hành khách được gán mức xác thực tại quầy. Nếu từ chối, lý do được lưu [1].
5. Trang hồ sơ mở biểu mẫu miễn giảm khi hành khách đủ mức [1].

Nếu hành khách chưa đủ mức mà nộp hồ sơ miễn giảm, máy chủ trả lỗi 422 [3]. Trang hồ sơ mặc định khóa biểu mẫu miễn giảm và chỉ mở khi đủ mức [1].

## 2.4. Dữ liệu liên quan

Chức năng thêm bốn thông tin vào hồ sơ giấy tờ đã có: khóa ảnh, mã băm của ảnh, trạng thái duyệt (chờ duyệt, đã duyệt, từ chối) và lý do từ chối. Không thêm bảng hàng đợi mới [4]. Một hành khách có nhiều hồ sơ giấy tờ theo thời gian, mỗi hồ sơ thuộc một hành khách, và một ràng buộc cơ sở dữ liệu chỉ cho một hồ sơ chờ duyệt cho mỗi hành khách, nhằm chặn hai lần nộp đồng thời [4]. Số giấy tờ được lưu mã hóa, có mã băm để tra và bốn số cuối để hiển thị [2].

## 2.5. Điểm chưa chốt

Điểm này chưa được chốt: nơi lưu ảnh giấy tờ. Bản đặc tả ghi câu trả lời của người phụ trách là dùng kho minh chứng chung với hồ sơ miễn giảm, còn kế hoạch, thiết kế cơ sở dữ liệu và kết quả kiểm thử ghi dùng kho ảnh của thẻ vật lý. Người phụ trách cần xác nhận cách nào đúng.

Điểm này chưa được chốt: vai trò được duyệt hồ sơ xác thực. Bản đặc tả và bảng quyền trong thiết kế phân quyền chưa cùng một mô tả.

**Kết đoạn.** Chương này gồm sáu yêu cầu, quy tắc về hồ sơ chờ duyệt, tệp ảnh, duyệt và từ chối, năm bước xử lý, dữ liệu bổ sung và hai điểm chưa chốt về nơi lưu ảnh và vai trò duyệt.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Xác thực danh tính tại quầy", mục 1 và mục 4 (câu trả lời duyệt ngày 06/11/2026). (`.vibe/UNI-103/SPECS.md`)
[2] Kế hoạch thực hiện chức năng, mục 2 (các hàm) và thiết kế cơ sở dữ liệu nhóm 03, mục 4.2. (`.vibe/UNI-103/PLAN.md`, `docs/database/03-passenger-identity-entitlement.md`)
[3] Kết quả kiểm thử của chức năng, các ca máy chủ ngày 06/11/2026. (`.vibe/UNI-103/TEST.md`)
[4] Thiết kế cơ sở dữ liệu nhóm 03, mục "Nhật ký thay đổi thiết kế", hai dòng ngày 06/11/2026. (`docs/database/03-passenger-identity-entitlement.md`)
