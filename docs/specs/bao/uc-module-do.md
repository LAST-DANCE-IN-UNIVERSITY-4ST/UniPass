# Use case — Module Đo (Bảo)

| Mục | Giá trị |
|---|---|
| Người phụ trách | Bảo |
| Module | [00-module-do.md](00-module-do.md) |
| Nguồn | SRS `srs-02`, `srs-03`, `srs-07`, `srs-10b`; [00-phan-cong.md](../../report/00-phan-cong.md) |
| Mục đích file | UC + sequence + class + ERD module Đo |
| Sơ đồ VP | [uc/uc-module-do.vpp](uc/uc-module-do.vpp), ảnh `uc/img/`. Nguồn [uc/uc-module-do.uc.json](uc/uc-module-do.uc.json), skill `unipass-graduation-report`. Sửa JSON rồi chạy lại script, không sửa tay `.vpp` |

Module Đo trả lời: **ai đi, đi đâu, bao xa** — tạo số lần lên `aᵢ` và cự ly `bᵢ` (mét) cho bù trừ DTi.

---

## 1. Chia chức năng

| # | Chức năng | SRS | Bảng P0 chính | Việc chính |
|---|---|---|---|---|
| F1 | Mạng lưới (tuyến, điểm, thiết bị) | [srs-02](srs-02-mang-luoi.md) | `tblOrganization`, `tblRoute`, `tblRouteOperator`, `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice` | Khai báo / seed mạng; cung cấp `NetworkQuery` (cự ly, vùng, nhà vận hành) |
| F2 | Hành khách và ưu đãi | [srs-03](srs-03-hanh-khach.md) | `tblPassenger`, `tblPassengerIdentity`, `tblEntitlementType`, `tblPassengerEntitlement` | Hồ sơ, giấy tờ, gán đối tượng; job mốc 60 / 6 tuổi; cung cấp `Entitlement` |
| F3 | Quẹt thẻ và chuyến đi | [srs-07](srs-07-chuyen-di.md) | `tblTapEvent`, `tblRide` | Nhận quẹt, ghép chuyến, hold/release (gọi Thu), miễn RING1; cung cấp `RideQuery` |
| F4 | Cảnh báo gian lận | [srs-10b](srs-10b-canh-bao-gian-lan.md) | `tblFraudAlert` | Rule «hai quẹt không thể đi kịp»; chỉ báo, không ghi tiền |

**Ngoài phạm vi module (không có UC code):** xe, ca chạy, chứng chỉ thiết bị, người giám hộ, consent, sự kiện thô, danh sách chặn, khóa ngày vận hành, Isolation Forest, tự khóa thẻ.

---

## 2. Tác nhân (actors)

| Actor | Loại | Vai trò |
|---|---|---|
| Hành khách | Primary | Đăng ký hồ sơ / đối tượng; quẹt lên–xuống (QR); xem lịch sử chuyến |
| Quản trị mạng lưới | Primary | Khai báo / duy trì tổ chức, tuyến, điểm, thiết bị (demo chủ yếu seed) |
| Nhân viên đối soát | Primary | Gắn / duyệt đối tượng ưu đãi sau khi xem giấy tờ |
| Nhân viên giám sát | Primary | Xem danh sách cảnh báo gian lận |
| Người vận hành cổng (demo) | Primary | Chọn ngữ cảnh cổng (tuyến, điểm, chiều); quét QR / dán chuỗi |
| Thiết bị AFC | Primary (hệ thống) | Gửi lần quẹt có số thứ tự theo máy |
| Job hệ thống | Primary (hệ thống) | Job hằng ngày mở/đóng ưu đãi theo ngày sinh |
| Module Thu (Tuấn Anh) | Secondary | `FareMedium`, `Wallet`, `FareQuote`, `TicketLifecycle` — Đo gọi khi quẹt |
| Module Chia & Duyệt (Kiên) | Secondary | Đọc `RideQuery` / `NetworkQuery`; cấp `AuthZ` |
| Hệ thống Đo | Boundary | Bao toàn bộ UC bên trong |

---

## 3. UC tổng quan — Module Đo

