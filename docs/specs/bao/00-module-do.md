# Module ĐO — ai đi, đi đâu, bao xa

| Mục | Giá trị |
|---|---|
| Người phụ trách | Bảo |
| Ngày chốt phân công | 11/10/2026 |
| Tinh gọn schema | 26/10/2026 |
| Trạng thái | `DRAFT` |
| Chương báo cáo | `docs/report/02-bao.md`. Bảo cũng chấp bút `01-mo-dau.md` và `06-ket-luan.md` |
| Giao diện với module khác | [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

## 1. Module này làm gì trong bài toán bù trừ

Công thức DTi chia tiền theo số lần lên `aᵢ` và cự ly `bᵢ` trên từng tuyến ([08 §1](../../database/08-revenue-clearing.md)). Module này tạo ra hai số đó.

Module này đưa cho phần chia của Kiên / phân bổ của Tuấn Anh:

- Chuyến đã ghép (`tblRide`): cự ly mét, nhà vận hành snapshot, cước vé lượt (`FareAmountVnd`).
- `RideQuery` **không** trả `FareWeightMilli` — Tuấn Anh tính trọng số từ `DistanceM` + mode qua `FareWeightRate`.

Cảnh báo gian lận (`IMPOSSIBLE_TRAVEL`) nằm ở đây. AI không ghi tiền.

## 2. SRS và tài liệu

| SRS | Nội dung | Thiết kế bảng |
|---|---|---|
| [srs-02-mang-luoi.md](srs-02-mang-luoi.md) | Tổ chức, tuyến, điểm dừng, Vành đai 1, thiết bị | [02-organization-network.md](../../database/02-organization-network.md) |
| [srs-03-hanh-khach.md](srs-03-hanh-khach.md) | Hồ sơ, giấy tờ (hash + last4), đối tượng ưu đãi | [03-passenger-identity-entitlement.md](../../database/03-passenger-identity-entitlement.md) |
| [srs-07-chuyen-di.md](srs-07-chuyen-di.md) | Lần quẹt, ghép chuyến, tạm giữ và hoàn, miễn Vành đai 1 | [07-afc-events-rides.md](../../database/07-afc-events-rides.md) |
| [srs-10b-canh-bao-gian-lan.md](srs-10b-canh-bao-gian-lan.md) | Hai lần quẹt không thể đi kịp | [10-ai.md](../../database/10-ai.md) §4.3 |

## 3. Bảng P0 (13) — đã tinh gọn cột

Mỗi bảng catalog ≤ 8 cột nghiệp vụ (+ audit chuẩn ghi chung). `tblRide` ngoại lệ ~12 cột.

| Nhóm | Bảng |
|---|---|
| Mạng | `tblOrganization`, `tblRoute` (+ `OrganizationId`), `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice` |
| Hành khách | `tblPassenger`, `tblPassengerIdentity`, `tblEntitlementType`, `tblPassengerEntitlement` |
| Đi xe | `tblTapEvent`, `tblRide` |
| AI | `tblFraudAlert` |

## 4. Giao diện

| Cung cấp | Cho ai |
|---|---|
| `NetworkQuery` | Kiên, chính module này — cự ly, zone, `Route.OrganizationId` |
| `Entitlement` | Tuấn Anh |
| `RideQuery` | Kiên, Tuấn Anh — không `FareWeightMilli` |

| Dùng | Của ai |
|---|---|
| `FareQuote`, `FareWeightRate` | Tuấn Anh |
| `Wallet`, `FareMedium`, `TicketLifecycle` | Tuấn Anh |
| `AuthZ` | Kiên |

## 5. Phần khó của module

- Ghép lần quẹt thành chuyến (UP-RIDE-01).
- Idempotent device + seq + ngày (UP-RIDE-02).
- Buýt: hold / release / quên xuống `MISSED_OUT` (UP-RIDE-04..06).
- Vé thời gian: chỉ check hạn; tap-out không trừ ví (UP-RIDE-03).
- Miễn RING1 (UP-RIDE-07).
- Variant mới khi đổi điểm dừng (UP-NET-04).
- Giấy tờ: hash + 4 số cuối (UP-PAX-07).

## 6. Màn hình

| Màn hình | Người dùng |
|---|---|
| Đăng ký hồ sơ và đối tượng | Hành khách, điện thoại |
| Cổng soát vé | Người demo, máy tính |
| Danh sách cảnh báo | Nhân viên giám sát |

## 7. Bài kiểm tra bắt buộc

| Bài | Kết quả đúng | Nguồn |
|---|---|---|
| Buýt điện tử 6 km | Giữ = cước đến cuối tuyến. Hoàn = giữ − (3.000 + 450×6). Quên xuống → không hoàn | [00 §5](../../database/00-danh-gia-va-pham-vi.md) |
| Vé tháng còn hạn, quẹt xuống | Số dư không đổi. Có chuyến | [srs-07](srs-07-chuyen-di.md) UP-RIDE-03 |
| Người đúng mốc 60 tuổi | Có `FREE_ELDERLY` còn hiệu lực | [srs-03](srs-03-hanh-khach.md) UP-PAX-03 |

## 8. Lịch

| Tuần | Việc |
|---|---|
| 09–15/10 | Migration (đã có; tinh gọn 26/10). Seed tuyến / điểm |
| 16–22/10 | Hành khách, API quẹt (ví giả nếu cần) |
| 23–29/10 | Hold/release, RING1, `RideQuery` |
| 30/10–06/11 | Màn hình cổng + đăng ký; cảnh báo gian lận |
| 07–13/11 | Demo nhóm; viết `02-bao.md` |
| 14–20/11 | Chạy lại bài kiểm tra; chốt mở đầu / kết luận |

## 9. Câu hỏi còn mở

| Mã | Câu hỏi | Trả lời |
|---|---|---|
| Q8 | Vé thời gian quên quẹt ra thì `b` lấy thế nào | |
| Q9 | Bao nhiêu ngày cho dữ liệu trễ | |
| Q10 | Nhóm nào là «người dùng vé tháng» | |
| Q11 | Demo có trả theo lượt bằng ví khi đi buýt không | |
| Q12 | Seed có mấy tổ chức | 17/10: năm tổ chức (srs-01) |
| — | Ngưỡng «không thể đi kịp» của cảnh báo | |

## 10. Ngoài phạm vi / đã cắt khỏi P0 code (tinh gọn 26/10/2026)

Xe, ca chạy, chứng chỉ thiết bị, GPS, clock/heartbeat, `tblRouteOperator`, raw event, blacklist, khóa ngày, giám hộ, consent, evidence, AES giấy tờ, phone trên passenger, `FareWeightMilli` / `ReleasedAmountVnd` trên ride, RiskScore/ModelId fraud, `tblFraudAlertRide`.
