# Phân công báo cáo UniPass

Ba người, ba phần. Cả nhóm nộp **một** báo cáo. Hạn **20/11/2026**. Chỉ code khoảng 39 bảng ở [phạm vi P0](../database/00-danh-gia-va-pham-vi.md).

Mỗi người viết và code phần của mình. Bảo giữ hai trang chung: mở đầu và kết luận. Tuấn Anh và Kiên đọc hai trang đó và sửa câu thuộc phần mình.

## Vì sao chia như dưới đây

Bài toán lõi là bù trừ doanh thu. Khách trả tiền một lần, rồi số tiền đó được chia cho nhiều nhà vận hành theo DTi và qua hai cấp duyệt ([08](../database/08-revenue-clearing.md)).

Phân công đổi ngày 11/10/2026. Bản cũ dồn quẹt thẻ, bù trừ, AI và cả ba bài kiểm tra vào một người. Bản mới chia theo ba khâu của dòng tiền. Mỗi người có một khâu, một phần khó, và một bài kiểm tra bắt buộc:

```text
THU (Tuấn Anh) ──► ĐO (Bảo) ──► PHÂN BỔ DTi (Tuấn Anh) ──► KỲ, SAO KÊ, DUYỆT (Kiên)
```

Ngày 26/10/2026 phần bù trừ chia đôi giữa Tuấn Anh và Kiên, theo chỗ nối tự nhiên của dữ liệu:

- **Tuấn Anh** giữ khâu *phân bổ*. Giá đã trả, bảng giá và ngày hiệu lực của vé đều nằm ở module Thu, nên người làm Thu chia luôn giá vé thành các dòng theo tuyến và theo tháng. Phần này cần chuyến đi của Bảo (`RideQuery`).
- **Kiên** giữ khâu *kỳ, sao kê và duyệt*, cộng đăng nhập và phân quyền. Kiên đọc các dòng phân bổ qua `PassAllocation`, thêm vé lượt, gom sao kê, rồi cho hai cấp duyệt. Bù trừ không có dòng tiền mặt (Q11, 30/10/2026).

Bảo giữ nguyên module Đo.

**Đổi ngày 16/11/2026 (UNI-90, câu Q25, theo lời người vận hành):** Tuấn Anh đảm nhận module Đo (tuyến, điểm dừng, quẹt vào, quẹt ra, chuyến đi). Bảo chỉ còn phần xác minh (xác thực căn cước, duyệt đối tượng miễn giảm), màn staff thống kê quẹt vào quẹt ra và tìm chuyến đi. Câu Q26 cùng ngày: Bảo giữ thêm phần hành khách và đối tượng miễn giảm, cảnh báo gian lận, và màn tìm tuyến, điểm dừng cho khách.

**Đổi ngày 02/12/2026 (UNI-97, câu Q3 a, theo lời người vận hành):** phần cảnh báo gian lận (luật, chấm điểm AI UniPass Guard, registry model, màn duyệt cảnh báo và màn AI) do Tuấn Anh làm. Bảo giữ các phần còn lại của Đo và Xác minh như ở Q25, Q26. `TapRideScenarioTest` T8 của Bảo đổi theo: quẹt lặp không còn sinh cảnh báo lúc quẹt (UNI-97 Q44 a). **Cần báo Bảo.**

Chi tiết từng module ở `docs/specs/<người>/00-module-*.md`. Giao diện giữa ba module: [03-giao-dien-module.md](../specs/architecture/03-giao-dien-module.md).

## Báo cáo gồm những file nào

| File | Nội dung | Người viết |
|---|---|---|
| `00-phan-cong.md` | File này | Cả nhóm |
| `nghiep-vu-thu-va-do.md` | Nghiệp vụ Thu và Đo, một tuần đi lại của một khách làm ví dụ, hai module nối nhau ở đâu | Tuấn Anh |
| `01-mo-dau.md` | Bài toán, mục tiêu, phạm vi đến 20/11 | Bảo chấp bút |
| `02-bao.md` | Module Đo: tuyến, hành khách, quẹt thẻ, chuyến, cảnh báo gian lận | Bảo |
| `03-tuan-anh.md` | Module Thu: giá, ví, bán vé, khóa chống gửi trùng, gợi ý vé, phân bổ DTi | Tuấn Anh |
| `04-kien.md` | Module Chia & Duyệt: đăng nhập và phân quyền, kỳ, sao kê, duyệt | Kiên |
| `05-kiem-thu.md` | Cách kiểm tra | Mỗi người thêm hàng của mình |
| `06-ket-luan.md` | Demo làm được gì, phần để trên giấy | Bảo chấp bút |