![UC tổng quan - Module Đo](uc/img/uc-00-tong-quan.png)

Sơ đồ tổng quan gom các UC theo bốn chức năng F1–F4. UC chi tiết của từng chức năng ở mục 4–7.

**Ghi chú quan hệ**

| Quan hệ | Ý nghĩa |
|---|---|
| `UC-RIDE-01` → `UC-RIDE-02` → `UC-RIDE-03` | Luồng chính một lần quẹt |
| `UC-RIDE-03` → Module Thu | Đo **không** tự tính cước; gọi `FareQuote` / `Wallet` / `TicketLifecycle` |
| `UC-AI-01` «extend» `UC-RIDE-01` | Cảnh báo chạy phụ, không chặn / không sửa chuyến |
| Module Thu / Kiên → `Entitlement` / `RideQuery` / `NetworkQuery` | Giao diện cung cấp ra ngoài ([03-giao-dien-module.md](../architecture/03-giao-dien-module.md)) |

---

## 4. UC chi tiết — F1 Mạng lưới

### 4.1 Sơ đồ

![UC F1 - Mạng lưới](uc/img/uc-01-mang-luoi.png)

### 4.2 Bảng UC

#### UC-NET-01 — Quản lý tổ chức và tuyến

| Mục | Nội dung |
|---|---|
| Actor | Quản trị mạng lưới |
| Mục tiêu | Lưu tổ chức, tuyến, biến thể lộ trình, nhà vận hành theo thời gian (`tblRouteOperator`) |
| Tiền điều kiện | Người dùng có quyền quản trị mạng (AuthZ — Kiên) |
| Luồng chính | 1) Khai báo / seed tổ chức (BUS / METRO / …). 2) Tạo tuyến + biến thể. 3) Gắn nhà vận hành theo ngày. |
| Ngoại lệ | Đổi điểm trên biến thể đã có chuyến → tạo biến thể mới, không sửa cự ly cũ (UP-NET-04) |
| Hậu điều kiện | Có dữ liệu để `NetworkQuery.operatorOrganizationId` chụp vào chuyến (UP-NET-03) |
| Nguồn | UP-NET-01, UP-NET-03, UP-NET-04, UP-NET-07 |

#### UC-NET-02 — Quản lý điểm dừng và vùng

| Mục | Nội dung |
|---|---|
| Actor | Quản trị mạng lưới |
| Mục tiêu | Điểm dừng có `ZoneCode` = `RING1` \| `OUTSIDE`; thứ tự + cự ly tích lũy trên biến thể |
| Luồng chính | 1) Tạo / cập nhật điểm. 2) Gắn vào biến thể theo `SeqNo`. 3) Ghi cự ly tích lũy (mét). |
| Quy tắc | Cự ly buýt lấy từ tích lũy tuyến, không đường chim bay (UP-NET-05). Metro tính theo từng tuyến (UP-NET-06). |
| Hậu điều kiện | Seed demo: 1 buýt, 1 metro, 8–12 điểm có `ZoneCode` |
| Nguồn | UP-NET-02, UP-NET-05..07 |

#### UC-NET-03 — Quản lý thiết bị AFC

| Mục | Nội dung |
|---|---|
| Actor | Quản trị mạng lưới |
| Mục tiêu | Thiết bị gắn ngữ cảnh tuyến / điểm (demo cổng) |
| Luồng chính | Đăng ký thiết bị → gắn vị trí vận hành |
| Ngoài phạm vi | Chứng chỉ thiết bị |
| Nguồn | UP-NET-01 |

#### UC-NET-04 — Truy vấn mạng (`NetworkQuery`)

| Mục | Nội dung |
|---|---|
| Actor | Phần chuyến đi; Module Thu; Module Chia (secondary) |
| Mục tiêu | Đọc cự ly, vùng, nhà vận hành — không ghi danh mục |
| Luồng chính | Gọi một trong: `distanceMetres`, `distanceToTerminalMetres`, `zoneCode`, `operatorOrganizationId` |
| Ngoại lệ | `toSeqNo` trước `fromSeqNo` → lỗi (không abs) |
| Nguồn | srs-02 §5.1bis |

