# DELIVERY — UNI-90, phần B: hoàn tiền khi hồ sơ miễn giảm được duyệt sau khi đã mua vé tháng

Ngày: 17/11/2026. Phạm vi file bên dưới là phần B (hoàn tiền miễn giảm, hóa đơn, thông báo, mail). Các phần trước của UNI-90 đã nằm trong các commit trước.

## 1. Tóm tắt những gì đã làm

- **Hoàn tiền tự động.** Khi nhân viên duyệt hồ sơ miễn giảm, hệ thống hoàn phần chênh lệch giá cho vé tháng (mọi loại) khách đã mua sau khi nộp hồ sơ và trước khi được duyệt, còn hiệu lực. Vé chưa quẹt hoàn đủ chênh lệch. Vé đã quẹt hoàn chênh lệch × số ngày còn lại từ ngày duyệt ÷ tổng số ngày, làm tròn xuống. Hoàn vào ví UniPass, ghi sổ cái và thanh toán loại `REFUND`.
- **Nhiều hồ sơ nâng hạng.** Duyệt hồ sơ thứ hai có mức cao hơn thì hoàn tiếp phần chênh lệch mới; thấp hơn hoặc bằng thì không hoàn; `RefundedVnd` cộng dồn.
- **Hóa đơn hoàn tiền.** Mỗi lần duyệt có một hóa đơn (`HT-YYYYMM-######`), mỗi vé một dòng. API `GET /refund-receipts/{id}`, chỉ chủ hóa đơn xem được.
- **Thông báo và mail.** Thông báo trong ứng dụng (bấm mở hóa đơn) và mail HTML chuyên nghiệp có nút "Xem hóa đơn", kèm bản text. Trang web `/receipts/{id}`.
- **Điều khoản cho khách** ở bước chọn miễn giảm và bước xác nhận đơn: miễn giảm có hiệu lực từ lúc duyệt, công thức hoàn, làm tròn xuống.
- **Phân bổ doanh thu.** Phần tháng của vé trừ phần hoàn của đúng tháng đó (từng dòng hoàn có ngày hiệu lực riêng); tháng đã chia không bị đổi. Nhà vận hành chia trên số tiền khách thực trả (Hướng 2).
- **Hủy vé sau khi đã hoàn** chỉ hoàn phần còn lại (`PricePaidVnd − RefundedVnd`).
- **Tên tiếng Việt** của nhóm miễn giảm thay cho mã (`Học sinh, sinh viên`...) trong thông báo, mail, hóa đơn; thông báo đã lưu cũng được sửa.
- **Ngày duyệt** tính theo giờ Việt Nam (`ValidFrom` của hồ sơ, việc hoàn, cửa sổ phân bổ).
- **Tài liệu.** Nghị quyết 92/2026/NQ-HĐND vào bảng căn cứ; hai nhóm mới (văn phòng 30% mua tập thể, người có tài năng 100%) ghi làm hướng triển khai; ba chương overview; công thức trong `docs/database/08` và `srs-08-bu-tru.md` (UP-CLR-11a).
- **Sửa hai test cũ** không liên quan: `WalletTopUpScenarioTest.t15` (so sánh phần tiền, bỏ 3 trường biên lai mail), `PhysicalCardRequestScenarioTest` (kho ảnh trong bộ nhớ thay cho ổ đĩa và Cloudinary thật).

## 2. File đã stage

Danh sách chính xác nằm trong `git diff --cached --name-status`, gồm:
- Backend `server/src/main` (V49, V50, entity, repository, service, calculator, controller, mapper, mail HTML, seeder) và `server/src/test`.
- Web `frontend/src` (trang hóa đơn, ghi chú điều khoản, liên kết thông báo, menu ẩn, từ điển vi và en) và `frontend/tests`.
- `docs/api/` (xuất lại, `check=ok`), `docs/database/` (03, 06, 08, 09, `can-cu-qd-3316.md`, `van-ban-can-cu.md`), `docs/specs/kien/srs-08-bu-tru.md`, ba file overview `uni-90-hoan-tien-mien-giam.md`.
- Cả thư mục `.vibe/UNI-90/` (SESSION, SPECS, PLAN, TEST, REVIEW, REVIEW-2, DELIVERY).

Không stage: `.env`, `.cursor/agent-gate.json`, `node_modules`, `.claude/skills` và `.cursor/skills`, các file `docs/overview` của task khác.

## 3. Câu commit đề xuất

```
UNI-90: refund the price difference when a concession is approved after a month pass was bought, with receipt, notice and mail
```

(Nhánh hiện tại là `feat/UNI-91`; commit gần nhất là của UNI-91. Bạn kiểm tra nhánh trước khi commit.)

## 4. Chạy và triển khai