Chi tiết bảng vẫn nằm ở `docs/database/`. Trang báo cáo chỉ kể phần đó dùng để làm gì, không chép lại từng cột. Mỗi chương nói rõ phần của mình đưa số nào vào bù trừ.

## Tuấn Anh — Thu và phân bổ: tiền vào, rồi chia theo tuyến

Hệ thống tính giá, giữ ví, bán vé, và không thu tiền hai lần. Sau đó nó chia giá vé thời gian thành các dòng theo tuyến và theo tháng. Kiên nhận các dòng chia từ đây. Hàm đánh dấu phân bổ đã vào kỳ của `PassAllocation` cũng do Tuấn Anh viết (Q81, 30/10/2026).

Module: [00-module-thu.md](../specs/tuan-anh/00-module-thu.md).

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Giá vé | [04-fare-product-catalog.md](../database/04-fare-product-catalog.md), [srs-04](../specs/tuan-anh/srs-04-gia.md) | Ga 1 → ga 2 tuyến 2A = 8.595đ. Ga 1 → ga 12 = 18.625đ. Buýt 1 km tiền mặt = 4.000đ |
| Ví và thẻ | [05-account-wallet.md](../database/05-account-wallet.md), [srs-05](../specs/tuan-anh/srs-05-vi.md) | Một tài khoản chỉ một thẻ đang dùng. Sổ cái không sửa dòng cũ |
| Bán vé và đăng ký thẻ cứng | [06-ticket-sales.md](../database/06-ticket-sales.md), [srs-06](../specs/tuan-anh/srs-06-ban-ve.md) | Mua vé tháng ưu tiên đúng 250.000đ. Có hồ sơ xin thẻ cứng |
| Khóa chống gửi trùng | `tblIdempotencyKey` trong [11-system-audit.md](../database/11-system-audit.md) | Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần |
| Gợi ý vé | [10-ai.md](../database/10-ai.md), [srs-10a](../specs/tuan-anh/srs-10a-goi-y-ve.md) | Gợi ý dựa trên các chuyến đã đi. Máy không ghi số tiền |
| Chia DTi | [08-revenue-clearing.md](../database/08-revenue-clearing.md) §4.4, [srs-08](../specs/kien/srs-08-bu-tru.md) UP-CLR-03..05 | Vé 300.000đ chia thành 216.585 + 83.415. Vé 500.000đ chia thành 209.924 + 290.076. Tổng dòng bằng giá vé |
| Vé nằm hai tháng | [08-revenue-clearing.md](../database/08-revenue-clearing.md) §4.3, [srs-08](../specs/kien/srs-08-bu-tru.md) UP-CLR-09..11 | Vé tháng 500.000đ kích hoạt 15/10: tháng 10 = 283.333, tháng 11 = 216.667. Chuyến thuộc đúng cửa sổ |
| Docker Compose cho demo | [02-cong-nghe-va-demo.md](../specs/architecture/02-cong-nghe-va-demo.md) | Một máy chạy được Postgres, API, web |

Không code trong phần này: ma trận ga, mô phỏng đổi giá, ca bán riêng, lịch sử gắn thẻ.

Ngày 05/11/2026 (UNI-75), theo yêu cầu của người dùng, Tuấn Anh làm hộ hai việc ngoài phần Thu, không đổi chủ bảng: `GET /rides/mine` (lịch sử chuyến đi hành khách tự xem, đọc `tblRide` — bảng do **Bảo** sở hữu) và màn hình lập lịch/chọn bước chạy phân bổ `/settlement` (UI gọi API `SettlementRunController` có sẵn của **Kiên**, không thêm cron thật). Thêm nút hủy vé đã mua (`POST /passenger-tickets/{id}/cancel`, hoàn 100% qua `Payment`/`LedgerEntry` sẵn có) và PIN ví kiểu MoMo (bảng mới `tblWalletPin`, thuộc Thu). Chi tiết: `.vibe/UNI-75/SPECS.md` Q5–Q9.

