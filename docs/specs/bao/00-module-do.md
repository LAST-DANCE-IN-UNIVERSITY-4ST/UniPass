# Module ĐO — ai đi, đi đâu, bao xa

| Mục | Giá trị |
|---|---|
| Người phụ trách | Bảo |
| Ngày chốt phân công | 11/10/2026 |
| Trạng thái | `DRAFT` |
| Chương báo cáo | `docs/report/02-bao.md`. Bảo cũng chấp bút `01-mo-dau.md` và `06-ket-luan.md` |
| Giao diện với module khác | [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

## 1. Module này làm gì trong bài toán bù trừ

Công thức DTi chia tiền theo số lần lên `aᵢ` và cự ly `bᵢ` trên từng tuyến ([08 §1](../../database/08-revenue-clearing.md)). Module này tạo ra hai số đó.

Module này đưa cho phần chia của Kiên:

- Chuyến đã ghép từ lần quẹt lên và quẹt xuống, cự ly tính bằng mét theo cự ly tích lũy trên tuyến (UP-NET-05).
- Nhà vận hành của tuyến, chụp lại lúc đi. Đổi danh mục sau không đổi chuyến cũ (UP-NET-03, UP-RIDE-08).
- Cước vé lượt của từng chuyến, để ghi thẳng cho tuyến đã đi (UP-CLR-02).

Cảnh báo gian lận cũng nằm ở đây. Lần quẹt giả làm sai `aᵢ` và `bᵢ`.

## 2. SRS và tài liệu

| SRS | Nội dung | Thiết kế bảng |
|---|---|---|
| [srs-02-mang-luoi.md](srs-02-mang-luoi.md) | Tổ chức, tuyến, điểm dừng, Vành đai 1, thiết bị | [02-organization-network.md](../../database/02-organization-network.md) |
| [srs-03-hanh-khach.md](srs-03-hanh-khach.md) | Hồ sơ, giấy tờ, đối tượng ưu đãi, mốc 60 và 6 tuổi | [03-passenger-identity-entitlement.md](../../database/03-passenger-identity-entitlement.md) |
| [srs-07-chuyen-di.md](srs-07-chuyen-di.md) | Lần quẹt, ghép chuyến, tạm giữ và hoàn, miễn Vành đai 1 | [07-afc-events-rides.md](../../database/07-afc-events-rides.md) |
| [srs-10b-canh-bao-gian-lan.md](srs-10b-canh-bao-gian-lan.md) | Hai lần quẹt không thể đi kịp | [10-ai.md](../../database/10-ai.md) |

## 3. Bảng P0 (14)

| Nhóm | Bảng |
|---|---|
| Mạng | `tblOrganization`, `tblRoute`, `tblRouteOperator` (UNI-58 Q1), `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice` |
| Hành khách | `tblPassenger`, `tblPassengerIdentity`, `tblEntitlementType`, `tblPassengerEntitlement` |
| Đi xe | `tblTapEvent`, `tblRide` |
| AI | `tblFraudAlert` |

## 4. Giao diện

| Cung cấp | Cho ai |
|---|---|
| `NetworkQuery` | Kiên, chính module này |
| `Entitlement` | Tuấn Anh |
| `RideQuery` | Kiên, Tuấn Anh |

| Dùng | Của ai |
|---|---|
| `FareQuote`, `FareWeightRate` | Tuấn Anh |
| `Wallet`, `FareMedium`, `TicketLifecycle` | Tuấn Anh |
| `AuthZ` | Kiên |

## 5. Phần khó của module

- Ghép lần quẹt thành chuyến. Một chuyến có một lần lên và không hoặc một lần xuống (UP-RIDE-01).
- Gửi lại cùng thiết bị, cùng số thứ tự, cùng ngày vận hành không tạo thêm lần quẹt (UP-RIDE-02).
- Buýt điện tử: tạm giữ đến cuối tuyến, hoàn phần thừa, quên quẹt xuống thì không hoàn (UP-RIDE-04..06).
- Vé thời gian: quẹt lên chỉ kiểm tra hạn, quẹt xuống không trừ ví, chuyến vẫn lưu để chia DTi (UP-RIDE-03).
- Miễn cước khi điểm lên trong Vành đai 1 (UP-RIDE-07).
- Biến thể lộ trình mới khi đổi điểm dừng. Không sửa cự ly của biến thể đã có chuyến (UP-NET-04).
- Số giấy tờ mã hóa, hash để tra, che khi hiển thị (UP-PAX-07).

## 6. Màn hình

| Màn hình | Người dùng |
|---|---|
| Đăng ký hồ sơ và đối tượng | Hành khách, điện thoại |
| Cổng soát vé: chọn tuyến, điểm, chiều; quét QR; ô dán chuỗi khi camera lỗi | Người demo, máy tính |
| Danh sách cảnh báo | Nhân viên giám sát |

Màn hình cổng theo [02-cong-nghe-va-demo.md](../architecture/02-cong-nghe-va-demo.md) §4.

## 7. Bài kiểm tra bắt buộc

| Bài | Kết quả đúng | Nguồn |
|---|---|---|
| Buýt điện tử 6 km | Giữ = cước đến cuối tuyến giả lập. Hoàn = giữ − (3.000 + 450×6). Quên xuống thì hoàn = 0 | [00 §5](../../database/00-danh-gia-va-pham-vi.md) |
| Vé tháng còn hạn, quẹt xuống | Số dư không đổi. Có chuyến | [srs-07](srs-07-chuyen-di.md) UP-RIDE-03 |
| Người đúng mốc 60 tuổi | Có `FREE_ELDERLY` còn hiệu lực | [srs-03](srs-03-hanh-khach.md) UP-PAX-03 |

## 8. Lịch

| Tuần | Việc |
|---|---|
| 09–15/10 | Migration bảng của mình. Seed tuyến buýt, tuyến metro, 8–12 điểm có `ZoneCode`. Logic ghép chuyến trên dữ liệu giả |
| 16–22/10 | Hành khách và job mốc 60/6 tuổi. API quẹt dùng ví giả |
| 23–29/10 | Nối ví thật của Tuấn Anh: tạm giữ, hoàn, quên xuống. Vành đai 1. `RideQuery` cho Kiên |
| 30/10–06/11 | Màn hình đăng ký và cổng soát vé. Cảnh báo gian lận |
| 07–13/11 | Chạy hết đường demo cùng nhóm. Viết `02-bao.md`, bản nháp `01-mo-dau.md` |
| 14–20/11 | Chạy lại bài kiểm tra. Chốt `01-mo-dau.md` và `06-ket-luan.md` |

## 9. Câu hỏi còn mở

| Mã | Câu hỏi | Trả lời |
|---|---|---|
| Q8 | Vé thời gian quên quẹt ra thì `b` lấy thế nào | **UNI-58 Q4:** (1) ví buýt `EXIT_INFERRED`: `DistanceM` = cự ly hold (lên→terminal). (2) vé tháng: **(c)** demo không suy luận quên xuống (chuyến `OPEN`, không vào DTi). (3) miễn phí / RING1 giống (2) |
| Q9 | Bao nhiêu ngày cho dữ liệu trễ | **UNI-58 Q15 (a):** demo không nhận tap muộn; không code grace days |
| Q10 | Nhóm nào là «người dùng vé tháng» | **UNI-58 Q16 (a):** designed, not built — không chốt cohort đợt này |
| Q11 | Demo có trả theo lượt bằng ví khi đi buýt không | **UNI-27 + UNI-58 Q6 (a):** có ví (buýt/metro); không tiền mặt / không vé lượt quầy |
| Q12 | Seed có mấy tổ chức | Đã trả 17/10/2026: năm tổ chức (xem srs-01 §3.3). **UNI-58 Q1 (a):** thêm `tblRouteOperator` vào P0 |
| — | Ngưỡng «không thể đi kịp» của cảnh báo | **UNI-58 Q7 (d):** chưa gắn số; cấm hard-code; task fraud hỏi lại |

## 10. Ngoài phạm vi

Xe, ca chạy, chứng chỉ thiết bị, tài khoản ngân hàng, người giám hộ, consent, sự kiện thô, danh sách chặn, khóa ngày vận hành, tự khóa thẻ.
