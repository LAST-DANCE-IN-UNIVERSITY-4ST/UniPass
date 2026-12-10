# SRS: Một cảnh báo gian lận

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-10B` |
| Phiên bản | 0.2 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Bảo. Tách từ `UP-SRS-10` của Kiên ngày 11/10/2026, xem [module Đo](00-module-do.md). **Từ 02/12/2026 (UNI-97, Q3 a): Tuấn Anh** làm phần cảnh báo gian lận, chấm điểm AI và màn duyệt cảnh báo |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [10-ai.md](../../database/10-ai.md) |
| Phạm vi code | P0 đến 20/11/2026 |

Phần gợi ý vé của bản cũ nằm ở [srs-10a-goi-y-ve.md](../tuan-anh/srs-10a-goi-y-ve.md). Mã yêu cầu giữ nguyên.

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói máy được phép báo hai lần quẹt không thể đi kịp. Máy không được ghi số tiền.

### 1.2 Phạm vi

Một bảng cảnh báo. Cảnh báo là một quy tắc, chưa cần mô hình học máy. Quy tắc dùng lần quẹt và cự ly giữa hai điểm dừng, cả hai đều thuộc phần của Bảo.

Cảnh báo liên quan đến bù trừ: lần quẹt giả làm sai số lần lên `a` và cự ly `b` mà DTi dùng ([08 §1](../../database/08-revenue-clearing.md)). Phần này chỉ báo, không sửa chuyến.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Nhân viên giám sát | Xem cảnh báo |
| Phần ví và phần bù trừ | Không nhận lệnh ghi tiền từ phần này |

### 1.4 Giới hạn

Không code: tự khóa thẻ. **Đổi 02/12/2026 (UNI-97):** kho phiên bản model và Isolation Forest đã được làm trong UniPass Guard (`docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md`); AI chỉ chấm điểm sau khi quẹt và không bao giờ chặn thẻ.

### 1.5 Định nghĩa

Cảnh báo không tự khóa thẻ trong đợt này, vì danh sách chặn chưa code.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [10-ai.md](../../database/10-ai.md) | Được làm và không được làm |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Bảng P0 và rule hai lần quẹt |
| [README database](../../database/README.md) | AI không có khóa ngoại từ bảng tiền |
| [srs-02-mang-luoi.md](srs-02-mang-luoi.md) | Cự ly giữa hai điểm |
| [srs-07-chuyen-di.md](srs-07-chuyen-di.md) | Lần quẹt |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-AI-01 | Hệ thống phải lưu cảnh báo gian lận (`tblFraudAlert`). Bảng gợi ý thuộc [srs-10a](../tuan-anh/srs-10a-goi-y-ve.md). | P0 | 10, P0 | Xem xét migration |
| UP-AI-03 | Hai lần quẹt mà thời gian không đủ để đi giữa hai điểm thì phải có một cảnh báo. | P0 | 00 §4 | Test |

UP-AI-04 (không ghi tiền) và UP-AI-05 (bảng tiền không có khóa ngoại sang AI) ở [srs-10a](../tuan-anh/srs-10a-goi-y-ve.md) áp cho cả phần này.

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblFraudAlert` | Ghi | Có |
| `tblTapEvent`, `tblStop`, `tblRouteVariantStop` | Chỉ đọc | Có, thuộc phần này |

### 3.2 Thuộc tính chất lượng

Tắt phần này thì quẹt vẫn chạy. Bật phần này không đổi số dư và không đổi chuyến.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-AI-03 | Hai quẹt cách nhau quá ngắn so với quãng đường | Có một cảnh báo |
| UP-AI-04 | Sau khi sinh cảnh báo | Không có dòng sổ mới. Chuyến không đổi |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| — | Ngưỡng «không thể đi kịp» là bao nhiêu phút, hay tốc độ tối đa bao nhiêu km/h. Tài liệu chưa có số | Hằng số của rule. Hỏi trước khi gắn số vào code | **UNI-58 Q7 (d):** chưa gắn số; cấm hard-code trong code; task fraud sau hỏi lại |

### 5.2 Ngoài phạm vi

Tự khóa thẻ. Đẩy danh sách chặn xuống thiết bị. (Isolation Forest đã chuyển vào phạm vi từ UNI-97, xem §1.4.)
