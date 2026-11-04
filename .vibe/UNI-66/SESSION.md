# Session

- Jira: UNI-66
- Title: Tính kỳ, kèm bản tạm PassAllocation và seeder
- Session: 2026-10-31T22:59:19+07:00
- Status: done
- Updated: 2026-11-01

## Task

Kiên (kienpt) gọi UniBot ngày 31/10/2026.

Phạm vi (nguyên văn task):

- Chữ ký PassAllocation (đọc, đánh dấu) và hàm cước vé lượt theo (tổ chức, tuyến, ngày) của RideQuery. Bản cài tạm cho cả hai. FakePassAllocation, FakeRideQuery dùng trong test.
- ClearingDemoSeeder, bật bằng biến môi trường: 2 tuyến tạm, vé, phân bổ của bài 300.000đ và 500.000đ.
- Tạo kỳ tháng (RunNo). Tính kỳ: dòng PASS_PRORATA và SINGLE_RIDE, mỗi nhà vận hành một sao kê (kể cả bằng 0), các tổng, InputDataHash, đánh dấu phân bổ đã vào kỳ.
- API tạo, tính, xem kỳ.
- Ghi chữ ký giao diện vào 03-giao-dien-module.
- Yêu cầu: UP-CLR-02, 11, 12, 17, 18, 21, 23, 24, 25; Q81–Q83, Q89–Q91.

Xong khi:

