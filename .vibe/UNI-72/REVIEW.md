# REVIEW (round 1, auto-review) — UNI-72

Đã đọc: `.vibe/UNI-72/SPECS.md`, `.vibe/UNI-72/PLAN.md`, `.vibe/UNI-72/TEST.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-72-sao-ke-vi-lich-su-ve-du-lieu-demo.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-72-sao-ke-vi-lich-su-ve-du-lieu-demo.md`, toàn bộ file mã production trong `PLAN.md` (backend: `WalletServiceImpl.java`, `WalletController.java`, `WalletService.java`, `TicketOrderServiceImpl.java`, `TicketOrderService.java`, `PassengerTicketController.java`, `LedgerEntryMapper.java`, `LedgerEntryResponse.java`, `LedgerEntryJdbcRepository.java`, `PassengerTicketRepository.java`, `TicketDemoSeeder.java`, `WalletDemoSeeder.java`, `IdempotencyScope.java`, `TopUpRequest.java`, `ResponseMessage.java`, `OpenApiConfig.java`, `IdempotencyServiceImpl.java`, `IdempotencyKeys.java`, `SecurityConfig.java`, `CurrentUserServiceImpl.java`, `AuthenticatedUser.java`; frontend: `PageHero.tsx`, `FormPanel.tsx`, `ProductPicker.tsx`, `OrderSummary.tsx`, `TicketsScreen.tsx`, `MyTicketsList.tsx`, `WalletPanel.tsx`, `WalletTopUpForm.tsx`, `WalletLedgerList.tsx`, `MyCardPanel.tsx`, `RecommendationCard.tsx`, `profile/page.tsx`, `accessLabel.ts`, `ledgerLabel.ts`, `productLabel.ts`, `walletService.ts`, `ticketOrderService.ts`, `types/wallet.ts`), các file test đã chạy thật (`server/target/surefire-reports/*WalletTopUp*`, `*TicketDemoSeed*`, `*WalletLedger*`, `*LedgerEntryMapper*`, `frontend/tests/components/tickets/BuyTicketFlow.test.tsx`), và `docs/api/thu.md` để đối chiếu OpenAPI.

## 1. Kết luận

`KHỚP SPEC` (sau khi sửa F1, F2 — xem mục "Đã sửa" ở cuối file)

Lý do ban đầu `KHÔNG KHỚP`: một phát hiện **Major** đang mở (F1 dưới đây) trên đúng nhóm nghiệp vụ CRITICAL mà task này được giao sửa (idempotency khi nạp tiền, UNI-72 Q8) — theo `unipass-review` §6, `KHỚP SPEC` không được dùng khi còn Major mở. Đã sửa ngay trong UniBot (không cần hỏi người, vì đây là lỗi mã bám đúng quyết định Q8 đã chốt, không phải quyết định nghiệp vụ mới) và chạy lại test.

## 2. Câu hỏi cho người

Không có câu hỏi CRITICAL nào còn bỏ ngỏ. Q7 và Q8 trong `SPECS.md` đã có câu trả lời của người dùng trước khi code, và việc đọc mã không phát sinh thêm ca nào cần người quyết định nghiệp vụ mới (không phải lỗi mã).

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| — | — | Không có | — | — | — | — |

## 3. Phát hiện

