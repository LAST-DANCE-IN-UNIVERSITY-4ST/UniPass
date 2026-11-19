# Sổ chứng cứ — Chương IV, mục 4.1 đến 4.5

Mã kho: 765218f (nhánh feat/UNI-96, chứa origin/develop). Ngày kiểm: 18/11/2026. Chủ phần: người vận hành (một lượt, nhiều mục). Trạng thái: DRAFTED (chưa qua cổng 4, chưa ghi vào Doc).

Gợi ý vé (ticket recommendation) đã bị bỏ ngày 17/11/2026 theo quyết định của người vận hành. Mã vẫn còn trong kho: bộ điều khiển và dịch vụ gợi ý vé, màn hình `recommendations`, thư mục `api/` (FastAPI) và bảng của nó. Báo cáo theo quyết định, không nêu phần này. Con số về bảng và điểm cuối API không đưa vào văn bản vì đã lẫn phần này. Gợi ý hành trình (UNI-91, UNI-95) giữ lại.

| # | Mục | Khẳng định | Nguồn | Vị trí | Trạng thái |
|---|---|---|---|---|---|
| 0 | 4.1 | Nhóm điều tra nghiệp vụ, tìm tài liệu, phân tích, thiết kế bảng từ 01/08/2026, rồi mới triển khai | Lời người vận hành, 18/11/2026 | | Required (nguồn là người vận hành; kho mã không có dấu vết trước 04/10, nên chưa Implemented/Verified) |
| 1 | 4.1 | Kho mã bắt đầu 04/10/2026 với tài liệu thiết kế CSDL | `git log --reverse` | commit 4879142 | Implemented (lịch sử git) |
| 2 | 4.1 | Kế hoạch bảy mốc ngày 07/10/2026 | `docs/database/00-danh-gia-va-pham-vi.md` §4 | bảng Lịch | Required |
| 3 | 4.1 | Máy chủ và lược đồ đầu tiên 14/10; khung web 14/10 | `git log --diff-filter=A` | V01, frontend/package.json | Implemented |
| 4 | 4.1 | Ngày hoàn thành từng chức năng (26/10 đăng nhập, 27/10 giá, 28/10 ví, 30/10 đơn vé, 31/10 lược đồ bù trừ, 01/11 kỳ và duyệt, 02/11 phân bổ, 03/11 quẹt thẻ, 04/11 đồng bộ quy trình, 10-11/11 cổng thanh toán, 12/11 thông báo và app di động, 13/11 thống kê, 16-17/11 căn cước, ca xe, gợi ý hành trình, hoàn chênh lệch) | `git log` các commit mang mã UNI-13…UNI-91; `git log --diff-filter=A` cho DtiAllocationCalculator (02/11), mobile (12/11), NotificationController (12/11) | | Implemented. **Ngày là ngày commit, chưa đối chiếu bản xuất Jira** |
| 5 | 4.1 | Phân công đổi 11/10, 26/10, 16/11/2026 | `docs/report/00-phan-cong.md` | đầu file | Required |
| 6 | 4.2 | Phạm vi 48 bảng P0 + 3 bảng thông báo P1 (12/11) | `00-danh-gia-va-pham-vi.md` §3 | | Required |
| 7 | 4.2 | Giá lượt 8.595 / 18.625 / 4.000; 216.585 + 83.415 | `CLAUDE.md` (số bắt buộc), trích không tính lại | | Required. Kết quả chạy: xem TEST.md từng task, chưa có bản tổng hợp, văn bản không nói "đã kiểm thử đạt" |
| 8 | 4.2 | Đóng chuyến quên xuống khi quẹt lên chuyến mới, giữ hold, `ReleasedAmountVnd = 0` | `RideJdbcRepository.closeAsExitInferred`, gọi ở `TapServiceImpl.java:643` | | Implemented, **người đọc cần xác nhận nhánh gọi** |
| 9 | 4.2 | Không có tác vụ định kỳ đóng chuyến | `grep @Scheduled`: chỉ thông báo, tự xác nhận sao kê, đối soát nạp ví, suy ra đối tượng | | Implemented (vắng mặt) |
| 10 | 4.2 | Dòng tiền mặt = 0, chưa xây | `docs/database/08-revenue-clearing.md` §9 (30/10/2026, UNI-55 Q11) | | Required, chưa Implemented |
| 11 | 4.2 | Thông báo trong app và email đã xây (P1 12/11) **nhưng CLAUDE.md liệt kê thông báo ngoài đợt** | `00-danh-gia` §3 dòng P1; `NotificationController.java`; `CLAUDE.md` | | **CONFLICT nhẹ**. Chọn bản ghi ngày sau (12/11) vì có mã; ghi chú trong văn bản. Người vận hành xác nhận |
| 12 | 4.2 | Số tệp kiểm thử: 152 (server), 90 + 5 (web), 5 (mobile) | `find` tại 765218f | | Implemented. Đếm tệp gồm cả tệp của phần gợi ý vé đã bỏ chưa gỡ, **lệch nhỏ** |
| 13 | 4.2 | Trợ lý hội thoại: thiết kế, chưa xây | SKILL.md bước 9 | | Proposed. **Không có `docs/report/input/ai-chatbot-agent.md` trong kho**; câu 6 của 4.5 là hướng đề xuất, cần người vận hành xác nhận nguồn |
| 14 | 4.3 | Đối chiếu quy trình 07/10 (cước, một thẻ, thẻ cứng) | `00-danh-gia` §1 | | Required |
| 15 | 4.3 | Vành đai 1: chốt 16/11/2026, cả điểm lên và xuống | `00-danh-gia` §1; `CLAUDE.md`; `.vibe/UNI-90/SESSION.md` dòng 14 | | Required |
| 16 | 4.3 | Duyệt đổi cấu hình 30/10; Sở Xây dựng → Sở GTVT 04/11 | `08-revenue-clearing.md` §9; `.vibe/UNI-73/SPECS.md` B1 | | Required |
| 17 | 4.3 | Rà soát quẹt thẻ: nhiều phát hiện Major, chỉ mục một chuyến mở mỗi thẻ 03/11 | `.vibe/UNI-100/REVIEW.md` F1–F10; `07-afc-events-rides.md` §7 | | Required. **Kết quả sửa từng F chưa xác nhận hết** |
| 18 | 4.3 | Metro trả bằng ví 13/11: sàn 8.000, không hold, trừ lúc ra | `05-account-wallet.md` §7, `07-afc-events-rides.md` §7 | | Required |
| 19 | 4.3 | Cột Direction char(2) → varchar(3), 05/11 | `06-ticket-sales.md` §7 | | Required |
| 20 | 4.3 | Bảng giờ xuất bến, giờ tàu, điểm dừng hiển thị, 11/11 | `02-organization-network.md` §7 | | Required |
| 21 | 4.3, 4.4 | Quy tắc: nguồn cho mọi câu; một công thức một nơi; không tự đổi lược đồ | `CLAUDE.md` | | Required |
| 22 | 4.5 | Các hạng mục tương lai | `00-danh-gia` §3-4, `08` §9, `07` §7 | | Proposed |

## Câu hỏi mở cho người vận hành

1. Bảng 4.1: có bản xuất danh sách công việc để thay ngày commit không?
2. Mục 4.5 số 6 (trợ lý hội thoại): file nguồn `docs/report/input/ai-chatbot-agent.md` không có; giữ, bỏ hay cung cấp nguồn?
3. Thông báo: giữ dòng "đã xây dựng" (theo bản ghi 12/11) không?
4. Bảng 4.3 dòng 5: xác nhận từng phát hiện đã sửa ra sao.
5. Hình 4.1, 4.2, 4.3: vẽ hay bỏ? (xem các ghi chú trong bản nháp)
6. Chuyển cổng nạp ví từ VNPay (10/11) sang ZaloPay (11/11): không có lý do trong kho nên bản nháp không viết. Muốn đưa vào 4.3 thì cần lý do.