Ngày 10/11/2026 (UNI-79), theo yêu cầu của người dùng, anhnt9 (Thu) làm hộ thêm: (a) phần **hiển thị** màn bù trừ và sao kê của **Kiên** (ngày tháng, số tiền, dòng thời gian, khoá i18n trùng), không đổi logic tính hay duyệt; (b) **bản đồ tuyến và chuyến đi** của **Bảo** (`features/gate/**`, `features/ride/**`), thêm toạ độ điểm lên/xuống vào `GET /rides/mine`, và cập nhật dữ liệu ga thật trong `NetworkDemoSeeder` (không đổi cột, ghi nhật ký ở `docs/database/02-organization-network.md` §7). Không đổi chủ bảng. Chi tiết: `.vibe/UNI-79/SPECS.md`.

Ngày 11/11/2026 (UNI-80), theo yêu cầu của người dùng, anhnt9 (Thu) làm hộ thêm các phần của **Bảo** (Đo) liên quan đến lịch sử chuyến và tra cứu chuyến: (a) `GET /rides/mine` nhận thêm bộ lọc `from`, `to`, `mode`, `q` (`RideController`, `RideHistoryService`, `RideHistoryServiceImpl`, `RideJdbcRepository`, `domain/ride/RideHistoryFilter`), không đổi bảng `tblRide`; (b) màn hình: `RideHistoryList`, `RideHistoryFilters`, `rideFilter.ts`, `PublishedTimetable` và `RouteExplorer` (nhận ô tìm và loại xe từ ngoài), cùng trang `/trips` gộp tìm chuyến, lịch sử và gợi ý. Logic ghi chuyến, ghép quẹt và cước vẫn thuộc Bảo. Chi tiết ở `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-80-loc-lich-su-chuyen-di.md`.

## Bảo — Đo: ai đi, đi đâu, bao xa

Hệ thống biết tuyến, điểm dừng, khách thuộc đối tượng nào. Khách quẹt lên thì giữ cước, quẹt xuống thì hoàn phần thừa. Mỗi chuyến cho ra số lần lên và cự ly mà DTi dùng.

Module: [00-module-do.md](../specs/bao/00-module-do.md).

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Tuyến, điểm dừng, thiết bị | [02-organization-network.md](../database/02-organization-network.md), [srs-02](../specs/bao/srs-02-mang-luoi.md) | Có 1 tuyến buýt, 1 tuyến metro, 8–12 điểm dừng, điểm nào trong Vành đai 1 thì ghi được |
| Hành khách và ưu đãi | [03-passenger-identity-entitlement.md](../database/03-passenger-identity-entitlement.md), [srs-03](../specs/bao/srs-03-hanh-khach.md) | Một khách có một hồ sơ. Người từ 60 tuổi và hộ nghèo được đánh dấu đúng đối tượng |
| Quẹt và chuyến đi | [07-afc-events-rides.md](../database/07-afc-events-rides.md), [srs-07](../specs/bao/srs-07-chuyen-di.md) | Buýt 6 km: giữ cước đến cuối tuyến, xuống xe thì trả phần thừa. Quên xuống thì không trả |
| Một cảnh báo gian lận | [10-ai.md](../database/10-ai.md), [srs-10b](../specs/bao/srs-10b-canh-bao-gian-lan.md) | Hai lần quẹt không thể đi kịp thì có cảnh báo. Máy không ghi số tiền |

Không code trong phần này: xe, ca chạy, người giám hộ, sự kiện thô, danh sách chặn, khóa ngày.

## Kiên — Chia & Duyệt: tiền ra

Nhân viên đăng nhập đúng vai trò. Cuối kỳ, Kiên nhận các dòng phân bổ của Tuấn Anh, thêm vé lượt, gom thành sao kê từng tổ chức, và cho qua hai cấp duyệt.

