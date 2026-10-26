# SRS: Giá vé

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-04` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Tuấn Anh, [module Thu](00-module-thu.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [04-fare-product-catalog.md](../../database/04-fare-product-catalog.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói cách tính giá vé lượt và giá vé theo thời gian. Số tiền không được ghi cứng trong code.

### 1.2 Phạm vi

Một cách tính cho buýt và metro: giá mở cửa cộng cự ly nhân giá một km. Giá vé ngày, tuần, tháng nằm ở bảng sản phẩm và bảng giá, theo đối tượng.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Cán bộ giá | Nhập văn bản và dòng giá có ngày hiệu lực |
| Phần bán vé và phần chuyến đi | Đọc dòng giá đang hiệu lực |

### 1.4 Giới hạn

Không code: ma trận ga sinh sẵn, ảnh chụp chiều dài mạng, mô phỏng đổi giá ΔG.

### 1.5 Định nghĩa

Giá mở cửa là khoản cố định mỗi lượt. Buýt 3.000đ, metro 8.000đ. Giá một km: buýt 450đ, metro 850đ. Tiền mặt làm tròn lên đến nghìn đồng.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [04-fare-product-catalog.md](../../database/04-fare-product-catalog.md) | Công thức và bảng |
| [ADR-0002](../architecture/adr/0002-tien-so-nguyen.md) | Số nguyên |
| [ADR-0003](../architecture/adr/0003-mot-backend.md) | Công thức nằm ở Spring Boot |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-FARE-01 | Hệ thống phải tính vé lượt bằng giá mở cửa cộng cự ly nhân giá một km, lấy từ dòng giá đang hiệu lực. | P0 | 04 §1 | Test |
| UP-FARE-02 | Buýt phải dùng 3.000 + 450đ/km. Metro phải dùng 8.000 + 850đ/km, khi dòng giá seed nói vậy. | P0 | 04 §1 | Test |
| UP-FARE-03 | Thanh toán điện tử phải lấy cự ly từ điểm lên đến điểm xuống. Tiền mặt phải lấy cự ly đến cuối tuyến và làm tròn lên nghìn đồng. | P0 | 04 §1 | Test |
| UP-FARE-04 | Ga 1 đến ga 2 tuyến 2A phải ra 8.595đ. Ga 1 đến ga 12 phải ra 18.625đ. Buýt 1 km tiền mặt phải ra 4.000đ. | P0 | 04 §1, 00 §5 | Test |
| UP-FARE-05 | Hệ thống phải lấy giá vé tháng theo sản phẩm, đối tượng, và khoảng ngày hiệu lực. Không nhân giá một tháng cho vé nhiều tháng. | P0 | 04 §1 | Test |
| UP-FARE-06 | Đổi giá phải thêm dòng mới và đóng hiệu lực dòng cũ. Chuyến đã lưu mã dòng giá cũ không bị tính lại. | P0 | 04 §3 | Test |
| UP-FARE-07 | Dòng giá gắn QĐ 3316/QĐ-UBND ngày 27/06/2025 hoặc QĐ 3553/QĐ-UBND ngày 30/06/2025, trạng thái `OFFICIAL`. Giá tháng và dài hạn metro lấy bản 3553. | P0 | 04 §1, [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md) | Xem xét seed |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblFareRule`, `tblTicketProduct`, `tblTicketPrice` | Ghi | Có |
| Ma trận ga, snapshot chiều dài mạng, mô phỏng ΔG | — | Giấy |

`tblLegalDocument` là căn cứ của dòng giá trong thiết kế. Bảng này không nằm trong danh sách P0 của mục 3 file phạm vi. Task migration phải hỏi trước khi tạo bảng này.

### 3.2 Thuộc tính chất lượng

Cùng đầu vào thì cùng số ra. Không dùng số thực.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-FARE-04 | Cự ly 0,7 km, metro, điện tử | 8.595 |
| UP-FARE-04 | Cự ly 12,5 km, metro | 18.625 |
| UP-FARE-04 | Buýt 1 km, tiền mặt | 4.000 |
| UP-FARE-03 | Buýt điện tử không làm tròn cùng cách tiền mặt | Đúng công thức điện tử, không làm tròn lên nghìn nếu dòng giá không bảo làm |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q1 | Số hiệu bản ký của phương án vé liên thông | Seed còn `DRAFT` | 3316/QĐ-UBND ngày 27/06/2025, đính chính bởi 3553/QĐ-UBND ngày 30/06/2025 |
| Q6 | Làm tròn giá điện tử; tiền mặt metro tính theo ga hay đến cuối tuyến | `RoundingUnitVnd`, `DistanceBasis` | Điện tử không làm tròn nghìn. Tiền mặt metro là cặp ga, làm tròn lên nghìn |

Vé 01 tháng đường sắt đô thị sau QĐ 3553 là 280.000 đồng phổ thông và 140.000 đồng ưu tiên. Bản in đầu của QĐ 3316 ghi 200.000 / 100.000 và đã bị đính chính. Ba số ở UP-FARE-04 không đổi.

### 5.2 Ngoài phạm vi

Tự chạy ΔG và tự đổi giá.