- Tổng PASS_PRORATA bằng tổng AllocatedAmountVnd (bài 216.585 + 83.415).
- Tạo kỳ thứ hai cho cùng tháng thì bị từ chối.
- Kỳ tháng 10 có số CLR-20261001-001.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-31 | 1 | opened | UniBot, `"mode": "auto"`. Gate trước đó rỗng (`{}`). Nhánh hiện tại `feat/UNI-66` |
| 2026-10-31 | 1 | awaiting-1 | `SPECS.md` viết xong, 13 câu hỏi Q1–Q13. Chờ trả lời và `approve 1` |
| 2026-10-31 | 1 | answers added | Người dùng trả lời Q1–Q13 (đều theo đề xuất; Q1 thêm "[Q5] để sau"). Thêm Q12f "dùng tài khoản CLEARING_OPERATOR seed ở UNI-13", không nói áp vào đâu, nên thêm Q14. Chưa nhận `approve 1`. Vẫn chờ |
| 2026-10-31 | 1 | approved | "Q14 duyệt B. approve 1". Mọi ô Answer đã có. SPECS `APPROVED` |
| 2026-10-31 | 2 | auto-advance: covered by approve 1 | `approvedThrough` 1, bước 2 (PLAN.md, TEST.md) |
| 2026-10-31 | 2 | done | `PLAN.md` (§2 hàm, §3 file, §4 API docs, §5 tài liệu), `TEST.md` T1–T32, U1–U17. Không có số mới: số tiền là số đã chốt, tổng so bằng nhau (Q13) |
| 2026-10-31 | 3 | auto-advance: covered by approve 1 | `approvedThrough` 2, bước 3 (mã production theo PLAN §3.1) |
| 2026-10-31 | 3 | question | Đã viết: interface, record, enum, calculator, repository, bản tạm, service, controller, DTO, mapper, ErrorCode, ResponseMessage (dùng lại 2 thông điệp sẵn có), OpenApiConfig, `application.properties`, `.env.example`. Chưa viết `ClearingDemoSeeder`: trigger V08 bắt vé `MULTI_MONTH` có `TransitAccountId`, trái Q12 (c). Thêm Q15, `awaitingApproval: true` |
| 2026-10-31 | 3 | answered | "Q15: chọn D": hành khách demo không đăng nhập (`NONE`), ví `STORED_VALUE` gắn hành khách, vé ghi cả hai id, `SYSTEM`. Báo Bảo (`tblPassenger`), Tuấn Anh (`tblTransitAccount`, `tblPassengerTicket`). PLAN §3.3 sửa. Tiếp tục bước 3 |
| 2026-10-31 | 3 | done | `ClearingDemoSeeder` viết theo Q15. `mvnw compile` sạch. `unipass-review` bước 3: `CHƯA CHẠY TEST`, không Blocker, không câu hỏi CRITICAL mới; hai sửa khi đọc (bỏ kiểm số âm tự đặt, bỏ `SUPPORTS`); S1 Minor (giới hạn trang 100) |
| 2026-10-31 | 4 | auto-advance: covered by approve 1 | `approvedThrough` 3, bước 4 (test, tài liệu, review chain) |
| 2026-10-31 | 4 | tests | Sửa `SettlementRunServiceImpl` trước lần chạy đầu: tháng hiện tại tính bằng `clock.instant().atZone(VIETNAM)` (`MutableClock.withZone` trả về chính nó). Kịch bản 34/34, unit 17/17, toàn bộ `server/` 562/562. Môi trường: `.env` có BOM, Git Bash đổi `API_BASE_PATH`, `SEED_WALLET_DEMO=true` làm hỏng `AuthScenarioSupport`; chạy với `.env` nạp trong bộ nhớ (bỏ BOM), `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`, `SEED_WALLET_DEMO=false`. Fixture test: dời `ValidFrom` vai trò nhân viên về 2020 |
| 2026-11-01 | 4 | docs | Overview ba chương UNI-66, mục lục, `03-giao-dien-module` §2.1, `00-module-chia` §4. `docs/api` export và check ok |
| 2026-11-01 | 4 | review 1 | `auto-review`: `KHỚP SPEC`, không câu hỏi cho người, không Blocker/Major. F1 (mã): kiểm tổ chức bù trừ trước khi bỏ dòng 0 đồng (Q9 A), thêm U18. F2 (test): thêm T33 (đánh dấu lỗi thì cả lần tính hủy). Chạy lại 127/127. F3, F4 (tài liệu) và P1–P4 (đề xuất) chuyển cho `auto-review-docs` và cho người |
| 2026-11-01 | 4 | review docs | `auto-review-docs`: SPECS §6 bước 4, chương 2, 3, `03-giao-dien-module`. UniBot làm 3 việc nó nêu: mô tả 422 trong `SettlementRunController`, ghi rõ 74 là của lớp nào trong TEST.md, sửa tên tệp docs/api trong PLAN.md. Toàn bộ `server/` 564/564; docs/api export, check ok |
| 2026-11-01 | 4 | review 2 | `auto-review-round2`: 3/3 (vòng 1 đã xử lý; mã khớp spec; tài liệu khớp mã). R1 thêm U19, R2 thêm chú thích (vòng sửa 2/3); unit 19/19. R3 ghi là khoảng trống test đã biết. Không câu hỏi CRITICAL |
| 2026-11-01 | 4 | awaiting-4 | `SPECS.md` §6 `KHỚP SPEC`. Chờ `approve 4` |
| 2026-11-01 | 4 | approved | "approve 4" |
| 2026-11-01 | 5 | deliver | `DELIVERY.md` viết, stage file của task và cả thư mục `.vibe/UNI-66/`. Không stage `docs/api/README.md` (chỉ khác ký tự xuống dòng), `.env`, `.cursor/agent-gate.json`. Chờ người commit và `approve 5` |
| 2026-11-01 | 5 | done | Người dùng commit `fb2fb72` ("feat: [UNI-66] create and calculate the monthly settlement run …"), gửi "approve 5". Gate xóa |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu kỳ, sao kê, Q81–Q91 | `docs/specs/kien/srs-08-bu-tru.md` §3, §3.1, §3.3, §5.1 | UP-CLR-02, 11, 12, 17, 18, 21, 23, 24, 25 và câu trả lời Q81–Q91 |
| Bảng, cột, máy trạng thái | `docs/database/08-revenue-clearing.md` §4.3, §4.4, §4.8–§4.10, §6, §7, §8 | Cột, mẫu số `RunNo`, ví dụ 300.000đ và 500.000đ |
| Giao diện module | `docs/specs/architecture/03-giao-dien-module.md` §2, §3; `docs/specs/kien/00-module-chia.md` §4 | `PassAllocation` hai hàm, `RideQuery` cước vé lượt theo (tổ chức, tuyến, ngày) kèm `RideId`; luật bản giả và seeder tạm |
| Phạm vi P0 | `docs/database/00-danh-gia-va-pham-vi.md` §3 | 8 bảng bù trừ P0, gồm `tblPassAllocation`, `tblPassAllocationLine` |
| Schema hiện có | `V03`, `V08`, `V10`, `V11`, `V17`, `V18`, `V20` | `tblRoute.RouteId` identity, không có cột tổ chức; `tblRide` khóa `(RideId, BusinessDate)`; TRANSERCO và METRO có `IsSettlementParty = true`; sản phẩm tháng 500.000đ, không có sản phẩm 300.000đ |
| Mẫu code | `NetworkQuery`, `NotConnectedNetworkQuery`, `WalletDemoSeeder`, `TicketOrderController`, `CurrentUserServiceImpl`, `ErrorCode` | Giao diện ở `service/`, bản mặc định ở `service/impl/`; seeder bật bằng `@ConditionalOnProperty`, id cố định; quyền bằng `@PreAuthorize("hasAuthority(...)")`; `Clock` UTC, ngày nghiệp vụ theo `Asia/Ho_Chi_Minh` |
| Task trước | `.vibe/UNI-64/SPECS.md` | Entity, repository, enum bù trừ; trigger V20 (dòng kỳ cùng version, gán sao kê cùng kỳ, version, tổ chức) |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện | | | | SHA-256 dùng `java.security.MessageDigest` của JDK |
