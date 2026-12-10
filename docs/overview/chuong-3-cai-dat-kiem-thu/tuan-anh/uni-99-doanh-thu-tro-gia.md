Trạng thái dán: Chờ approve 4 (còn một lệch F1, xem mục 2.5 và 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm bước tính kỳ của module Chia & Duyệt - Kiên
Người phụ trách: Tuấn Anh
Mã Jira: UNI-99
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng (`.vibe/UNI-99/SPECS.md`), Quyết định 3316 mục 3.3, Nghị quyết 68/2026/NQ-HĐND Điều 8 khoản 1, thiết kế cơ sở dữ liệu nhóm Doanh thu và bù trừ (`docs/database/08-revenue-clearing.md`)

# Chương 3 — Cài đặt và thử nghiệm: doanh thu trợ giá cho người đi miễn vé

Chương này nêu cách cài đặt, kết quả kiểm thử đối chiếu với đặc tả và các giới hạn của chức năng.

## 3.1. Cách triển khai

Hai bộ công thức thuần số nguyên nằm ở `FreeTicketRevenueCalculator` và `Ring1SubsidyCalculator`. `FreeTicketSubsidyImpl` đọc dữ liệu chuyến bằng `SubsidyJdbcRepository`, ghi bốn bảng của V59 và trả danh sách `SubsidyLine`. `SettlementRunServiceImpl` gọi giao diện `FreeTicketSubsidy` khi tính hoặc tính lại kỳ tháng và khi hủy kỳ. `SettlementCalculator` cộng dòng trợ giá vào cột trợ giá, không vào doanh thu gộp.

## 3.2. Giao diện và giao tiếp

Không thêm đường dẫn API hay màn hình. Giá trị `RING1_SUBSIDY` thêm vào loại doanh thu của dòng kỳ nên `docs/api/` được sinh lại (09/12/2026) và kiểm `--check` đạt.

## 3.3. Kiểm thử

| Nhóm | Lớp kiểm thử | Kết quả |
|---|---|---|
| Công thức nhóm miễn theo đối tượng (125.000, 375.000, 41.666, 124.998, lỗi, 0) | `FreeTicketRevenueCalculatorTest` | Đạt 5/5 |
| Công thức Vành đai 1 (5.700, 3.555, thiếu dữ liệu) | `Ring1SubsidyCalculatorTest` | Đạt 3/3 |
| Chia theo trọng số (216.585 + 83.415; 270.732 + 104.268) | `DtiAllocationCalculatorTest` | Đạt 10/10 |
| Sao kê, trợ giá không vào doanh thu gộp | `SettlementCalculatorTest` | Đạt 19/19 |
| Dữ liệu thật, T1 đến T10, T12, T14, T15 | `FreeTicketSubsidyScenarioTest` | Đạt 12/12 |
| Kỳ tháng, sao kê, bước Sở Tài chính (T11, T13, T14, T16) | `SettlementRunSubsidyScenarioTest` | Đạt 3/3 |
| Cấu trúc dữ liệu V59 | `SchemaMigrationTest`, `ClearingEnumsTest` | Đạt |

## 3.4. Kết quả đối chiếu với đặc tả

Các số kỳ vọng lấy từ ví dụ Q15, ca bắt buộc 216.585 + 83.415 và công thức cước buýt. Hai số 270.732 + 104.268 và 124.998 là số học từ quy tắc đã chốt, người vận hành kiểm lại.

Kết luận đối chiếu: chưa nói khớp spec. Bốn câu hỏi quan trọng (chương 2 mục 2.5) chưa có trả lời. Ngoài ra ca kiểm thử kỳ ngày ghi đạt nhưng chỉ kiểm việc hàm trợ giá từ chối một ngày đơn lẻ. Nhánh bỏ qua trợ giá khi kỳ không phải kỳ tháng chưa có ca kiểm thử qua đường gọi thật. Rủi ro thấp vì hiện chỉ tạo được kỳ tháng.

## 3.5. Giới hạn

- Hồi quy 601 test có 7 lỗi ở `Uni95Journey*Test`. Chưa kiểm được đó là lỗi có sẵn trên nhánh `develop` hay do thiếu hai biến môi trường hành trình.
- Nhánh kỳ ngày chưa có ca kiểm thử qua đường gọi thật (phát hiện F1 của rà soát).
- Mã băm đầu vào của kỳ không phủ dữ liệu trợ giá.
- Chuyến suy ra điểm ra hoặc còn mở bị bỏ qua ở nhóm miễn theo đối tượng.

## 3.6. Tham chiếu mã nguồn

`server/src/main/resources/db/migration/V59__free_ticket_subsidy.sql`; `server/src/main/java/vn/unipass/service/impl/FreeTicketSubsidyImpl.java`; `service/calculator/FreeTicketRevenueCalculator.java`; `service/calculator/Ring1SubsidyCalculator.java`; `service/impl/SettlementRunServiceImpl.java`.

**Kết đoạn.** Chương này nêu cách cài đặt, các ca kiểm thử của chức năng ghi đạt, và các giới hạn cùng câu hỏi mở còn lại.

## Tài liệu tham chiếu

[1] Bảng kết quả kiểm thử của chức năng. (.vibe/UNI-99/TEST.md)
