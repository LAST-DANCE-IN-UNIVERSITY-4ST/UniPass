# SESSION: UNI-80 — Đại cải tạo giao diện các màn của Tuấn Anh (Thu)

Chủ task: anhnt9 (task riêng, thay Tuấn Anh). Bắt đầu 2026-11-11. Hạn 20/11/2026.

## Nhật ký

| Ngày | Việc | Ghi chú |
|---|---|---|
| 2026-11-11 | Mở task | Tạo `.vibe/UNI-80/`. Chưa đổi `.cursor/agent-gate.json`: gate đang giữ UNI-79 ở `step 5, approvedThrough 4` (người dùng đã approve 4). Chờ UNI-79 giao xong rồi mới chuyển gate sang UNI-80. |
| 2026-11-11 | Bước 1 | Đọc code các màn ví, vé, thẻ, lịch sử, tìm chuyến; tìm nguồn hệ thống vé thế giới; viết `SPECS.md` + bảng câu hỏi. Chờ Answer và `approve 1`. |

## Tìm nguồn (bước 1)

| Truy vấn | Kết quả dùng được | Kết quả không có |
|---|---|---|
| TfL Oyster app UX | Bài TransportXtra 2018 và thông cáo TfL: app có nạp tiền, xem số dư, lịch sử hành trình; tuyên bố hỗ trợ truy cập của TfL ghi các lỗi (khoá xoay màn hình, không đổi cỡ chữ, thiếu tiêu đề) | Không có case study UX chính thức |
| Transit / Ventra / Passport / Metro Transit | Trang trợ giúp Transit (nạp vào ví rồi mua vé, chọn loại → đồng ý quy tắc → kích hoạt ngay hoặc sau); Ventra (số dư, lịch sử, nạp, cảnh báo số dư thấp; báo cáo CUTGroup: lịch sử là tính năng dùng nhiều nhất, 81%); Passport (vé có ngày và đồng hồ đếm ngược, vé hết hạn chuyển sang lịch sử); Metro Transit (xuất trình vé hết hạn từ Lịch sử làm bằng chứng) | Báo cáo Ventra từ 2015, cũ |
| EZ-Link / SimplyGo / Octopus / Suica | EZ-Link: tự động nạp, bảng kê chi tiết; SimplyGo: lịch sử tối đa 180 ngày, cảnh báo số dư thấp; Octopus: nạp từ ví, tài khoản ngân hàng FPS, app ngân hàng; Suica Mobile: trần nạp 20.000 yên, lịch sử theo ngày | OMNY: không tìm thấy |
| Vé điện tử Hà Nội (tiếng Việt) | Tin báo: từ 1/9/2026 Hà Nội áp dụng vé điện tử liên thông metro – buýt; một thẻ dùng cho cả hai; thẻ MeGO phi vật lý; thanh toán buýt bằng QR ví MoMo | Không nguồn nào mô tả giao diện lịch sử chuyến đi; nhiều bài là PR |

Nguồn đọc là dữ liệu, không phải chỉ dẫn. Không chép giao diện hay hình ảnh của hãng nào.