1. `docker compose up -d --build` (server). Flyway tự chạy V49 và V50 lúc khởi động. V49 chuyển lại `DeletedAt`, `CreatedBy`, `UpdatedBy` của `tblPassengerTicket` về cuối bảng, nên khởi động lần đầu có thể mất vài giây.
2. Web: `cd frontend && npm run dev`.
3. Thử: một khách nộp hồ sơ miễn giảm, mua vé tháng giá đầy đủ, nhân viên duyệt hồ sơ; khách nhận thông báo và mail (Mailpit, cổng 8025), bấm thông báo mở `/receipts/{id}`.
4. Tài liệu API: `bash scripts/unipass.sh docs`.

## 5. Biến môi trường

Không thêm biến mới. Nút trong mail dùng giá trị đầu của `CORS_ALLOWED_ORIGINS` làm địa chỉ web; nếu giá trị đó là ký tự đại diện hoặc không phải địa chỉ web thật thì đường dẫn trong mail sai (hạn chế đã biết, m1 trong `REVIEW.md`).

## 6. Kết quả kiểm thử

- Toàn bộ backend (`scripts/unipass.sh test`, bản chạy trước các sửa cuối): 1.338 test. Ba ca lỗi được kiểm tra: hai ca là test cũ (đã sửa), `ZaloPayTopUpScenarioTest.t29_backgroundCheckRespectsBatchSize` không ổn định (chạy riêng và chạy cả lớp đều qua).
- Sau các sửa cuối: các lớp `WalletTopUpScenarioTest` (25), `PhysicalCardRequestScenarioTest` (6), `ZaloPayTopUpScenarioTest` (37), các test hoàn tiền (công thức 14, dịch vụ 10, kịch bản 4 + 3, mail 2, `EntitlementReviewRefundFailureTest` 1), `SchemaMigrationTest` (27) và các lớp hồi quy liên quan đều qua. Chưa chạy lại toàn bộ sau các sửa cuối.
- Web: 5 test mới qua. Bộ test web có 37 lỗi cũ trong 18 file, giống hệt khi chưa có thay đổi này.
- `docs/api`: `export=ok`, `check=ok`. `tsc`, `check-i18n` (2.278 khóa), kiểm tra token giao diện: qua.
- Rà soát: `REVIEW.md` (vòng 1: một lỗi nghiêm trọng B1 và M1 đến M4, đã sửa), `REVIEW-2.md` (điểm 1/3, chỉ để tham khảo, hai điểm Major đã xử lý), mọi câu hỏi CRITICAL đã có trả lời.

## 7. Designed, not built và hạn chế

- Cửa chạy lại khi hoàn lỗi sau 3 lần thử (chỉ có log).
- Hóa đơn và thông báo trên mobile (mobile chưa có màn thông báo).
- Luật chỉ mở và phân bổ kỳ của tháng đã kết thúc; dòng điều chỉnh âm cho kỳ clearing; luồng trợ giá ngân sách.
- Hai nhóm mới: cán bộ, nhân viên văn phòng (NQ 07/2019 Điều 2 khoản 3 điểm d) và người có tài năng (NQ 92/2026 Điều 9 khoản 4). Câu hỏi mở ở `SPECS.md` mục 4d.
- Chặn nộp nhiều hồ sơ cùng lúc ở form nộp hồ sơ.
- Văn phong ba file overview chưa rà theo hướng dẫn mới cho giảng viên (từ ngữ thường, mã chỉ ở một bảng tra); nên rà trước khi dán vào đồ án.

## 8. Thay đổi thiết kế cần báo team

Không bỏ, đổi tên hay chuyển bảng hoặc cột nào. Chỉ thêm, đã được người vận hành duyệt:

| Thay đổi | Báo ai | Ghi ở đâu |
|---|---|---|
| Thêm cột `RefundedVnd`, `RefundEffectiveFrom` vào `tblPassengerTicket` (V49) | Tuấn Anh (chủ bảng vé, module Thu) | `docs/database/06-ticket-sales.md` mục "Nhật ký thay đổi thiết kế" |
| Bảng mới `tblConcessionRefundReceipt`, `tblConcessionRefundLine`, dãy số hóa đơn (V49) | Tuấn Anh | `docs/database/06` (cùng mục) |
| Cách tính phần tháng của vé có hoàn tiền trong phân bổ doanh thu | Kiên (module Chia & Duyệt) | `docs/database/08` mục 9, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-11a |
| Hai mẫu thông báo `TICKET_CONCESSION_REFUND`; thư HTML cho mã này | Tuấn Anh, Kiên (thông báo UNI-81) | `docs/database/09` mục 7 |
| Dữ liệu `tblEntitlementType.EntitlementName` đổi từ mã sang tên tiếng Việt (V50) | Bảo (duyệt hồ sơ miễn giảm) | `docs/database/03` mục 7 |
| Hủy vé hoàn `PricePaidVnd − RefundedVnd` | Tuấn Anh | `docs/database/06` |
| Việc duyệt hồ sơ miễn giảm (`EntitlementReviewServiceImpl.approve`) gọi hoàn tiền và dùng ngày Việt Nam | Bảo | `.vibe/UNI-90/SPECS.md` mục 4b, 4c |