Module: [00-module-chia.md](../specs/kien/00-module-chia.md).

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Đăng nhập và phân quyền | [01-iam-rbac.md](../database/01-iam-rbac.md), [srs-01](../specs/kien/srs-01-dang-nhap.md) | Nhân viên đăng nhập bằng mật khẩu và OTP, đúng vai trò mới vào được chức năng của vai trò đó. Admin tổ chức tạo nhân viên và gán vai trò. Hành khách đăng ký bằng email. Kế toán nhà vận hành chỉ thấy tổ chức mình |
| Kỳ và dòng kỳ | [08-revenue-clearing.md](../database/08-revenue-clearing.md) §6, [srs-08](../specs/kien/srs-08-bu-tru.md) UP-CLR-02, 12, 17..19 | Kỳ nhận dòng phân bổ của Tuấn Anh và vé lượt. Mỗi tháng một kỳ thường. Tổng dòng của tổ chức khớp tổng phân bổ |
| Sao kê và nhà vận hành xác nhận | [08-revenue-clearing.md](../database/08-revenue-clearing.md), [srs-08](../specs/kien/srs-08-bu-tru.md) UP-CLR-13, 14, 20 | Sao kê hiện lượt và km theo tuyến. Còn sao kê chưa xác nhận thì không trình duyệt |
| Duyệt hai cấp | [08-revenue-clearing.md](../database/08-revenue-clearing.md), [srs-08](../specs/kien/srs-08-bu-tru.md) UP-CLR-06..08, 15, 16, 26..28 | Hai cấp duyệt, người phải duyệt đọc từ `tblApprovalPolicy`; kỳ có trợ giá thì Sở Tài chính cùng duyệt cấp 2. Người lập không tự duyệt. Dữ liệu đầu vào đổi thì không duyệt được. Duyệt rồi không sửa số |
| Bằng chứng khi từ chối sao kê | [08](../database/08-revenue-clearing.md) §4.14, [srs-08](../specs/kien/srs-08-bu-tru.md) UP-CLR-29 | Kế toán đính kèm PDF, PNG, JPG khi từ chối. Tệp không sửa được sau khi gửi |

Không code trong phần này: MFA riêng cho từng thao tác nhạy cảm, refresh token, vé miễn phí tháng, quỹ vé không đi, khấu trừ, chuyển khoản kho bạc, dòng tiền mặt (Q11), kỳ điều chỉnh (Q88), màn quản trị cấu hình bước duyệt (Q100d).

Ngày 30/10/2026 (UNI-55) phần của Kiên thêm 2 bảng P0 (`tblApprovalPolicy`, `tblStatementEvidence`), 1 vai trò (`FINANCE_APPROVER`), 1 tài khoản seed và các yêu cầu UP-CLR-21..29. Điểm khối lượng ở mục "Khối lượng" chưa tính lại.

Khi phần của Tuấn Anh hoặc Bảo chưa xong, Kiên seed tạm dữ liệu của họ bằng seeder bật theo biến môi trường và báo chủ bảng (Q89–Q91, 30/10/2026).

## Thu và Đo nối với nhau thế nào

Thu lo tiền. Đo lo chuyện đi lại. Một chuyến buýt cần cả hai: Đo biết khách lên ở đâu và đi bao xa, Thu biết chuyến đó giá bao nhiêu và ghi tiền vào ví. Cuối kỳ, số lần lên và số mét của Đo là đầu vào để Thu chia giá vé tháng. Trang kể từng bước bằng ví dụ: [nghiep-vu-thu-va-do.md](nghiep-vu-thu-va-do.md).

### Một chuyến buýt điện tử, từng bước

Ví dụ minh họa: điểm lên cách cuối tuyến 12 km, khách xuống sau 6 km, ví có 100.000 đồng. Công thức khóa: buýt 3.000 + 450đ/km.