| # | Mức | Trạng thái | Vị trí | Loại sửa | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận | `frontend/src/features/wallet/components/WalletTopUpForm.tsx:32` | Mã | UNI-72 Q8 ("sửa luôn lỗi nạp đôi khi gọi lại cùng khóa"); hợp đồng do chính task này viết ở `frontend/src/services/walletService.ts:11-13` ("idempotencyKey là khóa do phía gọi tự sinh và **tái dùng khi thử lại cùng một lần nạp**, giống hệt `placeTicketOrder`"); mẫu đã có và đã có test trong cùng codebase ở `frontend/src/features/tickets/components/ProductPicker.tsx:30` + `frontend/tests/components/tickets/BuyTicketFlow.test.tsx:87-106` (ca T17 "retrying after a network error reuses the same Idempotency-Key") | `onFinish` của `WalletTopUpForm` gọi `crypto.randomUUID()` **mỗi lần hàm chạy**, tức là mỗi lần người dùng bấm "Nạp tiền" — kể cả khi đó là lần bấm lại sau khi lần trước bị mất phản hồi (timeout/mất mạng) mà server đã xử lý xong. Kịch bản cụ thể: người dùng nhập 100.000đ, bấm "Nạp tiền" → gửi `Idempotency-Key: K1`, server cộng tiền thành công nhưng phản hồi không về tới trình duyệt (timeout); người dùng thấy không có kết quả nên bấm "Nạp tiền" lại với cùng 100.000đ → `onFinish` chạy lại, sinh `Idempotency-Key: K2` khác `K1` → server coi đây là một lệnh mới hợp lệ (khóa khác, không phải lặp lại) và cộng thêm 100.000đ lần nữa. Ví bị nạp đôi dù cơ chế chống trùng ở backend (sửa đúng theo Q8, đã xác nhận đọc kỹ `WalletServiceImpl.topUp`/`IdempotencyServiceImpl.execute`, hoạt động đúng) không hề sai — lỗi nằm ở chỗ phía client không tái dùng khóa. `TEST.md`/`Screens` của task này cũng không có ca nào tương đương T17 để bắt được việc này cho riêng màn Ví điện tử. | Sinh `Idempotency-Key` một lần cho mỗi "phiên nạp tiền" (ví dụ giữ trong `useRef`/`useMemo` không phụ thuộc vào số lần `onFinish` chạy, chỉ đổi khóa mới sau khi nhận được `onTopUp` thành công), đúng mẫu `ProductPicker.tsx:30` đã làm cho đơn vé. Thêm một ca kiểm thử tương đương T17 cho `WalletTopUpForm` (gửi lỗi mạng ở lần 1, bấm lại, kiểm tra `Idempotency-Key` hai lần gọi giống nhau). |
| F2 | Minor | Xác nhận | `server/src/main/java/vn/unipass/service/calculator/IdempotencyKeys.java:48-50` | Mã | — (tự phát hiện khi đọc `IdempotencyScope.java` sau khi task này thêm `WALLET_TOPUP`) | Bình luận trong `storedKey(...)` vẫn viết "Only a future scope with a longer name can reach this; the two scopes of today fit" — câu này có từ thời chỉ có 2 scope (`TICKET_ORDER`, `PAYMENT`). Task này đã thêm scope thứ 3 (`WALLET_TOPUP`, cùng độ dài tên với `TICKET_ORDER` nên phép tính 120 ký tự vẫn đúng, không sai logic), nhưng bình luận không còn đúng số lượng, có thể gây hiểu nhầm cho người đọc sau khi thêm scope thứ 4 trong tương lai (họ tưởng vẫn "2 scope hôm nay" nên bỏ qua việc kiểm tra lại độ dài) | Cập nhật câu bình luận thành "today's three scopes fit" (hoặc nêu rõ `WALLET_TOPUP` cùng độ dài 12 ký tự với `TICKET_ORDER`, vẫn vừa 120) |

Không có Blocker. Hai phát hiện trên đều là `Xác nhận` (đã nêu input và kết quả sai cụ thể), không có `Nghi ngờ`.

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| G1 | Không có cách để nhân viên chăm sóc khách hàng (CSKH) tra cứu sao kê ví của một khách cụ thể khi khách gọi điện hỏi ("tôi nạp tiền nhưng không thấy vào ví") — `GET /wallets/{id}/ledger` hiện chỉ chủ tài khoản mới đọc được (403 với người khác, kể cả staff) | `SPECS.md` Q7 chỉ nói "hành khách xem lại lịch sử giao dịch của ví", không nhắc vai trò hỗ trợ | Thêm một endpoint hoặc quyền đọc riêng cho CSKH (ví dụ `WALLET:READ_ANY` hoặc tái dùng ý tưởng D1 đã có sẵn trong `SPECS.md` §6.3 về `POST /wallets/{id}/ledger/{entryId}/reverse`, mở rộng thêm một GET tương ứng) | M | Có thể để tuần 14–20/11, không chặn demo hiện tại (demo chỉ cần pax02 tự xem) |
| G2 | `WalletLedgerList` không có cách nào cho người dùng biết lần nạp tiền gần nhất "có chắc đã thành công" sau khi màn hình báo lỗi mạng (ngoài việc tự kéo xuống xem lịch sử) — gắn liền với F1: nếu sửa F1 xong, người dùng vẫn không có một thông báo rõ kiểu "nếu bạn không chắc, hãy kiểm tra lịch sử giao dịch trước khi bấm lại" | `SPECS.md` không nói gì về trải nghiệm khi mất mạng giữa chừng | Sau khi sửa F1, cân nhắc thêm một dòng hướng dẫn nhỏ trong `Alert` lỗi của `WalletTopUpForm`, gợi ý xem lịch sử trước khi thử lại | S | Có, chi phí nhỏ, không bắt buộc cho demo |

