Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-84
Nguồn tham chiếu: `.vibe/UNI-84/SPECS.md`, `.vibe/UNI-84/PLAN.md`, `docs/specs/architecture/03-giao-dien-module.md` §2.1

# Chương 2 — Phân tích và thiết kế quãng đường của dòng vé lượt

## 2.1. Yêu cầu

| Mã | Yêu cầu |
|---|---|
| B6 | Quãng đường của dòng vé lượt bằng tổng quãng đường ghi trên đúng các chuyến mà cước của dòng đã cộng, tính lúc đọc từ `tblRide`, không thêm cột |
| B6a | Tổng là giá trị thật trong cơ sở dữ liệu, kể cả 0. Chỉ rỗng khi không chuyến nào có quãng đường |
| B7 | Khi API không có số liệu, giao diện hiện "—", không điền số mặc định, và tổng cột không cộng số không có |
| B8 | Số tiền, cách gom dòng và mã băm đầu vào không đổi |

## 2.2. Các quyết định của người phụ trách

| Câu hỏi | Quyết định |
|---|---|
| Q1 | Tính lúc đọc từ `tblRide`, không đổi lược đồ |
| Q2 | Kiên thêm hàm mới vào `RideQuery` (giao diện của module Đo) và báo Bảo |
| Q3 | Các chuyến lấy theo cùng bộ lọc với cước, đọc lúc xem |
| Q4 | Chuyến quên quẹt ra (`EXIT_INFERRED`) vẫn tính, đúng quãng đường đã ghi |
| Q5 | Số lượt là số chuyến thật của nhóm, không còn gán cứng 1 |
| Q6 | Vé tháng thiếu quãng đường thì trả rỗng và hiện "—" |
| Q7 | Bỏ cả số 16 và 24 lượt mặc định |
| Q9 | Mã và tên tuyến của dòng vé lượt lấy từ bảng tuyến |
| Q10 | Quãng đường 0 m hiện `0 km`, không nhầm với "không có số liệu" |

## 2.3. Thiết kế

```
Làm giàu dòng kỳ (SettlementLineEnricher)
  ├─ dòng vé tháng: như cũ, đọc dòng phân bổ theo tuyến
  └─ dòng vé lượt: gom ngày nhỏ nhất và lớn nhất của các dòng, gọi MỘT lần
       RideQuery.singleRideUsages(từ, đến)
         └─ RideJdbcRepository: nhóm theo (đơn vị, tuyến, ngày) cùng bộ lọc với tổng cước
            trả số chuyến, tổng mét, mã tuyến, tên tuyến
       khớp theo (đơn vị, tuyến, ngày) rồi gán vào dòng
```

Hai điểm thiết kế quan trọng. Một là bộ lọc chuyến được tách thành một hằng số dùng chung cho tổng cước và tổng quãng đường, nên số km và số tiền của một dòng luôn nói về cùng một tập chuyến. Hai là chỉ gọi một lần cho cả danh sách dòng, không truy vấn lặp theo từng dòng.

Phân biệt hai giá trị rỗng: tổng 0 m là một quãng đường thật (lên và xuống cùng điểm dừng), còn rỗng nghĩa là không chuyến nào có ghi quãng đường. Vì vậy truy vấn lấy tổng không bọc giá trị mặc định 0.

## 2.4. Rủi ro đã biết

Nếu chuyến được sửa sau khi kỳ đã chốt, quãng đường lúc xem có thể lệch số lúc chốt, vì dòng kỳ không lưu quãng đường. Số tiền không đổi vì số tiền đã lưu trên dòng. Hướng lưu cột vào `tblSettlementLine` cần đổi lược đồ nên người phụ trách đã không chọn.

## 2.5. Giao diện giữa các module

`RideQuery` thuộc module Đo. Task thêm một hàm mặc định trả danh sách rỗng, đặt cạnh `singleRideFares`, để các bản cài giả trong kiểm thử và bản chưa nối vẫn chạy.

## 2.6. Tên người đi ở dòng con của vé lượt

Người phụ trách yêu cầu thêm (12/11/2026): cột Hành khách của dòng con vé lượt hiện tên người đi lượt đó, thay cho dấu gạch. Vì một dòng gom nhiều chuyến của một (đơn vị, tuyến, ngày) theo quyết định Q83, một dòng có thể có nhiều hành khách. Thiết kế giữ nguyên cách gom và hiện tối đa ba họ tên, mỗi người một lần theo thứ tự chuyến đầu tiên, kèm "và N người khác" khi còn nữa. Chuyến không gắn hành khách tính là một khách vãng lai. Họ tên đầy đủ, giống dòng vé tháng trên cùng màn hình.

Tên lấy lúc đọc từ `tblRide.PassengerId` nối `tblPassenger`, qua `RideQuery.singleRideUsages`, cùng bộ lọc chuyến với tổng cước. Giới hạn ba tên giữ phản hồi nhỏ khi một tuyến có hàng nghìn chuyến mỗi ngày. Hai việc liên quan nhưng chưa làm vì ngoài yêu cầu: báo cáo PDF còn in "0 lượt, 0 km" cho dòng không có số liệu, và nhãn Metro của dòng con đang viết cứng theo mã tuyến.
