Trạng thái dán: Chưa khớp spec (chưa có `approve 4`; xem chương 3 mục 3.4 và 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm màn duyệt hồ sơ của nhân viên
Người phụ trách: Tuấn Anh
Mã Jira: UNI-97 (lát đăng ký miễn giảm, 10/12/2026)
Nguồn tham chiếu: `.vibe/UNI-97/SPECS.md` mục 4.16 đến 4.18 (Q109 đến Q137); `.vibe/UNI-97/PLAN.md` mục 16 đến 18; `docs/database/03-passenger-identity-entitlement.md`; `docs/database/06-ticket-sales.md`

# Chương 2 — Phân tích và thiết kế: đăng ký miễn giảm, mua vé khi chờ duyệt, duyệt từng phần

## 2.1. Tác nhân và yêu cầu

| Tác nhân | Việc cần làm |
|---|---|
| Hành khách | Đăng ký đối tượng ưu tiên, thoát rồi vào lại, mua vé khi chờ duyệt, nộp lại phần bị từ chối |
| Nhân viên duyệt hồ sơ (`ENTITLEMENT:REVIEW`) | Chấm ba phần của hồ sơ, duyệt hoặc từ chối |
| Hệ thống | Giữ nháp, tự duyệt căn cước bằng eKYC, chép phần Đạt sang hồ sơ nộp lại |

## 2.2. Quy tắc nghiệp vụ

| # | Quy tắc | Nguồn |
|---|---|---|
| R1 | Nháp lưu trên trình duyệt, khóa theo tài khoản, hạn 7 ngày, xóa khi nộp xong, khi đăng xuất, hoặc khi server đã có hồ sơ | SPECS Q109, Q115 |
| R2 | Hồ sơ đã nộp (`PENDING`) không rút, không sửa. Màn chỉ có trạng thái và nút "Về trang chủ"; chi tiết mở bằng nút con mắt | Q112, Q131 |
| R3 | Hồ sơ `PENDING` không chặn mua vé. Giá phổ thông lấy từ API. Thông báo ngắn, không hứa hoàn | Q110, Q113 |
| R4 | Hồ sơ `FREE_*` đã `APPROVED`: không mua vé (409 `ACTIVE_FREE_ENTITLEMENT_EXISTS`). Hồ sơ `PRIORITY_*` đã `APPROVED`: mua giá ưu tiên | Q111 |
| R5 | Căn cước eKYC tự duyệt ở mọi luồng khi số đọc khớp số nhập và còn hạn. Người từ 60 tuổi chờ nhân viên | Q134, Q102 |
| R6 | Nhân viên chấm từng phần: căn cước (chỉ khi còn `PENDING`), giấy tờ minh chứng, ảnh khuôn mặt. Mỗi phần Không đạt có ghi chú riêng, bắt buộc, tối đa 300 ký tự | Q125, Q127 |
| R7 | Duyệt khi mọi phần Đạt, và duyệt luôn căn cước đang `PENDING`. Từ chối khi có ít nhất một phần Không đạt | Q125, Q130 |
| R8 | Phần Không đạt: khách nộp lại. Phần không bị từ chối được server chép sang hồ sơ mới | Q129 |
| R9 | `IdentityReviewServiceImpl.reject` từ chối luôn các hồ sơ miễn giảm `PENDING` của khách, để khách không kẹt ở màn chờ. Quy tắc này chỉ có ở mức service: server không có đường HTTP `/identities`, và màn duyệt căn cước riêng không dùng (căn cước được chấm ngay trong khung Căn cước của hồ sơ) | Q123, Q136 |
| R10 | Nhân viên chỉ tải được ảnh căn cước khi hồ sơ đang `PENDING`. Hồ sơ đã quyết định thì 404 `EVIDENCE_NOT_FOUND`; căn cước `REJECTED` không bao giờ được trả. Mỗi lần tải ghi một dòng `tblSystemLog` (nhân viên, hồ sơ, mặt ảnh) | Q133, Q135 |
| R11 | Nộp lại giữ giấy tờ cũ: server chép nguyên ghi chú đối chiếu và hạn của giấy tờ đã Đạt, không kiểm lại. Nhân viên so sánh bằng mắt. Nếu gửi giấy tờ mới cùng `reuseFromEntitlementId` thì vẫn phải gửi đủ thông tin liên hệ | Q129, Q137 |
| R12 | Màn nhân viên chỉ xin ảnh căn cước khi căn cước là `APPROVED` hoặc `PENDING` | Q133 |

Bảng 2.1. Quy tắc

## 2.3. Luồng xử lý

1. Khách vào đăng ký: server có hồ sơ `PENDING` thì hiện màn chờ; có nháp thì mở thẳng màn xác nhận; còn lại bắt đầu từ bước căn cước.
2. Khách nộp: căn cước (eKYC), minh chứng, ảnh khuôn mặt. Hồ sơ vào `PENDING`.
3. Nhân viên mở hồ sơ, chấm ba phần. Đạt hết thì duyệt, có phần Không đạt thì từ chối kèm ghi chú từng phần.
4. Khách bị từ chối vào lại: chỉ các bước bị Không đạt mở ra, đầu bước có ghi chú của nhân viên. Màn xác nhận ghi các phần còn lại là "Đã đạt".
5. Khách nộp lại: server tạo hồ sơ mới và chép file không bị từ chối (tham số `reuseFromEntitlementId`). Khi duyệt, server bỏ qua file đã xóa mềm.
6. Nộp dở: nếu hồ sơ đã có trên server mà ảnh khuôn mặt chưa tới (mạng lỗi giữa chừng), lần vào lại chỉ hỏi ảnh khuôn mặt còn thiếu, không bắt nộp lại từ đầu (`recoverFaceFor` trong `EntitlementRegistrationFlow.tsx`; lỗi R2 của `REVIEW.md`, đã sửa).

## 2.4. Dữ liệu

| Bảng | Thay đổi |
|---|---|
| `tblEntitlementEvidence` | Thêm `ReviewStatus` (`ACCEPTED`, `REJECTED`, cho phép rỗng) và `RejectReason` (varchar(300)); migration V58. Không xóa hay đổi tên cột nào |
| `tblPassengerIdentity` | Giữ nguyên; `ReviewStatus`, `RejectReason` đã có dùng cho phần căn cước |
| `tblPassengerEntitlement` | Giữ nguyên; `RejectReason` ghi các ghi chú nối lại, cắt ở 300 ký tự |

Bảng 2.2. Dữ liệu

## 2.5. Câu chữ cho khách

Các màn chỉ có tiêu đề, ảnh và nút. Chỉ màn thông báo có câu giải thích: "Hồ sơ đang chờ duyệt", "Hồ sơ của bạn đang chờ duyệt. Vé mua bây giờ tính giá phổ thông.", "Nhân viên yêu cầu nộp lại phần này".

## 2.6. Điểm chưa chốt

- Hướng phát triển: đọc chip căn cước bằng NFC trên app `mobile/`. Dữ liệu trên chip có chữ ký điện tử nên có thể bỏ bước nhân viên xem lại căn cước. Chưa có nguồn pháp lý về việc đọc chip, nên chưa xây.
- Căn cước bị từ chối ở khung Căn cước gửi hai thông báo cho khách: một từ phần căn cước (`IDENTITY_REVIEWED`) và một từ hồ sơ (`ENTITLEMENT_REVIEWED`). Mức Nit, chưa sửa (R13 của `REVIEW.md`).
- Số hiệu văn bản làm căn cứ cho việc duyệt từng phần: chưa có, đây là lựa chọn thiết kế.

## Tài liệu tham chiếu

[1] `.vibe/UNI-97/SPECS.md`, mục 4.16 đến 4.18.
[2] `docs/database/03-passenger-identity-entitlement.md`, mục 4.6.