## Tóm tắt đối chiếu

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code (layered, MapStruct, tiền `long`) | Đạt | `WalletServiceImpl`, `TicketOrderServiceImpl`, `LedgerEntryMapper` đúng tầng, không có `toResponse` viết tay; `PassengerTicketRepository`/`LedgerEntryJdbcRepository` không N+1 (dùng `findAllById` gộp) |
| Bảo mật (ownership, auth) | Đạt | `/wallets/**`, `/passenger-tickets/**` không nằm trong `PUBLIC_API_RESOURCES` (`SecurityConfig.java:52-66`) → `anyRequest().authenticated()`; `requireOwnedAccount`/`accountOwnership.isOwner` chặn đúng không phải chủ (403) |
| Idempotency backend (Q8) | Đạt | `IdempotencyServiceImpl.execute` kiểm tra khóa trống/dài trước khi mở giao dịch; test thật `WalletTopUpScenarioTest` 25/25 đạt (`server/target/surefire-reports/vn.unipass.wallet.WalletTopUpScenarioTest.txt`) |
| Idempotency frontend (nạp tiền) | **Không đạt** | F1 — xem Phát hiện |
| Sao kê ví (Q7) | Đạt | `WalletLedgerScenarioTest` 4/4, `LedgerEntryMapperTest` 2/2 đạt; không lộ `rideId`/`ticketOrderId`/`paymentId` trong `LedgerEntryResponse` |
| Seeder demo (Q1, Q3, Q4, Q6) | Đạt | `TicketDemoSeedScenarioTest` 4/4 đạt; idempotent qua đúng cơ chế khóa chống trùng, không ghi tay số liệu |
| Ca trong `TEST.md` | Đạt hết (theo hồ sơ test đã chạy) — nhưng thiếu một ca tương đương T17 cho riêng nạp tiền (xem F1) | `server/target/surefire-reports/*` cho các lớp backend; không có artefact Vitest trên đĩa để tự kiểm 226/226 mà `docs/overview/...chuong-3...md` dòng 68 nêu, chỉ xác minh được qua đọc mã `BuyTicketFlow.test.tsx` |

Mã khớp đúng các câu Q1, Q3, Q4, Q6, Q7 của spec; lệch ở phần thực thi phía client của Q8 (F1). Test backend đã chạy và có bằng chứng (surefire reports) khớp với `TEST.md`; test frontend không có artefact để tự xác minh độc lập số lượng, chỉ xác minh được qua đọc mã nguồn test.

## Đã sửa (sau round 1)

| # | Outcome | Cách sửa | Bằng chứng |
|---|---|---|---|
| F1 | fixed | `frontend/src/features/wallet/components/WalletTopUpForm.tsx`: thay `crypto.randomUUID()` sinh mới mỗi lần `onFinish` chạy bằng `attemptRef = useRef<{amountVnd, key} \| null>(null)` — tái dùng cùng khóa khi `values.amountVnd` khớp với lần thử trước, chỉ sinh khóa mới khi số tiền đổi hoặc sau khi nạp thành công (`attemptRef.current = null`). Thử `Form.useWatch` + `useMemo` trước nhưng chính test mới viết phát hiện nó có thể đọc giá trị của lần render trước ngay tại thời điểm bấm nhanh lần đầu — bỏ, chọn `useRef` tính trực tiếp từ `values` mà `onFinish` nhận được. | File test mới `frontend/tests/components/wallet/WalletTopUpForm.test.tsx` (3 ca, bao gồm ca tái hiện đúng kịch bản F1: mất phản hồi mạng → bấm lại cùng số tiền → `Idempotency-Key` hai lần gọi giống nhau). `npx tsc --noEmit` sạch; `npx eslint` sạch trên các file đổi; `npm test` 229/229 đạt (gồm 3 ca mới) |
| F2 | fixed | `server/src/main/java/vn/unipass/service/calculator/IdempotencyKeys.java:48`: sửa bình luận "Only a future scope with a longer name can reach this; the two scopes of today fit" thành "Only a scope with a longer name than today's three (TICKET_ORDER, PAYMENT, WALLET_TOPUP) can reach this." | Thay đổi chỉ ở bình luận, không đổi logic — không cần test mới; xác nhận bằng đọc lại file |

