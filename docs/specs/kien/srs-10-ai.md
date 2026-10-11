# SRS: Gợi ý vé và một cảnh báo gian lận

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-10` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Kiên |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [10-ai.md](../../database/10-ai.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói máy được phép gợi ý gói vé rẻ hơn và được phép báo hai lần quẹt không thể đi kịp. Máy không được ghi số tiền.

### 1.2 Phạm vi

Một bảng gợi ý và một bảng cảnh báo. Gợi ý so sánh giá các gói trên các chuyến đã đi. Cảnh báo là một quy tắc, chưa cần mô hình học máy.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Hành khách | Xem gợi ý |
| Nhân viên giám sát | Xem cảnh báo |
| Phần ví và phần bù trừ | Không nhận lệnh ghi tiền từ phần này |

### 1.4 Giới hạn

Không code: kho mô hình, dự báo, what-if, hỏi đáp tài liệu.

### 1.5 Định nghĩa

Gợi ý là một bản ghi đọc được. Nó không phải một dòng sổ cái. Cảnh báo không tự khóa thẻ trong đợt này, vì danh sách chặn chưa code.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [10-ai.md](../../database/10-ai.md) | Được làm và không được làm |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Hai bảng P0 và rule hai lần quẹt |
| [README database](../../database/README.md) | AI không có khóa ngoại từ bảng tiền |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-AI-01 | Hệ thống phải lưu gợi ý vé và cảnh báo gian lận. | P0 | 10, P0 | Xem xét migration |
| UP-AI-02 | Gợi ý phải so sánh giá các gói trên lịch sử chuyến của khách và chỉ ra gói rẻ hơn nếu có. | P0 | 00 §4 | Test |
| UP-AI-03 | Hai lần quẹt mà thời gian không đủ để đi giữa hai điểm thì phải có một cảnh báo. | P0 | 00 §4 | Test |
| UP-AI-04 | Phần này không được thêm, sửa, hoặc xóa số dư, dòng sổ, giá, vé, hoặc kỳ bù trừ. | P0 | 10 §1 | Xem xét mã và khóa ngoại |
| UP-AI-05 | Bảng tiền không được có khóa ngoại trỏ sang bảng của phần này. | P0 | README §7 | Xem xét migration |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblTicketRecommendation`, `tblFraudAlert` | Ghi | Có |
| Kho mô hình, dự báo, what-if, hỏi đáp | — | Giấy |
| Chuyến, giá, vé | Chỉ đọc | Có, thuộc phần khác |

### 3.2 Thuộc tính chất lượng

Tắt phần này thì bán vé và quẹt vẫn chạy. Bật phần này không đổi số dư.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-AI-02 | Lịch sử chuyến đắt hơn một gói vé tháng đã có trong bảng giá | Có một gợi ý. Số dư không đổi |
| UP-AI-03 | Hai quẹt cách nhau quá ngắn so với quãng đường | Có một cảnh báo |
| UP-AI-04 | Sau khi sinh gợi ý và cảnh báo | Không có dòng sổ mới |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

Ngưỡng «không thể đi kịp» chưa có số phút trong tài liệu. Hỏi trước khi gắn một số vào code.

### 5.2 Ngoài phạm vi

Isolation Forest. LLM viết nhận xét kỳ bù trừ. Tự khóa thẻ.
