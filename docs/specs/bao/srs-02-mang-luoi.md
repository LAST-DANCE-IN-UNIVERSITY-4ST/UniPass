# SRS: Tuyến, điểm dừng và thiết bị

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-02` |
| Phiên bản | 0.2 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Bảo, [module Đo](00-module-do.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [02-organization-network.md](../../database/02-organization-network.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói hệ thống biết tuyến nào, điểm nào nằm trong Vành đai 1, và thiết bị quẹt thuộc về đâu.

### 1.2 Phạm vi

Có tổ chức, tuyến, biến thể lộ trình, điểm dừng, thứ tự điểm trên tuyến, và thiết bị AFC. Demo có một tuyến buýt, một tuyến metro, và 8–12 điểm dừng.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Quản trị mạng lưới | Khai báo tuyến, điểm, thiết bị |
| Phần chuyến đi ([srs-07](srs-07-chuyen-di.md), cùng module) | Đọc điểm dừng và cự ly tích lũy khi tính cước |
| Phần bù trừ của Kiên | Đọc nhà vận hành đã chụp trên chuyến để gom sao kê theo tổ chức |

### 1.4 Giới hạn

Không code: tài khoản ngân hàng của tổ chức, xe, ca chạy, chứng chỉ thiết bị, GPS suy điểm xuống, lệch đồng hồ / heartbeat thiết bị, `tblRouteOperator` (P0: nhà vận hành = `tblRoute.OrganizationId`).

### 1.5 Định nghĩa

Vành đai 1 là vùng miễn cước buýt trợ giá từ 01/07/2026 đến 30/06/2027. Điểm lên trong vùng đó có `ZoneCode = RING1`. Xe buýt du lịch không được miễn.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [02-organization-network.md](../../database/02-organization-network.md) | Bảng và năm quy tắc mục 6 |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Seed demo và miễn Vành đai 1 |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-NET-01 | Hệ thống phải lưu tổ chức, tuyến, biến thể lộ trình, điểm dừng, thứ tự điểm, và thiết bị AFC. | P0 | 02 §4, P0 | Xem xét migration |
| UP-NET-02 | Hệ thống phải ghi `ZoneCode` của điểm dừng là `RING1` hoặc `OUTSIDE`. | P0 | 02 §4.7 | Test |
| UP-NET-03 | Hệ thống phải lấy nhà vận hành từ `tblRoute.OrganizationId` lúc tạo chuyến, rồi chụp vào `tblRide.OrganizationId`. Đổi danh mục sau không đổi chuyến cũ. | P0 | 02 §6.1 | Test |
| UP-NET-04 | Hệ thống phải tạo biến thể lộ trình mới khi đổi điểm dừng. Không sửa cự ly của biến thể đã có chuyến. | P0 | 02 §6.2 | Test |
| UP-NET-05 | Hệ thống phải lấy cự ly buýt từ cự ly tích lũy trên tuyến, không từ khoảng cách đường chim bay. | P0 | 02 §6.3 | Test |
| UP-NET-06 | Hệ thống phải tính mỗi chặng metro theo từng tuyến. Cự ly hai tuyến khác nhau không cộng vào một cước. | P0 | 02 §6.4 | Test |
| UP-NET-07 | Seed demo phải có 1 tuyến buýt, 1 tuyến metro, và từ 8 đến 12 điểm dừng có `ZoneCode`. | P0 | 00 §4 | Xem xét seed |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblOrganization`, `tblRoute`, `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice` | Ghi | Có |
| Ngân hàng, xe, ca chạy, chứng chỉ thiết bị | — | Giấy |

### 3.2 Thuộc tính chất lượng

Danh mục điểm dừng nhỏ, được phép cache trong bộ nhớ và xóa cache khi `Version` đổi.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-NET-02 | Gắn một điểm demo là `RING1` | Đọc lại đúng mã vùng |
| UP-NET-04 | Sửa lộ trình đang có chuyến | Phát sinh biến thể mới. Cự ly cũ không đổi |
| UP-NET-07 | Đếm seed | Đủ một buýt, một metro, 8–12 điểm |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q12 | Seed có mấy tổ chức | Sao kê và duyệt | 17/10/2026: năm tổ chức — xem srs-01 §3.3 |

### 5.2 Ngoài phạm vi

Xe, chứng chỉ thiết bị, tài khoản ngân hàng, GPS, `tblRouteOperator`, firmware/clock/heartbeat thiết bị. Bảng P0 mạng ≤ 8 cột nghiệp vụ mỗi bảng (02 §1, §7).