| Bước | Việc | Người làm | Giao diện | Ghi vào đâu |
|---|---|---|---|---|
| 1 | Khách mở thẻ ảo, app hiện QR đổi mỗi 30 giây | Thu | `FareMedium` (cấp QR) | Không lưu QR |
| 2 | Thiết bị gửi lần quẹt lên; chặn gửi trùng bằng (thiết bị, số thứ tự, ngày) | Đo | — | `tblTapEvent` |
| 3 | Từ QR tìm ra tài khoản và thẻ; QR quá 30 giây, sai chữ ký hoặc thẻ đã khóa thì từ chối | Thu (Đo gọi) | `FareMedium` | — |
| 4 | Điểm lên thuộc `RING1`, buýt trợ giá, trong 01/07/2026–30/06/2027 thì cước 0 và dừng (không giữ cước) | Đo | `NetworkQuery` (vùng) | `tblRide` |
| 5 | Giữ cước đến cuối tuyến: 3.000 + 450 × 12 = 8.400. Thiếu số dư thì từ chối cho lên | Thu (Đo gọi) | `Wallet`, dùng `FareQuote` và `NetworkQuery` | `tblLedgerEntry` (`FARE_HOLD`) |
| 6 | Mở chuyến, lưu khoản đã giữ | Đo | — | `tblRide` (`OPEN`) |
| 7 | Khách xuống: ghép với chuyến mở, cự ly = hiệu cự ly tích lũy hai điểm (6.000 m) | Đo | `NetworkQuery` | `tblTapEvent`, `tblRide` |
| 8 | Cước thực 3.000 + 450 × 6 = 5.700. Hoàn 8.400 − 5.700 = 2.700 | Thu (Đo gọi) | `Wallet`, dùng `FareQuote` | `tblLedgerEntry` (`FARE_RELEASE`) |
| 9 | Quên xuống thì Đo đóng chuyến, cước cuối bằng khoản đã giữ. Thu **không ghi** dòng hoàn | Đo | — | `tblRide` |
| 10 | Metro: giá biết lúc vào, nên Thu ghi **một** dòng trừ (ga 1 → ga 2 = 8.595) | Thu (Đo gọi) | `Wallet` | `tblLedgerEntry` (`FARE_CHARGE`) |

Số dư luôn bằng tổng các dòng sổ: 100.000 − 8.400 + 2.700 = 94.300.

### Một vé tháng, từ lúc mua đến lúc chia

| Bước | Việc | Người làm | Giao diện |
|---|---|---|---|
| 1 | Tra giá theo sản phẩm, đối tượng và ngày. Khách có ưu tiên đã duyệt được giá `PRIORITY`, bằng 50% giá thường | Thu hỏi Đo | `Entitlement` |
| 2 | Chốt giá lên đơn, thanh toán, phát vé `ISSUED`. Gửi lại cùng khóa chống trùng không trừ tiền lần hai | Thu | — |
| 3 | Quẹt lần đầu: vé `ISSUED` thành `ACTIVE` | Thu (Đo gọi) | `TicketLifecycle` |
| 4 | Mỗi lần quẹt chỉ kiểm vé còn hạn, đúng tuyến. Quẹt xuống không trừ ví. Chuyến vẫn lưu | Đo | `TicketLifecycle` |
| 5 | Cuối kỳ Thu đọc chuyến của vé, tính trọng số bằng giá mở cửa và giá một km, chia giá vé theo tuyến | Thu | `RideQuery`, `FareWeightRate` |
| 6 | Thu đưa các dòng phân bổ cho Kiên; Kiên gom sao kê và cho qua hai cấp duyệt | Thu, Kiên | `PassAllocation` |

Các con số khóa của bước 5: vé 300.000đ ra 216.585 + 83.415; vé 500.000đ ra 209.924 + 290.076; vé tháng 500.000đ kích hoạt 15/10 ra 283.333 (tháng 10) và 216.667 (tháng 11).

### Mỗi người đưa gì, nhận gì

| | Tuấn Anh (Thu) | Bảo (Đo) |
|---|---|---|
| **Đưa cho người kia** | `FareQuote` (cước), `FareWeightRate` (giá mở cửa, giá một km), `Wallet` (giữ, hoàn, trừ), `FareMedium` (từ QR ra tài khoản và thẻ), `TicketLifecycle` (kiểm vé, kích hoạt vé) | `NetworkQuery` (cự ly, vùng, nhà vận hành của tuyến), `RideQuery` (chuyến trong cửa sổ), `Entitlement` (đối tượng ưu đãi còn hiệu lực) |
| **Nhận từ người kia** | `Entitlement` (chọn giá ưu tiên), `NetworkQuery` (cự ly đến cuối tuyến), `RideQuery` (chia DTi, gợi ý vé) | `FareQuote`, `FareWeightRate`, `Wallet`, `FareMedium`, `TicketLifecycle` |
| **Không được làm** | Không biết tuyến và điểm dừng; không quyết ai được miễn cước | Không tự tính cước; không ghi sổ cái; cảnh báo gian lận không ghi tiền |

