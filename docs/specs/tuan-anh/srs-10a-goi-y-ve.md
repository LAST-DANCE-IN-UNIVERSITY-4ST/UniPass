# SRS: Gợi ý vé

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-10A` |
| Phiên bản | 0.2 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Bảo. Tách từ `UP-SRS-10` của Kiên ngày 11/10/2026, xem [module Thu](00-module-thu.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [10-ai.md](../../database/10-ai.md) |
| Phạm vi code | P0 đến 20/11/2026 |

Phần cảnh báo gian lận của bản cũ nằm ở [srs-10b-canh-bao-gian-lan.md](../tuan-anh/srs-10b-canh-bao-gian-lan.md). Mã yêu cầu giữ nguyên.

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói máy được phép gợi ý gói vé rẻ hơn cho khách. Máy không được ghi số tiền.

### 1.2 Phạm vi

Một bảng gợi ý. Gợi ý so sánh giá các gói trên các chuyến khách đã đi. Giá các gói lấy từ hàm giá của Bảo, không tính lại ở chỗ khác.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Hành khách | Xem gợi ý |
| Phần ví và phần bù trừ | Không nhận lệnh ghi tiền từ phần này |

### 1.4 Giới hạn

Không code: kho mô hình, dự báo, what-if, hỏi đáp tài liệu.

### 1.5 Định nghĩa

Gợi ý là một bản ghi đọc được. Nó không phải một dòng sổ cái.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [10-ai.md](../../database/10-ai.md) | Được làm và không được làm |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Bảng P0 và cách gợi ý |
| [README database](../../database/README.md) | AI không có khóa ngoại từ bảng tiền |
| [srs-04-gia.md](srs-04-gia.md) | Hàm giá dùng để so |
| [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) | Đọc chuyến qua `RideQuery` |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-AI-01 | Hệ thống phải lưu gợi ý vé (`tblTicketRecommendation`). Bảng cảnh báo thuộc [srs-10b](../tuan-anh/srs-10b-canh-bao-gian-lan.md). | P0 | 10, P0 | Xem xét migration |
| UP-AI-02 | Gợi ý phải so sánh giá các gói trên lịch sử chuyến của khách và chỉ ra gói rẻ hơn nếu có. | P0 | 00 §4 | Test |
| UP-AI-04 | Phần này không được thêm, sửa, hoặc xóa số dư, dòng sổ, giá, vé, hoặc kỳ bù trừ. | P0 | 10 §1 | Xem xét mã và khóa ngoại |
| UP-AI-05 | Bảng tiền không được có khóa ngoại trỏ sang bảng của phần này. | P0 | README §7 | Xem xét migration. Kiên, chủ bảng bù trừ, đọc cùng |

UP-AI-04 và UP-AI-05 áp cho cả [srs-10b](../tuan-anh/srs-10b-canh-bao-gian-lan.md).

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblTicketRecommendation` | Ghi | Có |
| Kho mô hình, dự báo, what-if, hỏi đáp | — | Giấy |
| Chuyến | Chỉ đọc qua `RideQuery` | Có, thuộc Tuấn Anh |
| Giá, sản phẩm vé | Chỉ đọc | Có, thuộc phần này |

### 3.2 Thuộc tính chất lượng

Tắt phần này thì bán vé và quẹt vẫn chạy. Bật phần này không đổi số dư.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-AI-02 | Lịch sử chuyến đắt hơn một gói vé tháng đã có trong bảng giá | Có một gợi ý. Số dư không đổi |
| UP-AI-04 | Sau khi sinh gợi ý | Không có dòng sổ mới |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q11 | Demo có trả theo lượt bằng ví không | Nếu không, gợi ý chỉ so giữa ba vé ngày, tuần, tháng trên lịch sử chuyến, không so với tổng tiền đã trả theo lượt | |

### 5.2 Ngoài phạm vi

LLM viết nhận xét kỳ bù trừ. Dự báo.
