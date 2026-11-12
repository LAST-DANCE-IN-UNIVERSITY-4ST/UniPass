Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-84
Nguồn tham chiếu: `.vibe/UNI-84/SPECS.md` §6, `.vibe/UNI-84/PLAN.md`, `.vibe/UNI-84/TEST.md`

# Chương 3 — Cài đặt và kiểm thử quãng đường của dòng vé lượt

## 3.1. Cài đặt phía server

Backend Spring Boot 3.4, Java 21. Task không thêm endpoint và không đổi lược đồ.

| Tệp | Việc |
|---|---|
| `domain/clearing/SingleRideUsage.java` | Bản ghi mới: đơn vị, tuyến, ngày, số chuyến, tổng mét, mã và tên tuyến |
| `service/RideQuery.java`, `service/impl/RideQueryImpl.java` | Hàm mới `singleRideUsages(từ, đến)`, mặc định trả rỗng, bản thật ghi log và `tblSystemLog` |
| `repository/RideJdbcRepository.java` | Truy vấn `aggregateSingleRideUsages`; bộ lọc chuyến tách thành hằng số dùng chung với tổng cước |
| `service/impl/SettlementLineEnricher.java` | Nhánh vé lượt gọi một lần theo khoảng ngày rồi khớp theo (đơn vị, tuyến, ngày) |
| `dto/response/clearing/SettlementLineResponse.java` | Mô tả trường (OpenAPI) nói rõ khi nào rỗng |

Mapper `SettlementRunMapper` không đổi vì đã mang đủ bốn giá trị làm tham số.

## 3.2. Cài đặt phía giao diện

`lineMetrics.ts` có ba hàm thuần: `lineDistanceKm` (mét sang km, rỗng khi API không trả), `sumKnown` và `sumKnownKm` (tổng bỏ qua giá trị rỗng). `SettlementBreakdownTreeTable.tsx` bỏ các số 22, 13, 16, 24 mặc định, hiện "—" khi rỗng và `0 km` khi API trả 0.

## 3.3. Kiểm thử

33 ca, tất cả đạt, kết quả điền bằng `scripts/test-report.mjs`. Phần tên người đi thêm các ca T23 đến T33: bản ghi dòng mang đúng ba tên và số người (T23, T24, T25); truy vấn trên PostgreSQL thật lấy ba tên đầu theo chuyến đầu tiên, mỗi người một lần, khách vãng lai tính một người, người chỉ có chuyến tiền mặt không được liệt kê (T26, T27, T28, T33); hàm `riderSummary` và màn hình hiện tên, "và N người khác", "Khách vãng lai" (T29 đến T32).

| Nhóm | Ca | Nội dung |
|---|---|---|
| Đơn vị backend (`SettlementLineEnricherTest`) | T01 đến T09, T17, T18 | Quãng đường, số lượt, tên tuyến đúng nhóm; không khớp thì rỗng; hai tuyến không lẫn; một lần gọi cho cả danh sách; vé tháng giữ nguyên; số tiền khóa 8.595 không đổi; 0 m ra 0 |
| Kịch bản backend trên PostgreSQL thật (`SingleRideUsageScenarioTest`) | T10, T11, T18, T19 | Chuyến hoàn tất cộng chuyến quên quẹt ra; chuyến tiền mặt và chuyến chưa thu bị loại; tổng cước và tổng quãng đường cùng một tập chuyến; 0 m ra 0; không có quãng đường ra rỗng |
| Đơn vị giao diện (`lineMetrics.test.ts`) | T12 đến T14, T21, T22 | Không còn số 22 hay 13; 3.500 m ra 3,5 km; 0 m ra 0; tổng bỏ giá trị rỗng |
| Màn hình (`lineKilometres.test.tsx`) | T15, T16, T20 | "—" khi không có số liệu, `3,5 km` và `2` khi có, `0 km` khi 0 |

