# SRS: Hành khách và đối tượng ưu đãi

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-03` |
| Phiên bản | 0.2 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Bảo, [module Đo](00-module-do.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [03-passenger-identity-entitlement.md](../../database/03-passenger-identity-entitlement.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói một người có một hồ sơ, giấy tờ nào, và được miễn hoặc giảm giá theo đối tượng nào.

### 1.2 Phạm vi

Hồ sơ hành khách, giấy tờ, danh mục đối tượng, và việc gán đối tượng cho người. Vé lượt mua tại quầy không cần hồ sơ.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Hành khách | Có hồ sơ khi dùng app hoặc thẻ |
| Nhân viên đối soát | Gắn đối tượng ưu đãi sau khi xem giấy tờ |
| Job hằng ngày | Mở hoặc đóng ưu đãi theo ngày sinh |

### 1.4 Giới hạn

Không code: người giám hộ, bản đồng ý, file minh chứng. Đường dẫn file minh chứng là một cột trên bản gán đối tượng, nếu cần.

### 1.5 Định nghĩa

Ưu đãi người cao tuổi bắt đầu khi đủ 60 tuổi, không phải sau sinh nhật 61. Hộ nghèo là mã `FREE_POOR`.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [03-passenger-identity-entitlement.md](../../database/03-passenger-identity-entitlement.md) | Bảng và mục 6 |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Ngưỡng 60 tuổi và hộ nghèo |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-PAX-01 | Hệ thống phải lưu một hồ sơ hành khách, giấy tờ của người đó, danh mục đối tượng, và lần gán đối tượng còn hiệu lực. | P0 | 03 §4, P0 | Xem xét migration |
| UP-PAX-02 | Hệ thống phải cho một hồ sơ gắn với nhiều nhất một tài khoản đăng nhập. | P0 | 03 §5 | Test |
| UP-PAX-03 | Job (hoặc lệnh demo) phải cấp `FREE_ELDERLY` khi người đủ 60 tuổi theo ngày sinh. Đóng `FREE_CHILD_UNDER6` chỉ khi mã đó có trong seed (giấy / sau demo). | P0 | 03 §6.1 | Test |
| UP-PAX-04 | Hệ thống phải có đối tượng hộ nghèo `FREE_POOR`. | P0 | 00 §1 | Xem xét seed |
| UP-PAX-05 | Hệ thống phải cho vé lượt không định danh: `PassengerId` trên vé và trên chuyến được để trống. | P0 | 03 §6.3 | Test |
| UP-PAX-06 | Hết hạn ưu đãi sinh viên không thu hồi vé tháng đã mua. Lần mua sau dùng giá mới. | P0 | 03 §6.2 | Test |
| UP-PAX-07 | Số giấy tờ lưu **hash** để tra và **4 số cuối** để che khi hiển thị. P0 không lưu bản mã hóa AES; không lưu SĐT trên `tblPassenger` (email login ở `tblUserAccount`). | P0 | 03 §6.3 | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblPassenger`, `tblPassengerIdentity`, `tblEntitlementType`, `tblPassengerEntitlement` | Ghi | Có |
| Người giám hộ, đồng ý, file minh chứng | — | Giấy |

### 3.2 Thuộc tính chất lượng

Tra giá và đếm thẻ miễn phí chỉ cần đọc bảng gán đối tượng, không tính lại tuổi mỗi lần.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-PAX-03 | Ngày sinh đúng mốc 60 tuổi | Có `FREE_ELDERLY` còn hiệu lực |
| UP-PAX-03 | Người 59 tuổi | Chưa có `FREE_ELDERLY` |
| UP-PAX-05 | Bán vé lượt tại quầy không có hồ sơ | Vé vẫn phát hành, `PassengerId` trống |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

[Q10] «người dùng vé tháng» trong công thức vé miễn phí gồm những nhóm nào. Ảnh hưởng phần của Kiên. Chưa trả lời ở đây.

### 5.2 Ngoài phạm vi

Hồ sơ người giám hộ. Consent. Evidence file. AES giấy tờ, phone/email trên passenger, issuer/reviewer entitlement. Seed demo tối thiểu: `FREE_ELDERLY`, `FREE_POOR`, `PRIORITY_STUDENT`.