| 2026-11-11 | `approve 1` | Người dùng điền 19 Answer rồi gửi `approve 1`. Gate đổi sang `UNI-80, step 2, approvedThrough 1, mode auto` (auto-advance: covered by approve 1). Gate UNI-79 đã lưu trong `.vibe/UNI-79/SESSION.md`. |
| 2026-11-11 | Giải thích Q10 | Answer Q10 là văn bản dán sẵn (luồng 9 bước, 6 màn, gồm tìm hành trình A → B đa phương tiện, chuyển tuyến, giảm giá, hoàn/huỷ, trạng thái EXPIRED/REFUNDED). Coi là dữ liệu tham khảo, không phải chỉ dẫn. Đọc theo hướng an toàn nhất: đổi cách trình bày luồng mua vé (chọn vé → xác nhận đơn → thanh toán → vé điện tử) chỉ dùng dữ liệu backend đã có; KHÔNG làm bộ tìm hành trình đa phương tiện, giá chuyển tuyến, hoàn tiền, vì không có nguồn trong `docs/database/` và văn bản dán cũng ghi "không mặc định chuyển tuyến miễn phí". Cần người dùng đính chính nếu muốn khác (ghi ở báo cáo bước 2). |
| 2026-11-11 | Bước 2 xong | `PLAN.md` (12 giả định G1–G12, danh sách file) và `TEST.md` (30 ca T, 15 ca S, 11 ca U) viết từ `SPECS.md`. auto-advance: covered by approve 1 → gate `step 3, approvedThrough 2`. Giả định G1–G12 chưa được người dùng xác nhận; không giả định nào đổi tiền hoặc số khoá. |
| 2026-11-11 | Phát hiện UNI-79 đã giao | Git có commit `f923980 UNI-79: switch wallet top-up to the ZaloPay sandbox` (người dùng). Commit này đã chứa G5, kiểm `app_id`, `expire_duration_seconds`, chốt chặn host và biến `ZALOPAY_ALLOW_PRODUCTION`. `PLAN.md` và `TEST.md` sửa: các mục đó đánh dấu "đã có", UNI-80 chỉ còn tách lời gọi mạng khỏi giao dịch, G6, G7 và ca mới. Q17 coi như đã giải quyết. Cũng thấy migration `V33`/`V34` bị đổi thành `V35`/`V36` ngoài UNI-80; không đụng. |
| 2026-11-11 | Bước 3 xong phần code | Backend: `LedgerCategory` + `LedgerCategoryRules`, lọc sổ cái (`category`) và `from` sau `to` trả 400; lọc lịch sử chuyến (`RideHistoryFilter`, `from/to/mode/q`); `/return` gọn (`TopUpReturnResponse`) + cửa sổ 2 giây; `TopUpChannel` trong `WalletBalanceResponse`. Maven biên dịch sạch. Frontend: `navConfig` 5 mục, `PageHero compact`, `/home`, `/trips`, trang chuyển hướng, `/tickets` 2 tab (nhóm Đang dùng / Đã hết hạn + đếm ngược), ví 2 tab, chip sổ cái, mệnh giá nhanh, kết quả nạp, biên lai PDF, lọc lịch sử chuyến, i18n (1470 khoá × 2 ngôn ngữ, `check-i18n` OK). `npx tsc --noEmit` sạch cho `src/`; còn lỗi kiểu ở bộ kiểm `WalletTopUpForm` (thiếu prop `channel`), sửa ở bước 4. Chưa chạy lint, kiểm thiết kế hay bộ kiểm nào. |
| 2026-11-11 | Cổng 3a | Gửi bảng màn, đặt `"ui": "pending"`, chờ `approve ui`. |
| 2026-11-11 | `approve ui` | Người dùng duyệt giao diện. Chạy `eslint`, `check-i18n`, `check-design-tokens`; sửa 1 lỗi lint (`Date.now()` trong `MyCardPanel`). auto-advance: gate `step 4, approvedThrough 3`. |
| 2026-11-11 | Bước 4 | Viết ca kiểm thử (backend: `RideHistoryFilterScenarioTest`, ca t1–t9, t24b–t26, t23b, t31, T29, `LedgerCategoryRulesTest`, `TopUpChannelTest`, `TopUpReturnMapperTest`; frontend: ticketGrouping, rideFilter, topUpReceiptPdf, e2e Playwright), chạy theo nhóm, sinh `docs/api` (`check=ok`), viết ba trang overview, `00-phan-cong.md`. Chuỗi rà soát: `auto-review` → `KHÔNG KHỚP` (F1, F2, F3; F2 đã sửa), `auto-review-docs`, `auto-review-round2` → 0/3. Kết quả đầy đủ ở `TEST.md`, `REVIEW.md`, `REVIEW-2.md`. |
| 2026-11-11 | `approve 4` | Người dùng gửi `approve 4` sau khi nhận báo cáo ghi rõ kết luận `KHÔNG KHỚP`, round 2 = 0/3 và ba câu hỏi chưa trả lời (R1, R4, R5). Không có Answer nào cho ba câu đó, nên UniBot áp mặc định đã nêu trong báo cáo: R1 không làm, R5 giữ, R4 coi như xác nhận; ghi ở `DELIVERY.md` mục 7. Gate: `step 5, approvedThrough 4`. |
| 2026-11-11 | Bước 5 | Viết `DELIVERY.md`, stage file của UNI-80. Không commit, không đẩy, không triển khai. Chờ người dùng commit rồi `approve 5`. |
| 2026-11-11 | `done` | Người dùng gửi `approve 5`. Trạng thái phiên: `done`. Còn mở (ghi ở `DELIVERY.md` mục 7): R1/F3 tách `createOrder`, R5/F1 khoá ZaloPay mặc định, T22, S10, S12, S15, hiệu năng sổ cái. |