Hồi quy backend: `OperatorStatementScenarioTest` (46), `SettlementRunScenarioTest` (38), `SettlementCalculatorTest` (16), `ClearingSchemaScenarioTest` (74), `NotificationSettlementScenarioTest` (11), `SettlementApprovalScenarioTest` (32), `RideQueryScenarioTest`, `RideHistoryScenarioTest`, `RideHistoryFilterScenarioTest` đều đạt.

## 3.4. Giới hạn đã biết

Vòng rà soát thứ nhất kết luận khớp đặc tả, không có lỗi nghiêm trọng, còn một số điểm nhỏ được ghi nhận như giới hạn của bản này.

| Mã | Giới hạn | Ảnh hưởng |
|---|---|---|
| F-02 | Khi một nhóm có cả dòng có quãng đường và dòng rỗng (ví dụ vé tháng có phân bổ 0 m cùng vé lượt), dòng cha và dòng Tổng chỉ cộng các giá trị có, và không có dấu hiệu "một phần" | Đúng B7 (không cộng số không có) nhưng tổng km có thể nhỏ hơn thực mà màn hình không báo thiếu. Có thể thêm chú thích "một phần" nếu người phụ trách muốn |
| F-03 | Khi sắp theo km, dòng rỗng được xếp như nhỏ hơn 0 km | Sắp tăng dần thì "—" đứng trước `0 km` |
| F-01 | Mỗi lần xem sao kê hoặc kỳ có dòng vé lượt, `RideQueryImpl.singleRideUsages` ghi thêm một dòng `tblSystemLog` | Bảng log thêm dòng cho thao tác chỉ đọc, cùng khuôn với `singleRideFares` |
| F-04 | Nhãn đơn giá nhận diện metro theo chuỗi "metro" trong tên tuyến, nay áp cả cho dòng vé lượt vì dòng đã có tên tuyến | Tuyến buýt có "metro" trong tên có thể hiện nhãn đơn giá metro. Chưa có trong dữ liệu thử |
| Chưa có ca | Chưa có ca kiểm thử cho tuyến đã bị xóa khỏi `tblRoute` (mã và tên tuyến rỗng nhưng quãng đường vẫn có) | Hành vi chưa được test |

Các điểm này không đổi số tiền.

## 3.5. Điểm cần nói rõ

Hai nhóm lỗi xuất hiện trong lần chạy rộng và không liên quan task này:
- `TapRideScenarioTest.T6` lỗi vì không tìm thấy ga `METRO_G01` trong dữ liệu mạng lưới thật. Tệp test, seed và tap không nằm trong thay đổi của task.
- Chạy toàn bộ kiểm thử giao diện có 11 ca lỗi ở các tệp đăng nhập, quyền thẻ, thông báo, gợi ý, ví và điều hướng. Không tệp nào dùng bảng chi tiết kỳ hoặc `lineMetrics`.

Cả hai chưa được chạy lại trên bản gốc để đối chiếu.

## 3.6. Dữ liệu thử

Dòng vé lượt của kỳ thử có quãng đường 0 m vì chuyến lên và xuống cùng một điểm dừng. Giao diện hiện `0 km`, đúng với dữ liệu. Nếu cần minh họa quãng đường thật cho báo cáo, nên tạo chuyến thử có hai điểm dừng khác nhau.

## 3.7. Phạm vi kiểm tra của phần tên người đi

Phần tên người đi (T23 đến T33) được kiểm bằng kiểm thử, hồi quy backend (`OperatorStatementScenarioTest`, `SettlementRunScenarioTest`, `SettlementCalculatorTest`, `SettlementApprovalScenarioTest`, `RideQueryScenarioTest`, `RideHistoryFilterScenarioTest` đều đạt), kiểm tra kiểu, eslint, từ điển i18n, quy tắc design token và bản build. Phần này chưa qua vòng rà soát tự động theo yêu cầu của người phụ trách vì task gấp; hai vòng rà soát trước đó chỉ phủ phần quãng đường, số lượt và tên tuyến.