---

## 5. UC chi tiết — F2 Hành khách và ưu đãi

### 5.1 Sơ đồ

![UC F2 - Hành khách và ưu đãi](uc/img/uc-02-hanh-khach.png)

### 5.2 Bảng UC

#### UC-PAX-01 — Đăng ký / cập nhật hồ sơ hành khách

| Mục | Nội dung |
|---|---|
| Actor | Hành khách |
| Mục tiêu | Một người một hồ sơ; giấy tờ mã hóa / hash / che khi hiện (UP-PAX-07) |
| Tiền điều kiện | Có tài khoản đăng nhập (IAM — Kiên); tối đa một tài khoản / hồ sơ (UP-PAX-02) |
| Luồng chính | 1) Nhập thông tin + ngày sinh. 2) Lưu `tblPassenger` / identity. 3) Che PII khi hiển thị. |
| Ngoại lệ | Nhân viên hỗ trợ xem đủ PII chỉ với `PASSENGER:READ_PII` |
| Hậu điều kiện | Hồ sơ sẵn sàng gắn ưu đãi / dùng app–thẻ |
| Nguồn | UP-PAX-01, UP-PAX-02, UP-PAX-07 |
| Màn hình | Đăng ký hồ sơ và đối tượng (mobile) — [00-module-do §6](00-module-do.md) |

#### UC-PAX-02 — Gắn đối tượng ưu đãi

| Mục | Nội dung |
|---|---|
| Actor | Nhân viên đối soát (và hành khách xin đối tượng trên app demo) |
| Mục tiêu | Gán `tblPassengerEntitlement` còn hiệu lực (`FREE_POOR`, ưu tiên, …) |
| Luồng chính | 1) Xem giấy tờ / hồ sơ. 2) Chọn loại đối tượng. 3) Ghi hiệu lực. |
| Quy tắc | Hết hạn SV không thu hồi vé tháng đã mua (UP-PAX-06). Vé lượt quầy có thể không có `PassengerId` (UP-PAX-05) — demo hiện không bán vé quầy. |
| Nguồn | UP-PAX-01, UP-PAX-04, UP-PAX-05, UP-PAX-06 |

#### UC-PAX-03 — Job mốc tuổi

| Mục | Nội dung |
|---|---|
| Actor | Job hệ thống |
| Mục tiêu | Đủ **60 tuổi** → cấp `FREE_ELDERLY`; đủ **6 tuổi** → đóng `FREE_CHILD_UNDER6` |
| Luồng chính | Chạy hằng ngày theo ngày sinh → mở / đóng entitlement |
| Kiểm tra bắt buộc | Người đúng mốc 60 có `FREE_ELDERLY` còn hiệu lực; 59 tuổi chưa có |
| Nguồn | UP-PAX-03 |

#### UC-PAX-04 — Tra ưu đãi (`Entitlement`)

| Mục | Nội dung |
|---|---|
| Actor | Module Thu (secondary) |
| Mục tiêu | Trả đối tượng còn hiệu lực tại một ngày để chọn giá ưu tiên |
| Luồng chính | Đọc bản gán đối tượng — không tính lại tuổi mỗi lần gọi |
| Nguồn | 00-module-do §4; srs-03 §3.2 |

---

## 6. UC chi tiết — F3 Quẹt thẻ và chuyến đi

### 6.1 Sơ đồ

![UC F3 - Quẹt thẻ và chuyến đi](uc/img/uc-03-quet-chuyen-di.png)

### 6.2 Luồng nghiệp vụ (sequence)

![Sequence F3 - Quẹt lên / xuống](uc/img/seq-01-quet-len-xuong.png)

### 6.3 Bảng UC

#### UC-RIDE-00 — Chọn ngữ cảnh cổng

| Mục | Nội dung |
|---|---|
| Actor | Người vận hành cổng (demo trên máy tính) |
| Mục tiêu | Chọn tuyến, điểm, chiều trước khi quét QR |
| Luồng chính | Mở màn cổng → chọn ngữ cảnh → sẵn sàng nhận quẹt |
| Màn hình | Cổng soát vé — [00-module-do §6](00-module-do.md) |
| Nguồn | Demo architecture §4; overview gate UX |

