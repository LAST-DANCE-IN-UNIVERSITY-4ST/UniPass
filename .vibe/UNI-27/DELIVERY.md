# Delivery: UNI-27

## What landed

Wallet: giữ cước, hoàn phần thừa, trừ một lần (module Thu, Tuấn Anh). Spec: `.vibe/UNI-27/SPECS.md` (Q1 đến Q10 có Answer). Kết quả: 290/290 test đạt, 27 test của UNI-27.

- **Giao diện `Wallet` cho Bảo.** `RideWalletService` với `holdFare`, `releaseFare`, `chargeFare`. Chỉ hàm Java, không có endpoint HTTP, nên `docs/api` không đổi (`check=ok`).
- **Hold (UP-WAL-05).** Ghi `DR FARE_HOLD` bằng cước từ điểm lên đến cuối tuyến (buýt, điện tử, không làm tròn). Số dư nhỏ hơn khoản đó thì `INSUFFICIENT_BALANCE`; hạn mức âm không được dùng để giữ cước.
- **Release (UP-WAL-06).** Ghi `CR FARE_RELEASE` bằng hold trừ cước thực, tính bằng đúng dòng giá của lần giữ. Buýt 6 km: 9.750 − 5.700 = 4.050. Phần hoàn bằng 0 thì không ghi dòng. Cước thực lớn hơn hold: `FARE_EXCEEDS_HOLD` (422). Chưa có hoặc đã đảo hold: `FARE_HOLD_NOT_FOUND` (404).
- **Quên xuống.** Không có hàm nào: không gọi release thì không có dòng, hold nằm nguyên.
- **Charge (UP-WAL-07).** Ghi `DR FARE_CHARGE` một lần cho metro (700 m = 8.595; 12.500 m = 18.625).
- **Lặp lại và đồng thời.** Khóa dòng số dư rồi mới kiểm trùng: mỗi chuyến có tối đa một dòng mỗi loại; gọi lại trả dòng cũ (`replayed`), số tiền hay ví khác là `IDEMPOTENCY_CONFLICT` (409).
- **`NetworkQuery`** (giao diện của Bảo, hai hàm): test dùng bản giả; production dùng bản mặc định `NotConnectedNetworkQuery` từ chối cho tới khi Bảo nối bản thật.
- **Câu hỏi mở của team.** `docs/database/README.md` Q11 và `docs/specs/architecture/03-giao-dien-module.md` Q11 được ghi câu trả lời ngày 28/10/2026 (có trả theo lượt bằng ví; tiền mặt chưa chốt).

Quyết định thiết kế chờ nhóm biết (PLAN §3): D1 bản mặc định `NetworkQuery` ném lỗi; D2 không chỉ mục nên tra theo `RideId` quét bảng; D3 kết quả có `balanceVnd` và `replayed`; D4 hold đã đảo coi như không có hold; D5 khác ví cùng chuyến cũng là xung đột; D6 hold luôn tra giá `BUS`; D7 `RideWalletService` tách khỏi `WalletService`; D8 lời gọi lại không ghi `tblSystemLog`.

Việc cần báo Bảo: xác nhận chữ ký `NetworkQuery` (`distanceMetres(routeVariantId, fromSeqNo, toSeqNo)`, `distanceToTerminalMetres(routeVariantId, fromSeqNo)`, kiểu `int`); truyền `fareRuleId` từ chuyến đi sang `releaseFare`; sàn `MIN_ENTRY_BALANCE_VND` 5.000 đồng không áp dụng trong ví; job suy luận quên xuống và ghi `HeldAmountVnd`, `ReleasedAmountVnd` trên chuyến là của Bảo.

Chưa làm (đề xuất, SPECS §6): G1 chỉ mục `(RideId, RideBusinessDate)` khi sổ lớn; G2 hold không bao giờ được release thì cần job của Bảo; G3 Bảo kiểm sàn 5.000 trước khi gọi hold; G4 giới hạn một hold mở mỗi ví; G5 Bảo xác nhận chữ ký `NetworkQuery`.

## Files to add

Danh sách đầy đủ ở mục "Files staged".

## Files staged

Mã server (`server/src/main/java/vn/unipass/`):
- `exception/ErrorCode.java`, `repository/AccountBalanceJdbcRepository.java`, `repository/LedgerEntryJdbcRepository.java` (sửa)
- `service/{NetworkQuery,RideWalletService}.java`, `service/impl/{NotConnectedNetworkQuery,RideWalletServiceImpl}.java`, `service/calculator/RideFareCalculator.java` (mới)
- `dto/request/wallet/{HoldFareCommand,ReleaseFareCommand,ChargeFareCommand}.java`, `dto/response/wallet/{FareHoldResult,FareReleaseResult,FareChargeResult}.java` (mới)

Test (`server/src/test/java/vn/unipass/`): `wallet/{FakeNetworkQuery,RideWalletScenarioTest}.java` (mới), `wallet/WalletScenarioSupport.java` (sửa), `service/calculator/RideFareCalculatorTest.java`, `service/impl/NotConnectedNetworkQueryTest.java` (mới).

Tài liệu: `docs/overview/00-muc-luc.md` và ba trang `uni-27-giu-hoan-tru-cuoc.md` (chương 1, 2, 3); `docs/database/README.md` Q11 và `docs/specs/architecture/03-giao-dien-module.md` Q11 (câu trả lời của người dùng, SPECS Q10). `docs/api` không đổi.

Nhật ký task: cả thư mục `.vibe/UNI-27/`.

Không stage: `.mcp.json`, `.cursor/agent-gate.json`.

## Commit message

`UNI-27: wallet hold, release and one-time charge for bus and metro fares`

## Human does this

1. Xem lại các file đã stage (`git diff --cached --stat`).
2. Commit với message ở trên.
3. Báo Bảo các việc ở mục "What landed" và đọc D1 đến D8.

## Run

- Test: `scripts/unipass.sh test` (cả bộ) hoặc `scripts/unipass.sh test RideWalletScenarioTest,RideFareCalculatorTest,NotConnectedNetworkQueryTest`.
- API docs: `scripts/unipass.sh docs` (kết thúc bằng `check=ok`).
- Không có migration mới, không có endpoint mới.

## Config

Không có biến môi trường mới. Không đổi `.env` hay `application.properties`.

## Tests that passed

`scripts/unipass.sh test` ngày 28/10/2026: **290 test, 0 lỗi, 0 bỏ qua, BUILD SUCCESS**. 27 test của UNI-27: `RideWalletScenarioTest` 17, `RideFareCalculatorTest` 8, `NotConnectedNetworkQueryTest` 2. Lần chạy đầu của 27 test mới đạt hết, không có vòng sửa. `scripts/unipass.sh docs`: `export=ok`, `check=ok`, `docs/api` không đổi. Chi tiết: `.vibe/UNI-27/TEST.md`.

## Thay đổi thiết kế cần báo team

Không có bảng hay cột nào bị bỏ, đổi tên hoặc chuyển. Task chỉ thêm giao diện Java, hai mã lỗi và một hàm đọc `findActiveByRide` cho sổ. Hai dòng Answer ở `README.md` Q11 và `03` Q11 là câu trả lời của người dùng (SPECS Q10), không đổi thiết kế.
