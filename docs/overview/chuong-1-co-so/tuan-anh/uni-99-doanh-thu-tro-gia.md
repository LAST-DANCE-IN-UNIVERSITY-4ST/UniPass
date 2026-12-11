Trạng thái dán: Chờ rà soát và approve 4
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm bước tính kỳ của module Chia & Duyệt - Kiên
Người phụ trách: Tuấn Anh
Mã Jira: UNI-99
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng (`.vibe/UNI-99/SPECS.md`), Quyết định 3316 mục 3.3, Nghị quyết 68/2026/NQ-HĐND Điều 8 khoản 1, thiết kế cơ sở dữ liệu nhóm Doanh thu và bù trừ (`docs/database/08-revenue-clearing.md`)

# Chương 1 — Cơ sở: doanh thu của người đi miễn vé do nhà nước chi trả

Chương này nêu bài toán, căn cứ và phạm vi của chức năng tính khoản tiền nhà nước phải trả cho nhà vận hành khi hành khách được đi miễn phí.

## 1.1. Bài toán

Có hai nhóm hành khách đi xe buýt mà không phải trả tiền vé. Nhóm thứ nhất là người được miễn vé theo đối tượng (người cao tuổi, trẻ dưới 6 tuổi, hộ nghèo, người khuyết tật, người có công). Nhóm thứ hai là mọi hành khách đi trọn một chuyến buýt có trợ giá trong Vành đai 1, được miễn từ 01/07/2026 đến 30/06/2027. Nhà vận hành vẫn chở các khách này nên vẫn phải nhận tiền, và tiền đó do ngân sách nhà nước chi trả. Trước chức năng này, hệ thống không sinh dòng tiền nào cho hai nhóm trên, nên sao kê của nhà vận hành thiếu khoản trợ giá.

## 1.2. Căn cứ

| Quy định | Nội dung | Nguồn |
|---|---|---|
| Quyết định 3316, mục 3.3 | Doanh thu của vé miễn phí tính từ quãng đường đi trung bình của người miễn phí so với người dùng vé tháng và giá vé tháng ưu tiên | `docs/database/08-revenue-clearing.md` §4.5 |
| Nghị quyết 68/2026/NQ-HĐND, Điều 8 khoản 1 | Chuyến buýt có trợ giá trong Vành đai 1 được miễn từ 01/07/2026 đến 30/06/2027 | `CLAUDE.md` |
| Giá vé tháng ưu tiên | 250.000 đồng, đọc từ bảng giá | `docs/database/04-fare-product-catalog.md` §4.5 |

## 1.3. Mục tiêu và phạm vi

1. Tính mỗi tháng tổng tiền trợ giá của nhóm miễn theo đối tượng, theo công thức của Quyết định 3316.
2. Chia tổng đó về từng tuyến theo trọng số DTi.
3. Tính riêng tiền trợ giá của các chuyến Vành đai 1: cước buýt điện tử của cặp điểm (3.000 + 450 mỗi km), không làm tròn lên.
4. Đưa cả hai khoản vào kỳ bù trừ tháng dưới dạng dòng nguồn tiền "ngân sách" để sao kê và bước duyệt của Sở Tài chính dùng.

Chưa xây dựng: bảo hiểm hành khách, miễn vé ngày lễ và Tết, màn hình và đường dẫn API riêng (chức năng chạy tự động khi kỳ được tính hoặc tính lại).

**Kết đoạn.** Chương này nêu hai nhóm hành khách đi miễn, căn cứ tính tiền và bốn mục tiêu của chức năng.

## Tài liệu tham chiếu

[1] Phân tích yêu cầu UNI-99, các mục trả lời Q1 đến Q16. (.vibe/UNI-99/SPECS.md)

[2] Thiết kế nhóm Doanh thu và bù trừ, mục 4.5 đến 4.9. (docs/database/08-revenue-clearing.md)