#### UC-RIDE-01 — Nhận quẹt lên / xuống

| Mục | Nội dung |
|---|---|
| Actor | Thiết bị AFC; Hành khách; Người vận hành cổng |
| Mục tiêu | Ghi `tblTapEvent` chuẩn hóa; từ chối / bỏ qua gửi trùng |
| Tiền điều kiện | Có ngữ cảnh thiết bị / cổng; QR hợp lệ (Thu xác thực) |
| Luồng chính | 1) Nhận payload quẹt. 2) Khóa chống trùng (thiết bị + số TT + ngày vận hành). 3) Resolve thẻ / vé qua Thu. 4) Chuyển sang ghép chuyến. |
| Ngoại lệ | QR hết hạn 30s / sai chữ ký / thẻ khóa → từ chối. Gửi lại cùng khóa → không tạo tap mới, không trừ tiền lần nữa (UP-RIDE-02). Demo không nhận tap muộn. |
| Nguồn | UP-RIDE-01, UP-RIDE-02, UP-RIDE-09 |

#### UC-RIDE-02 — Ghép chuyến và tính cự ly

| Mục | Nội dung |
|---|---|
| Actor | Hệ thống (include từ UC-RIDE-01) |
| Mục tiêu | Một chuyến = một lần lên + 0 hoặc 1 lần xuống; cự ly mét từ tích lũy điểm |
| Luồng chính | Lên → `Ride OPEN` + snapshot `OrganizationId`, `RouteVariantId`, `FareRuleId`. Xuống → ghép, `DistanceM`, đóng chuyến. |
| Ngoại lệ | Quên xuống: ví buýt → `EXIT_INFERRED` cự ly = hold terminal, không release; vé tháng / RING1 → giữ `OPEN`, demo không suy luận vào DTi (UNI-58 Q4). |
| Nguồn | UP-RIDE-01, UP-RIDE-08; 00-module-do Q8 |

#### UC-RIDE-03 — Hold / release / miễn RING1

| Mục | Nội dung |
|---|---|
| Actor | Hệ thống + Module Thu (secondary) |
| Mục tiêu | Áp đúng loại thanh toán; **Đo không tự nhân công thức giá** |
| Luồng chính — buýt ví | Hold = cước đến cuối tuyến; xuống → release = hold − cước thực (3.000 + 450×km) |
| Luồng chính — vé tháng | Chỉ kiểm hạn lúc lên; xuống không trừ ví; vẫn lưu chuyến |
| Luồng chính — RING1 | Điểm lên `RING1`, buýt trợ giá, 01/07/2026–30/06/2027, không du lịch → cước 0, không hold |
| Kiểm tra bắt buộc | Buýt 6 km: hold / release đúng; quên xuống release = 0 |
| Nguồn | UP-RIDE-03..07 |

#### UC-RIDE-04 — Xem lịch sử chuyến

| Mục | Nội dung |
|---|---|
| Actor | Hành khách |
| Mục tiêu | Xem chuyến của mình; lọc theo khoảng ngày / mode / từ khóa (UNI-80) |
| Luồng chính | Mở `/trips` hoặc lịch sử → gọi API đọc `tblRide` (không đổi luật ghi chuyến) |
| Nguồn | Overview uni-80; bảng chủ vẫn Bảo |

#### UC-RIDE-05 — Cung cấp `RideQuery`

| Mục | Nội dung |
|---|---|
| Actor | Module Thu (DTi, gợi ý vé); Module Chia (vé lượt) |
| Mục tiêu | Đọc chuyến trong cửa sổ / kỳ cho bù trừ |
| Luồng chính | `singleRideFares` / usages / query cửa sổ theo hợp đồng giao diện |
| Nguồn | 03-giao-dien-module §2 |

---

## 7. UC chi tiết — F4 Cảnh báo gian lận

### 7.1 Sơ đồ

![UC F4 - Cảnh báo gian lận](uc/img/uc-04-canh-bao-gian-lan.png)