Kiên nhận `PassAllocation` từ Thu, dùng `RideQuery` của Bảo cho vé lượt, và cung cấp `AuthZ` cho cả nhóm. Kiên không còn dùng `SalesQuery` (Q11, 30/10/2026).

### Dữ liệu dùng chung: một chủ, nhiều người đọc

| Dữ liệu | Chủ | Người đọc | Chỗ nối |
|---|---|---|---|
| `tblFareMedium` | Thu | Đo | `tblTapEvent.FareMediumId`, `tblRide.FareMediumId` |
| `tblLedgerEntry` | Thu | Thu, Kiên | `RideId` và ngày vận hành của chuyến (liên kết logic) |
| `tblPassengerTicket` | Thu | Đo | `tblRide.PassengerTicketId` |
| `tblPassenger`, `tblPassengerEntitlement` | Đo | Thu (qua `Entitlement`) | Chọn giá `PRIORITY` hay giá thường |
| `tblStop.ZoneCode`, `tblRouteVariantStop` | Đo | Thu (qua `NetworkQuery`) | Miễn Vành đai 1; cự ly |
| `tblFareRule` | Thu | Thu | Đo hỏi giá qua `FareQuote`, không đọc bảng |
| `tblRide` | Đo | Thu, Kiên (qua `RideQuery`) | `aᵢ` và `bᵢ` của DTi |

### Trạng thái ngày 28/10/2026

| Người | Xong (có mã và test) | Chưa làm |
|---|---|---|
| Tuấn Anh | UNI-23 danh mục giá và ba vé; UNI-24 tính cước vé lượt; UNI-25 tra giá vé thời gian theo đối tượng; UNI-26 sổ cái chỉ ghi thêm và nạp ví; UNI-27 giữ cước, hoàn phần thừa, trừ một lần; UNI-28 một thẻ đang dùng và QR 30 giây (đã commit ở nhánh `feat/UNI-28`, chờ merge) | Đơn vé, thanh toán, `TicketLifecycle`, khóa chống gửi trùng, hồ sơ thẻ cứng, gợi ý vé, phân bổ DTi, `SalesQuery`, Docker Compose, màn hình |
| Bảo | UNI-15 mạng lưới, seed demo và `NetworkQuery` ở PR #34 (chưa merge, cần chỉnh theo mục "Điểm cần chốt") | Hành khách và ưu đãi, quẹt và chuyến, `RideQuery`, cảnh báo gian lận |
| Kiên | UNI-13 đăng nhập và phân quyền (backend); UNI-14 giao diện đăng nhập; UNI-44 khung giao diện | Kỳ, sao kê, duyệt hai cấp |

### Điểm cần chốt giữa Thu và Đo

Chi tiết và lý do ở [nghiep-vu-thu-va-do.md](nghiep-vu-thu-va-do.md) mục 8. Ô trả lời để trống đến khi hai người thống nhất.

