Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-102
Nguồn tham chiếu: Bản đặc tả chức năng cập nhật miễn giảm, thiết kế cơ sở dữ liệu nhóm hành khách và đối tượng ưu đãi, tài liệu căn cứ về vé liên thông và đối tượng miễn giảm (`.vibe/UNI-102/SPECS.md`, `docs/database/03-passenger-identity-entitlement.md`, `docs/database/can-cu-qd-3316.md`)

# Chương 1 — Cập nhật đối tượng miễn giảm và ưu tiên

Chương này giải thích vì sao hành khách cần nộp hồ sơ đối tượng trên ứng dụng, nhân viên cần duyệt, các quy định áp dụng và phạm vi đã xây dựng.

## 1.1. Bài toán

Hà Nội miễn vé hoặc hỗ trợ 50% vé tháng cho một số đối tượng theo Nghị quyết 07/2019/NQ-HĐND. Đối tượng miễn vé gồm người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi và nhân khẩu thuộc hộ nghèo. Đối tượng hỗ trợ 50% vé tháng gồm học sinh, sinh viên và công nhân các khu công nghiệp [1].

Trong thực tế vận hành, sau khi xác thực căn cước công dân, người thuộc diện ưu tiên hoặc miễn phí nộp giấy tờ ở mục đăng ký đối tượng, và hồ sơ được duyệt trong 3 ngày làm việc [2]. Hệ thống UniPass trước chức năng này chưa có lời gọi nộp hay duyệt hồ sơ; hành khách chỉ cập nhật được ngày sinh [3]. Người cao tuổi và trẻ em dưới 6 tuổi được cấp quyền tự động theo ngày sinh, nên các đối tượng còn lại cần một đường nộp và duyệt giấy tờ [3] [4].

Chức năng cho hành khách đã xác thực nộp hồ sơ ngay trên trang hồ sơ, kèm ảnh minh chứng. Nhân viên có quyền duyệt xem hồ sơ, xem ảnh, rồi duyệt hoặc từ chối. Sau khi duyệt, các luồng miễn vé và ưu tiên đã có tự áp dụng [3].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định áp dụng cho đối tượng miễn giảm

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Đối tượng miễn vé | Người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi, nhân khẩu thuộc hộ nghèo | [1] |
| Đối tượng hỗ trợ 50% vé tháng | Học sinh, sinh viên, công nhân khu công nghiệp | [1] |
| Mốc tuổi | Ưu đãi người cao tuổi bắt đầu khi đủ 60 tuổi, không phải sau sinh nhật 61 | [4] |
| Điều kiện nộp hồ sơ | Hành khách đã xác thực bằng căn cước điện tử hoặc tại quầy, kèm giấy tờ chứng minh | [3] |
| Thời hạn duyệt trong vận hành thực tế | 3 ngày làm việc, không tính thứ bảy, chủ nhật và ngày lễ | [2] |
| Thứ tự ưu tiên khi đi | Quyền miễn phí đứng trước vé thời gian, vé thời gian đứng trước ví | [5] |
| Vé lượt | Quyền ưu tiên 50% không biến vé lượt thành miễn phí | [3] |

## 1.3. Mục tiêu của chức năng

1. Hành khách đã xác thực nộp được hồ sơ đối tượng cần minh chứng với một ảnh và thông tin liên hệ (mục 2.2 và mục 3.3) [3].
2. Hệ thống chặn nộp khi chưa xác thực, khi đã có hồ sơ chờ duyệt hoặc hồ sơ đã duyệt còn hiệu lực cùng loại (mục 2.2 và mục 3.3) [3].
3. Nhân viên có quyền duyệt hoặc từ chối hồ sơ, từ chối phải có lý do (mục 3.3) [3].
4. Sau khi duyệt, quyền ưu đãi có hiệu lực đúng thời hạn và các luồng hiện có tự áp dụng (mục 3.3) [3].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: nộp hồ sơ trên trang hồ sơ, danh sách hồ sơ chờ duyệt, xem và tải ảnh minh chứng, duyệt và từ chối, bảng lưu minh chứng [3].

Đã thiết kế nhưng chưa xây dựng: mã đối tượng cận nghèo riêng, vé tháng tập thể và việc đổi công thức giá [3] [1].

Không thuộc chức năng: người giám hộ, văn bản đồng ý, và việc cấp tự động theo ngày sinh [3].

Điểm này chưa được chốt: danh sách vai trò được duyệt hồ sơ, vì thiết kế phân quyền và kết quả triển khai chưa cùng một mô tả. Người phụ trách cần xác nhận.

**Kết đoạn.** Chương này nêu bài toán thiếu đường nộp và duyệt hồ sơ đối tượng, bảy quy định áp dụng, bốn mục tiêu, phạm vi, và một điểm chưa chốt về vai trò duyệt.

## Tài liệu tham chiếu

[1] Tài liệu căn cứ vé liên thông QĐ 3316, QĐ 3553 và thông báo triển khai, mục 2.5 "Đối tượng miễn và giảm theo Nghị quyết 07 và QĐ 5290" (Nghị quyết 07/2019/NQ-HĐND ngày 10/07/2019, Điều 2 khoản 3 điểm b và c; QĐ 5290/QĐ-UBND ngày 09/10/2024, Phụ lục). (`docs/database/can-cu-qd-3316.md`)
[2] Tài liệu căn cứ vé liên thông, mục 5.3 "Đăng ký và mua" (thông báo triển khai ngày 28/08/2026). (`docs/database/can-cu-qd-3316.md`)
[3] Bản đặc tả chức năng "Cập nhật miễn giảm (hồ sơ) và duyệt", mục 1 và mục 4 (câu trả lời duyệt ngày 05/11/2026). (`.vibe/UNI-102/SPECS.md`)
[4] Đặc tả yêu cầu phần hành khách, mục 1.5 và yêu cầu UP-PAX-03. (`docs/specs/bao/srs-03-hanh-khach.md`)
[5] Thiết kế cơ sở dữ liệu nhóm 03 "Hành khách, định danh và đối tượng", mục 4.5. (`docs/database/03-passenger-identity-entitlement.md`)