### 7.2 Bảng UC

#### UC-AI-01 — Phát hiện hai quẹt không thể đi kịp

| Mục | Nội dung |
|---|---|
| Actor | Hệ thống (kích hoạt sau quẹt) |
| Mục tiêu | Nếu thời gian giữa hai quẹt không đủ để đi quãng đường giữa hai điểm → ghi `tblFraudAlert` |
| Tiền điều kiện | Đã có ít nhất hai `TapEvent`; có cự ly từ mạng |
| Luồng chính | 1) Lấy hai quẹt liên tiếp cùng thẻ/tài khoản. 2) Lấy cự ly điểm–điểm. 3) So với ngưỡng cấu hình (chưa hard-code số — UNI-58 Q7). 4) Insert cảnh báo. |
| Hậu điều kiện | Có bản ghi cảnh báo; **số dư không đổi**; **chuyến không đổi**; không gọi `Wallet` |
| Nguồn | UP-AI-01, UP-AI-03; UP-AI-04/05 (không ghi tiền) |

#### UC-AI-02 — Xem danh sách cảnh báo

| Mục | Nội dung |
|---|---|
| Actor | Nhân viên giám sát |
| Mục tiêu | Xem / theo dõi cảnh báo; đợt này không tự khóa thẻ |
| Luồng chính | Mở màn danh sách → lọc / xem chi tiết |
| Màn hình | Danh sách cảnh báo — [00-module-do §6](00-module-do.md) |
| Ngoài phạm vi | Isolation Forest; đẩy danh sách chặn xuống thiết bị |
| Nguồn | srs-10b §1.3, §5.2 |

---

## 8. Class diagram — miền Đo

![Class Module Đo](uc/img/class-01-module-do.png)

Các lớp miền chính của module Đo (Ride, TapEvent, Passenger, Entitlement, Stop, FraudAlert). Không thay SRS: chỉ vẽ các khái niệm đã có trong `srs-02`, `srs-03`, `srs-07`, `srs-10b`.

---

## 9. ERD — bảng P0 module Đo

![ERD Module Đo P0](uc/img/erd-01-module-do.png)

Bảng P0 thuộc Bảo theo [00-module-do §3](00-module-do.md). Chi tiết cột: `docs/database/02`, `03`, `07`, và `tblFraudAlert` trong `10-ai.md`.

---

## 10. Ma trận actor × chức năng

| Actor | F1 Mạng | F2 Hành khách | F3 Quẹt & chuyến | F4 Gian lận |
|---|---|---|---|---|
| Hành khách | | UC-PAX-01 | UC-RIDE-01, 04 | |
| Quản trị mạng lưới | UC-NET-01..03 | | | |
| Nhân viên đối soát | | UC-PAX-02 | | |
| Nhân viên giám sát | | | | UC-AI-02 |
| Người vận hành cổng | | | UC-RIDE-00, 01 | |
| Thiết bị AFC | | | UC-RIDE-01 | |
| Job hệ thống | | UC-PAX-03 | | |
| Module Thu | UC-NET-04 | UC-PAX-04 | UC-RIDE-03, 05 | (không nhận lệnh tiền từ F4) |
| Module Chia | UC-NET-04 | | UC-RIDE-05 | |

---

## 11. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [00-module-do.md](00-module-do.md) | Phạm vi module, màn hình, bài kiểm tra |
| [srs-02-mang-luoi.md](srs-02-mang-luoi.md) | UP-NET-* |
| [srs-03-hanh-khach.md](srs-03-hanh-khach.md) | UP-PAX-* |
| [srs-07-chuyen-di.md](srs-07-chuyen-di.md) | UP-RIDE-* |
| [srs-10b-canh-bao-gian-lan.md](srs-10b-canh-bao-gian-lan.md) | UP-AI-* |
| [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) | `NetworkQuery`, `Entitlement`, `RideQuery` |
| [02-bao.md](../../report/02-bao.md) | Chương báo cáo module Đo |
| Skill `unipass-graduation-report` | Sinh `.vpp` + PNG từ JSON |