| Mã | Điểm cần chốt | Trả lời |
|---|---|---|
| T1 | Một chữ ký `NetworkQuery` cho cả hai bên (Thu đang dùng số thứ tự điểm và hàm đến cuối tuyến; PR #34 dùng mã điểm dừng) | **UNI-58 Q2 (a):** giữ SeqNo; thêm `zoneCode(stopId)`, `operatorOrganizationId(routeId, onDate)` |
| T2 | Chuyến có lưu mã dòng giá, hay chọn dòng giá theo ngày chuyến (hoàn phần thừa cần cước đúng dòng giá lúc giữ) | **UNI-58 Q8 (a):** lưu `FareRuleId` |
| T3 | Chuyến và lần quẹt có lưu biến thể lộ trình không | **UNI-58 Q9 (a):** lưu `RouteVariantId` |
| T4 | Ai tra thẻ NFC theo UID (khóa băm UID nằm ở Thu) | **UNI-58 Q10:** demo chỉ QR app; bỏ NFC |
| T5 | Tạm giữ tính từ điểm lên đến cuối tuyến, không phải cả tuyến | **UNI-58 Q3:** lên → terminal biến thể; không tap-out → không release |
| T6 | Thiết bị buýt demo phải đặt ở điểm ngoài Vành đai 1, nếu không mọi chuyến demo miễn phí | **UNI-58 Q11:** đồng ý |
| T7 | Cự ly hai điểm không dùng giá trị tuyệt đối, xuống trước điểm lên phải báo lỗi | **UNI-58 Q12 (a):** lỗi nghiệp vụ |
| T8 | `RideQuery` trả thêm phương thức của chuyến, và cách tách chuyến vé tháng khỏi vé lượt | **UNI-58 Q13:** danh sách trường đã chốt (có `ModeId`, `CoverageType`, …) — xem `nghiep-vu-thu-va-do.md` T8 |

### Quy tắc giữa hai người

- Đổi chữ ký giao diện thì báo bên kia trước và sửa [03-giao-dien-module.md](../specs/architecture/03-giao-dien-module.md) trong cùng PR.
- Không sửa migration đã chạy; đổi bảng bằng migration mới.
- Bỏ, đổi tên hoặc chuyển một bảng hay cột thì hỏi lý do và ghi câu trả lời vào tài liệu của bảng đó, trang overview, `SPECS.md` và `DELIVERY.md` (quy tắc đổi thiết kế trong [CLAUDE.md](../../CLAUDE.md)). Người sở hữu bảng được báo.
- Bản giả của một giao diện trả đúng các số đã chốt (8.595, 18.625, 4.000, buýt 6 km, 651.200 / 250.800).
- Công thức cước chỉ ở Thu. Quyết định ai miễn cước, chuyến nào hợp lệ và cảnh báo nào chỉ ở Đo.

## Khối lượng

Điểm là ước lượng tương đối, tính lại ngày 26/10/2026 sau khi chia đôi phần bù trừ. Không phải ngày công. Cùng một công thức cho mọi người:

> điểm = số bảng P0 + 0,25 × số yêu cầu P0 + 1 × số màn hình + 2 × số «phần khó» ghi ở mục 5 của file module

| Phần | Bảng | Yêu cầu P0 | Màn hình | Phần khó | Điểm |
|---|---:|---:|---:|---:|---:|
| Tuấn Anh — Thu (giá, ví, bán vé, gợi ý vé; thêm 1 điểm Docker Compose) | 14 | 28 | 3 | 4 | 33,0 |
| Tuấn Anh — phân bổ DTi (chia DTi, vé nằm hai tháng) | 2 | 6 | 0 | 2 | 7,5 |
| **Tuấn Anh, tổng** | **16** | **34** | **3** | **6** | **40,5** |
| Bảo — Đo | 13 | 25 | 3 | 7 | 36,3 |
| Kiên — đăng nhập và phân quyền | 9 | 28 | 5 | 1 | 23,0 |
| Kiên — kỳ, sao kê, duyệt | 4 | 14 | 4 | 3 | 17,5 |
| **Kiên, tổng** | **13** | **42** | **9** | **4** | **40,5** |

Trước khi chia đôi, Tuấn Anh có 33,0 điểm và Kiên có 48,0. Chuyển phần phân bổ (7,5 điểm) sang Tuấn Anh đưa hai người về cùng 40,5. Bảo còn nhẹ hơn khoảng 4 điểm. Nhóm có thể chuyển thêm một việc nhỏ sang Bảo nếu muốn cân cả ba.

Vì sao chọn phần phân bổ để chuyển: nó dùng giá đã trả, bảng giá và ngày hiệu lực của vé, tất cả nằm ở module Thu, và chỉ cần `RideQuery` của Bảo. Phần kỳ, sao kê và duyệt gắn với đăng nhập và phân quyền của Kiên (quyền duyệt, phạm vi tổ chức).

## Lịch

Ba người làm song song từ tuần đầu. Bên dùng một giao diện viết bản giả trả đúng số đã chốt, không chờ bên kia xong.

| Tuần | Tuấn Anh | Bảo | Kiên |
|---|---|---|---|
| 09–15/10 | Migration, seed ba vé, hàm giá, hàm chia DTi | Migration, seed tuyến và điểm, ghép chuyến | Migration, đăng nhập nhân viên và OTP |
| 16–22/10 | Ví, sổ cái, đơn vé, khóa chống gửi trùng, chia giá vé theo tháng | Hành khách, API quẹt với ví giả | `AuthZ`, phiên, máy trạng thái kỳ, API duyệt |
| 23–29/10 | QR 30 giây, kích hoạt vé, `SalesQuery`, bảng phân bổ | Nối ví thật, Vành đai 1, `RideQuery` | Kỳ đọc vé lượt và `PassAllocation` (bản giả), sao kê. Tiền mặt bỏ (Q11) |
| 30/10–06/11 | Job phân bổ đọc chuyến thật, `PassAllocation`, màn hình mua vé, gợi ý vé | Màn hình cổng, cảnh báo gian lận | Nối `PassAllocation` thật, màn hình chốt kỳ, sao kê, duyệt |
| 07–13/11 | Chạy hết đường demo cùng nhóm, viết chương | ← | ← |
| 14–20/11 | Chạy lại ba bài kiểm tra, slide. Chỉ sửa lỗi chặn demo | ← | ← |

## Ba bài cả nhóm phải thấy trước khi nộp

Mỗi bài có một người giữ. Kiên nối ba bài vào kịch bản chạy hết đường demo và giữ các bài duyệt (người lập không tự duyệt, không trình duyệt khi còn sao kê chưa xác nhận).

| Bài | Kết quả đúng | Người giữ |
|---|---|---|
| Metro, ga 1 → ga 2 tuyến 2A | 8.595đ. Ga 1 → ga 12 = 18.625đ | Tuấn Anh |
| Buýt điện tử 6 km | Lên xe giữ cước đến cuối tuyến. Xuống xe trả phần thừa. Quên xuống thì không trả | Bảo |
| Vé 300.000đ | 216.585 + 83.415 = 300.000 | Tuấn Anh giữ phép chia. Kiên kiểm tổng dòng của sao kê |

## Câu hỏi mở do phân công mới làm lộ ra

Ghi ở [README database](../database/README.md) §8. Ô trả lời để trống đến khi nhóm chốt.

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q11 | Demo có vé lượt tại quầy và trả theo lượt bằng ví khi đi buýt không | Khối lượng của Tuấn Anh và Bảo. Dòng `SINGLE_RIDE`, `CASH_OFFSET` ở sao kê của Kiên | 28/10/2026 (UNI-27): có ví. **UNI-58 Q6 (a):** không tiền mặt / không vé lượt quầy |
| Q12 | Seed có mấy tổ chức | Sao kê theo tổ chức và hai cấp duyệt | 17/10/2026: năm tổ chức, xem [srs-01](../specs/kien/srs-01-dang-nhap.md) §3.3 |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | Danh sách P0 | 30/10/2026 (UNI-55): viết cứng trong service. Đổi cùng ngày bằng Q100: đưa `tblApprovalPolicy` vào P0, service đọc bảng. Thêm Q93: Sở Tài chính cùng duyệt cấp 2 khi kỳ có trợ giá |
| Q81 | Ai đánh dấu phân bổ đã vào kỳ (`tblPassAllocation.Status`, `SettlementRunId`) | Thêm việc cho Tuấn Anh: hàm đánh dấu trong `PassAllocation` | 30/10/2026 (UNI-55): "chọn đề xuất A". Kiên viết chữ ký và bản tạm, Tuấn Anh viết bản thật và nhận lại bản tạm |

## Cả nhóm không code

Khiếu nại, thông báo, báo cáo ([09](../database/09-dispute-notification-report.md)), và phần audit còn lại ([11](../database/11-system-audit.md)), viết một đoạn ở kết luận: đã thiết kế, chưa làm.

## Cách viết cho dễ đọc

- Một câu nói một ý.
- Lần đầu dùng một từ chuyên môn thì giải thích ngay trong câu đó.
- Số tiền và số ga chỉ lấy từ tài liệu đã có. Thiếu thì ghi vào bảng câu hỏi, không tự điền.
- Không chép lại danh sách cột. Ghi tên bảng và dẫn link.

Ngày 12/11/2026 (UNI-83), theo yêu cầu của người dùng, anhnt9 (Thu) làm thêm ứng dụng di động cho hành khách ở `mobile/`, trong đó có các màn của **Bảo** (Đo): tuyến, bản đồ, giờ chạy, lịch sử chuyến và hồ sơ danh tính. Ứng dụng chỉ hiển thị dữ liệu từ API hiện có và dùng lại code web bằng `scripts/sync-mobile-shared.mjs`; không đổi bảng, không đổi logic ghi chuyến hay cước. Chi tiết ở `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-83-qr-zalopay-va-app-mobile.md`.
