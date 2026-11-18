Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-103
Nguồn tham chiếu: Bản đặc tả chức năng xác thực danh tính tại quầy, thiết kế cơ sở dữ liệu nhóm hành khách và đối tượng ưu đãi, tài liệu căn cứ về vé liên thông (`.vibe/UNI-103/SPECS.md`, `docs/database/03-passenger-identity-entitlement.md`, `docs/database/can-cu-qd-3316.md`)

# Chương 1 — Xác thực danh tính bằng ảnh giấy tờ và duyệt của nhân viên

Chương này giải thích vì sao hành khách đăng ký bằng ứng dụng cần một đường xác thực danh tính bằng ảnh căn cước, các quy định áp dụng và phạm vi đã xây dựng.

## 1.1. Bài toán

Trong vận hành vé liên thông của Hà Nội, người dùng xác thực căn cước công dân gắn chip trước, rồi mới nộp giấy tờ đăng ký đối tượng ưu tiên hoặc miễn phí [1]. Thiết kế của UniPass lưu mức xác thực của hành khách theo năm mức: chưa xác thực, xác thực thư điện tử, xác thực số điện thoại, xác thực căn cước qua ứng dụng (eKYC) và xác thực tại quầy do nhân viên đối chiếu giấy tờ [2].

Hành khách đăng ký bằng ứng dụng chỉ đạt mức xác thực thư điện tử [2]. Quy tắc của chức năng đăng ký đối tượng đòi tối thiểu mức eKYC hoặc xác thực tại quầy [2] [3]. Không có đường nâng mức xác thực thì hành khách trong demo không thể nộp hồ sơ miễn giảm [3].

Chức năng xây dựng đường nâng mức đơn giản: hành khách tải ảnh căn cước lên trang hồ sơ, nhân viên có quyền duyệt xem ảnh và duyệt, rồi hành khách được gán mức xác thực tại quầy. Chức năng không làm eKYC bằng chip hay NFC [3].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định áp dụng cho xác thực danh tính

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Thứ tự trong vận hành thực tế | Xác thực căn cước, sau đó nộp giấy tờ đăng ký đối tượng | [1] |
| Mức xác thực tại quầy | Nhân viên đối chiếu giấy tờ; không phải eKYC bằng chip | [2] |
| Ngưỡng đăng ký đối tượng | Tối thiểu eKYC hoặc xác thực tại quầy | [2] [3] |
| Hành khách đăng ký bằng ứng dụng | Có mức xác thực thư điện tử | [2] |
| Số giấy tờ | Lưu dạng mã hóa, có mã băm để tra và bốn số cuối để hiển thị | [2] |
| Giấy tờ hỗ trợ trong demo | Chỉ căn cước công dân | [3] |

## 1.3. Mục tiêu của chức năng

1. Hành khách chưa xác thực nộp được số căn cước và một ảnh để chờ duyệt (mục 2.2 và mục 3.3) [3].
2. Nhân viên có quyền duyệt hoặc từ chối hồ sơ xác thực, từ chối phải có lý do (mục 3.3) [3].
3. Sau khi duyệt, hành khách có mức xác thực tại quầy mà không bị hạ nếu đã có mức eKYC (mục 3.3) [3].
4. Biểu mẫu miễn giảm bị khóa cho đến khi hành khách đạt mức xác thực đủ (mục 3.3) [3].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: nộp hồ sơ xác thực, hàng đợi duyệt, xem ảnh, duyệt, từ chối và nộp lại, khóa biểu mẫu miễn giảm trên trang hồ sơ [3].

Không thuộc chức năng: eKYC bằng chip hoặc NFC, và các loại giấy tờ khác ngoài căn cước công dân [3].

Điểm này chưa được chốt: nơi lưu ảnh giấy tờ, vì bản đặc tả và bản kế hoạch ghi hai cách khác nhau. Người phụ trách cần xác nhận.

**Kết đoạn.** Chương này nêu bài toán thiếu đường nâng mức xác thực, sáu quy định áp dụng, bốn mục tiêu, phạm vi và một điểm chưa chốt về nơi lưu ảnh.

## Tài liệu tham chiếu

[1] Tài liệu căn cứ vé liên thông, mục 5.3 "Đăng ký và mua" (thông báo triển khai ngày 28/08/2026). (`docs/database/can-cu-qd-3316.md`)
[2] Thiết kế cơ sở dữ liệu nhóm 03 "Hành khách, định danh và đối tượng", mục 4.1 và mục 4.2. (`docs/database/03-passenger-identity-entitlement.md`)
[3] Bản đặc tả chức năng "Xác thực danh tính tại quầy", mục 1 và mục 4 (câu trả lời duyệt ngày 06/11/2026). (`.vibe/UNI-103/SPECS.md`)
