Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-27
Nguồn tham chiếu: `.vibe/UNI-27/SPECS.md`, `.vibe/UNI-27/PLAN.md`, `docs/specs/tuan-anh/srs-05-vi.md`, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế giữ cước, hoàn phần thừa, trừ một lần

## 2.1. Yêu cầu chức năng

- `holdFare`: giữ cước đến cuối tuyến, từ chối khi số dư thiếu (UP-WAL-05).
- `releaseFare`: hoàn phần thừa, không ghi gì khi phần thừa bằng 0 (UP-WAL-06).
- `chargeFare`: trừ một lần cho metro (UP-WAL-07).
- Quên xuống: không có hàm nào; không gọi hoàn thì không có dòng hoàn.

## 2.2. Giao diện

`RideWalletService` là giao diện `Wallet` của Thu cho Bảo, chỉ là hàm Java (không có endpoint HTTP). Ba hàm nhận một bản ghi lệnh và trả một bản ghi kết quả có số dư lúc kết thúc và cờ `replayed`. `NetworkQuery` là giao diện của Bảo với hai hàm: cự ly giữa hai ga và cự ly đến điểm cuối tuyến. Khi Bảo chưa nối bản thật, ứng dụng dùng bản mặc định từ chối trả lời để không giữ cước theo cự ly đoán.

## 2.3. Thứ tự trong một giao dịch

| Bước | Việc |
|---|---|
| 1 | Kiểm tài khoản tồn tại và `ACTIVE` (hold và charge); hoàn không cần `ACTIVE` |
| 2 | Lấy cự ly từ `NetworkQuery`, cước từ `FareService` (buýt hoặc metro, thanh toán điện tử, không làm tròn) |
| 3 | Khóa dòng số dư của tài khoản |
| 4 | Tìm dòng cùng loại của chính chuyến đi; có thì trả lại dòng đó (`replayed`), số tiền khác thì `IDEMPOTENCY_CONFLICT` |
| 5 | Số dư nhỏ hơn số tiền thì `INSUFFICIENT_BALANCE`; hạn mức âm không được dùng để giữ cước |
| 6 | Ghi dòng sổ qua `LedgerService.post` |

Khóa dòng số dư trước khi kiểm trùng nên quẹt đúp hoặc thử lại đồng thời chỉ ghi một dòng.

## 2.4. Hoàn phần thừa

Khoản giữ lấy từ chính dòng `FARE_HOLD` của chuyến trong sổ. Cước thực tính lại bằng đúng dòng giá mà lần giữ đã dùng, nên đổi giá giữa lúc lên và xuống không làm lệch. Phần hoàn bằng khoản giữ trừ cước thực.

| Tình huống | Kết quả |
|---|---|
| Cước thực nhỏ hơn khoản giữ | Ghi `CR FARE_RELEASE` bằng phần chênh |
| Cước thực bằng khoản giữ | Không ghi dòng, trả hoàn 0 |
| Cước thực lớn hơn khoản giữ | `FARE_EXCEEDS_HOLD` (422), không ghi |
| Chưa có hoặc đã đảo khoản giữ | `FARE_HOLD_NOT_FOUND` (404) |

## 2.5. Quyền

Người gọi là hệ thống quẹt thẻ của Bảo, không phải hành khách bấm nút, nên không kiểm chủ ví hay quyền `WALLET:TOPUP`. Ranh giới là giao diện Java giữa hai module.

## 2.6. Quyết định thiết kế

Bản mặc định của `NetworkQuery` ném lỗi; không thêm chỉ mục hay migration (tra dòng theo mã chuyến quét bảng, đề xuất chỉ mục khi sổ lớn); tìm dòng trùng theo mã chuyến, ngày và loại; hold đã đảo coi như chưa có hold. Chi tiết ở `PLAN.md` mục 3.

## 2.7. Điểm cần xác nhận

- Bảo cần xác nhận chữ ký `NetworkQuery` (tên hàm, kiểu `int`) và việc truyền `fareRuleId` từ chuyến đi sang `releaseFare`.
- Sàn `MIN_ENTRY_BALANCE_VND` (5.000 đồng) không áp dụng trong ví; Bảo quyết có chặn thêm ở lúc quẹt lên không.
- Job suy luận quên xuống và việc ghi `HeldAmountVnd`, `ReleasedAmountVnd` trên chuyến là của Bảo.
