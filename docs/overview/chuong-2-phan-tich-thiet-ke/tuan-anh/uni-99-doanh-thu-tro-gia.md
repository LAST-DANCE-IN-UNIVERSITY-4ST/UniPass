Trạng thái dán: Chờ approve 4 (còn một lệch F1, xem mục 2.5 và 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm bước tính kỳ của module Chia & Duyệt - Kiên
Người phụ trách: Tuấn Anh
Mã Jira: UNI-99
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng (`.vibe/UNI-99/SPECS.md`), Quyết định 3316 mục 3.3, Nghị quyết 68/2026/NQ-HĐND Điều 8 khoản 1, thiết kế cơ sở dữ liệu nhóm Doanh thu và bù trừ (`docs/database/08-revenue-clearing.md`)

# Chương 2 — Phân tích và thiết kế doanh thu trợ giá cho người đi miễn vé

Chương này nêu tác nhân, quy tắc tính có số, luồng xử lý và dữ liệu của chức năng.

## 2.1. Tác nhân và yêu cầu

| Tác nhân | Việc |
|---|---|
| Người lập kỳ (Trung tâm điều hành, Kiên) | Mở và tính kỳ tháng. Hệ thống tự tính trợ giá trong lúc tính kỳ |
| Nhà vận hành | Thấy khoản trợ giá trên sao kê của mình, riêng với doanh thu hành khách |
| Sở Giao thông Vận tải, Sở Tài chính | Duyệt kỳ. Kỳ có trợ giá lớn hơn 0 phải qua cả Sở Tài chính |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Nhóm miễn theo đối tượng (mục 3.3 Quyết định 3316):
- Chỉ đếm chuyến đã hoàn tất. Mỗi người đếm một lần dù đi nhiều chuyến.
- Giá trị một vé = tổng mét của người miễn × số người vé tháng × giá ưu tiên ÷ (số người miễn × tổng mét của người vé tháng). Chỉ cắt phần lẻ dưới 1 đồng ở bước cuối. Tổng = giá trị một vé × số người miễn.
- Ví dụ: 3 người miễn đi 30.000 m, 2 người vé tháng đi 40.000 m, giá 250.000 đồng. Mỗi vé 125.000 đồng, tổng 375.000 đồng. Chia về hai tuyến theo trọng số 651.200 và 250.800 được 270.732 và 104.268 đồng.
- Có người miễn nhưng không có người vé tháng: báo lỗi `FREE_SUBSIDY_COHORT_EMPTY`. Không có người miễn: một dòng tổng 0.

Chuyến Vành đai 1 (chỉ buýt có trợ giá, không phải metro, không phải buýt du lịch):
- Mỗi chuyến đã hoàn tất = 3.000 + 450 × số km, cắt phần lẻ dưới 1 đồng. Chuyến 6.000 m là 5.700 đồng, chuyến 1.234 m là 3.555 đồng, tổng 9.255 đồng.
- Chuyến còn mở (không quẹt ra) trả 0 và chỉ được đếm vào số chuyến ngoại lệ.

## 2.3. Luồng xử lý

1. Người lập kỳ bấm tính (hoặc tính lại) kỳ tháng.
2. Module Chia & Duyệt gọi giao diện `FreeTicketSubsidy` của module Thu, không đọc bảng chuyến trực tiếp.
3. Module Thu hủy bản tính cũ của tháng, tính lại hai khoản, lưu bảng tính và dòng chia tuyến, rồi trả danh sách dòng trợ giá.
4. Module Chia & Duyệt ghi các dòng với nguồn tiền `STATE_SUBSIDY`, cộng vào cột trợ giá của sao kê và tổng kỳ.
5. Kỳ có trợ giá lớn hơn 0 chờ thêm Sở Tài chính duyệt (quy tắc có sẵn).
Kỳ ngày hoặc kỳ không đủ một tháng lịch bị từ chối với `SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED`.

## 2.4. Dữ liệu liên quan

Bốn bảng mới (V57): `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine`, `tblRing1SubsidyCalc`, `tblRing1SubsidyLine`. Bảng `tblSettlementLine` thêm cột `SourceRing1CalcId` và loại `RING1_SUBSIDY`.

## 2.5. Điểm chưa chốt

Bốn câu của rà soát vòng 1 đã được người vận hành trả lời ngày 09/12/2026 "theo đề xuất" (câu 3: ràng buộc nới thành một chiều):
- Câu 1: tháng có người đi miễn nhưng không có giá vé tháng ưu tiên còn hiệu lực ngày đầu tháng. Hiện hệ thống báo lỗi và chặn cả kỳ. Spec không nêu nhánh này. Đề xuất: giữ chặn kỳ.
- Câu 2: chuyến Vành đai 1 đã hoàn tất nhưng thiếu giá mở cửa, giá theo km hoặc cự ly. Hiện hệ thống báo lỗi và chặn cả kỳ, không tính 0 và không bỏ qua. Spec không nêu nhánh này. Đề xuất: giữ chặn kỳ và báo số chuyến lỗi.
- Câu 3: ràng buộc dữ liệu mới bắt mọi dòng nguồn ngân sách phải thuộc hai loại trợ giá, chiều ngược này không có trong spec và có thể chặn dòng điều chỉnh sau này. Đề xuất: chỉ giữ chiều thuận.
- Câu 4: mã băm đầu vào của kỳ chưa phủ dữ liệu trợ giá. Chuyến Vành đai 1 còn mở ở tháng M, quẹt ra sau khi kỳ M đã tính, làm kỳ đã nộp thiếu khoản trợ giá mà không có cảnh báo. Đề xuất: chấp nhận cho bản demo và tính lại kỳ để lấy chuyến quẹt ra muộn.

Các giới hạn đã biết:
- Mã băm đầu vào của kỳ chưa phủ dữ liệu trợ giá (liên quan câu 4).
- Chuyến quẹt vào nhưng không quẹt ra bị bỏ qua khi tính nhóm miễn theo đối tượng.

**Kết đoạn.** Chương này nêu hai công thức có số, luồng gọi giữa hai module, bốn bảng dữ liệu mới và bốn quyết định đã chốt.

## Tài liệu tham chiếu

[1] Phân tích yêu cầu UNI-99, mục 4 và mục 6. (.vibe/UNI-99/SPECS.md)

[2] Thiết kế nhóm Doanh thu và bù trừ, mục 4.5 đến 4.9. (docs/database/08-revenue-clearing.md)