G1, G2 (đề xuất bổ sung, không chặn): để ngỏ, không bắt buộc cho demo 20/11 — ghi lại trong `SPECS.md` mục 6 để cân nhắc sau.

## Cập nhật docs (auto-review-docs)

| # | Việc | File đã sửa | Lý do / bằng chứng |
|---|---|---|---|
| F1 | `Mã` — fixed. Hành vi client của Q8 (tái dùng `Idempotency-Key` khi thử lại) nay khớp đúng chủ đích ban đầu, trước đó tài liệu mới chỉ mô tả nửa backend | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-72-sao-ke-vi-lich-su-ve-du-lieu-demo.md` §2.2 (thêm đoạn mô tả `useRef`/`attemptRef`), `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-72-sao-ke-vi-lich-su-ve-du-lieu-demo.md` §3.3 + §3.4 (số Vitest 226→229, câu Đối chiếu spec, Kết đoạn) | Trước khi sửa, hai trang chương 2/3 chỉ nói backend đã bọc `IdempotencyService.execute`, không nhắc gì tới việc client phải tái dùng đúng khóa — độc giả đọc xong vẫn tưởng lỗi nạp đôi đã hết, trong khi kịch bản F1 (mất mạng → bấm lại) chứng minh ngược lại trước khi sửa. Cập nhật để khớp code cuối (`WalletTopUpForm.tsx` dùng `attemptRef`) và bằng chứng test mới (229/229, gồm `frontend/tests/components/wallet/WalletTopUpForm.test.tsx`) |
| F2 | `Mã` — fixed, chỉ sửa bình luận, không đổi hành vi | Không sửa file tài liệu nào | `IdempotencyKeys.java:48` chỉ là một câu bình luận nội bộ trong mã (không phải hành vi quan sát được từ bên ngoài, không có số liệu khóa trong bất kỳ trang `docs/overview/` nào nói "hai scope"); không có nội dung tài liệu nào bị sai do F2, nên không có gì để sửa |
| SPECS.md §6 | Ghi lại kết quả vòng `auto-review`: thêm F7 (= F1 ở trên), F8 (= F2 ở trên) vào bảng 6.2 với đúng số thứ tự tiếp theo của 6.2 (tránh trùng id với F1–F6 đã có từ review nội bộ ở bước 4 trước đó), cập nhật dòng "Logic" ở bảng tóm tắt và thêm một đoạn "Ghi chú" mới xác nhận kết luận cuối cùng vẫn `KHỚP SPEC`, không còn Major/Blocker mở | `.vibe/UNI-72/SPECS.md` §6 (bảng 6.2, bảng tóm tắt Hạng mục, đoạn Ghi chú) | Bước 4 (`unipass-verify`) đã tự viết `KHỚP SPEC` trước khi `auto-review` chạy; `auto-review` sau đó tìm thêm 2 phát hiện (F1/F2 trong `REVIEW.md`, đổi tên F7/F8 trong `SPECS.md` để không đụng số đã dùng) nên `SPECS.md` cần ghi nhận rõ hai phát hiện này và việc đã sửa, để người đọc `SPECS.md` một mình (không đọc `REVIEW.md`) vẫn thấy đủ dấu vết |
| `docs/api/` | Không sửa | Không sửa file nào | F1/F2 chỉ đổi mã nguồn frontend (`WalletTopUpForm.tsx`) và một bình luận Java, không đổi tầng controller/DTO nào — chạy `scripts/unipass.sh docs` lại để kiểm tra theo yêu cầu: `export=ok`, `check=ok`, `docs/api/thu.md`/`openapi.json` vẫn khớp đúng `WalletController` đang chạy (không có thay đổi mới ngoài những gì đã có sẵn trong nhánh từ trước) |
| G1, G2 | Không sửa | Không sửa file nào | Đây là đề xuất bổ sung (`Đề xuất`), không phải phát hiện (`Phát hiện`) và không phải loại `Tài liệu` cần cập nhật ngay — `REVIEW.md` đã tự ghi "để ngỏ, không bắt buộc cho demo 20/11"; không có quyết định của người để ghi vào `SPECS.md` mục 6.3 (mục 6.3 đã có sẵn D1/D2 tương tự, không trùng G1/G2 nên không gộp nhầm) |
