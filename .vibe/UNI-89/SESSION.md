# SESSION — UNI-89

| Field | Value |
|---|---|
| Jira key | UNI-89 |
| Title | Kiểm thử lại toàn bộ tính năng passenger, kiểm tra luồng tap, bổ sung tính năng còn thiếu (mức đủ cho prod) |
| Opened | 2026-11-13 |
| Status | step 1 — chờ trả lời Question và `approve 1` |
| Mode | auto |

## Lifecycle

| When | Step | Event |
|---|---|---|
| 2026-11-13 | 0 | Open task; mode=auto |
| 2026-11-13 | 1 | Hai link ChatGPT không đọc được (WebFetch chỉ thấy "Check out this chat"). Dừng ở câu hỏi Q1 |

## Source search

| What read | Result |
|---|---|
| 2 link chatgpt.com/share | Không đọc được nội dung; coi là dữ liệu, chưa dùng làm nguồn |
| `docs/specs/bao/srs-07-chuyen-di.md` | Chốt UNI-58: hold lên→terminal, không tap-out không release, không tap muộn |
| `server/.../controller/*` | Passenger API: profile, transit-accounts/mine, wallets, passenger-tickets, rides/mine, notifications, physical card, top-up. `POST /taps` chỉ cho GATE:TAP (nhân viên) |
| `frontend/src/app/(dashboard)/*` | Trang passenger: home, wallet, card, tickets, trips, history, recommendations, notifications, profile |
| 2026-11-13 | 1 | Q1–Q5 đã trả lời; SPECS v2 mục 4 thêm Q6–Q9; chờ Answer + `approve 1` ("done specs" không phải approve) |
| 2026-11-13 | 1 | Q7 đã có nguồn (docs/de-xuat-flow-tap-in-tap-out.md); SPECS 4.4–4.5; thêm Q10–Q11; chờ Answer + approve 1 |
| 2026-11-13 | 1 | Q10 = a; Q11 = C1b, C4, C3 làm thêm, C1/C2 kiểm thử, bỏ C5. Mọi Answer đã điền; chờ `approve 1` |
| 2026-11-13 | 1 | `approve 1`; SPECS APPROVED |
| 2026-11-13 | 2 | auto-advance: covered by approve 1; start PLAN.md + TEST.md |
| 2026-11-13 | 2 | Dừng: thiếu định nghĩa chi tiêu (C4). SPECS 4.7 thêm Q12, Q13; chờ Answer |
| 2026-11-13 | 2 | Q12 = b; Q13 đồng ý + mở rộng bộ lọc. SPECS 4.8 thiết kế thống kê; Q14–Q16 chờ trả lời trước khi viết PLAN |
| 2026-11-13 | 2 | Q14–Q16 đã trả lời (đề xuất); awaitingApproval=false (auto, covered by approve 1); viết PLAN.md + TEST.md |
| 2026-11-13 | 2 | PLAN.md + TEST.md viết xong (T1–T14 tap, T20–T32 backend thống kê, T40–T52 màn hình, U1–U11) |
| 2026-11-13 | 3 | auto-advance: covered by approve 1; start implement; ui=pending |
| 2026-11-13 | 3 | Đính chính PLAN: timeline C3 đã có trong RideDetail (không thêm RideTimeline). frontend/.env.example không đọc được: người dùng tự thêm biến |
| 2026-11-13 | 3 | Backend (SpendingSummary API, heldAmountVnd) biên dịch OK (mvnw compile). Frontend: journeySimulation, RouteMap vehicle, RideRouteMap, hold trên thẻ, màn /spending. npx tsc --noEmit sạch. ui=pending; chờ approve ui |
| 2026-11-13 | 3 | Thêm phạm vi S1–S4 (sao kê ví, SPECS 4.9). Người dùng chọn (a). awaitingApproval=false để làm tiếp; ui vẫn pending |
| 2026-11-13 | 3a | Sao kê ví S1–S4 code xong (ledgerPresentation, LedgerEntryIcon, StatementDetailDrawer, WalletLedgerList); tsc sạch; chờ approve ui |
| 2026-11-13 | 3a | Đổi chi tiết giao dịch sang trang bill /wallet/transactions/{id} (người dùng chọn c, kiểu MoMo). tsc sạch; chờ approve ui |
| 2026-11-13 | 3a | approve ui; chạy eslint, check-i18n, check-design-tokens |
| 2026-11-13 | 3 | eslint: không còn lỗi mới (RouteMap:66 `labels.current` là mã có sẵn); check-i18n OK; check-design-tokens: không vi phạm trong file của task (500 vi phạm có sẵn ở file khác) |
| 2026-11-13 | 3 | Rà soát tĩnh: thêm `routeId` vào GET /rides/mine để danh sách chuyến khớp tuyến đang lọc; ghi chú trên màn rằng danh sách gồm cả chuyến vé thời gian/miễn phí. Chưa trừ REVERSAL/ADJUSTMENT khỏi thống kê (giới hạn đã nêu) |
| 2026-11-13 | 3→4 | auto-advance: covered by approve 1; approvedThrough=3; viết và chạy test |
| 2026-11-13 | 4 | Viết test backend (SpendingSummaryScenarioTest, SpendingPeriodCalculatorTest, ca thêm RideHistory/TapRide) và frontend (simulation, range, csv, ledgerPresentation, WalletLedgerList cập nhật, StatementBillScreen, ActiveJourneyCard, SpendingScreen); chạy test |
| 2026-11-13 | 4 | Test: backend 51 test, lỗi T6 (UNI-100, tìm ga METRO_G01) và WalletTopUpForm.test (đã chạy trên HEAD sạch: cũng lỗi, không do UNI-89). Người dùng: sửa hết /gate trong UNI-89 (Q18 làm, Q20 làm, Q19 chờ xác nhận) |
| 2026-11-13 | 4 | Làm /gate (SPECS 4.10): GateKiosk, deviceSeq, tapOutcome, beep; xóa GateContextForm/gateTripSession; tests gate 45 đạt; chạy full vitest + unipass docs nền |
| 2026-11-13 | 4 | Tests xong; còn Chưa test: T52, T69 (360 px, kiểm tay). Overview 3 trang viết; unipass docs check=ok; chạy chuỗi review |
| 2026-11-13 | 4 | Review vòng 1: KHÔNG KHỚP (Major F1: deviceSeq phải giữ khi quẹt thất bại) — đã sửa + 2 test; F5 múi giờ Việt Nam cho nút nhanh đã sửa. Q19 (a) người dùng đã xác nhận. Còn hỏi: R3 REVERSAL/ADJUSTMENT có tính vào thống kê. Người dùng thêm yêu cầu làm lại dashboard tap cho nhân viên (Transeco, Metro, FMC) theo đề xuất ChatGPT rút gọn
| 2026-11-13 | 4 | Dashboard tap (SPECS 4.11, Q21–Q26 đồng ý hết): 5 API /dashboard, màn mới 4 tab, tests backend T90–T99 (đạt 10), service U30–U35, frontend T100–T107, U20–U26 (đạt) |
| 2026-11-13 | 4 | Rà soát vòng 1 lần 2: KHÔNG KHỚP (D1, G1 Major). Đã sửa G1 (số thiết bị gắn với QR và ngữ cảnh), D3–D8 (đếm chuyến đã xong, kiểm giá trị lọc, kẹp trang, ghi chú giới hạn 90 ngày, 100 mục, CSV, phạm vi cảnh báo gian lận). Chờ R4, R5 (SPECS 4.12) |
| 2026-11-13 | 4 | R4 (a) theo người dùng; R5 (b): thêm bảng tblTapAttempt (V42) vào P0, ghi lượt quẹt bị từ chối; docs/database 07 và 00 cập nhật; backend 54 test (1 lỗi có sẵn T6) |
| 2026-11-13 | 4 | auto-review-docs xong (SPECS §6, TEST T86, overview). Sửa thêm CSV chống công thức (U27), ghi trường source vào overview. Chạy auto-review-round2 |
| 2026-11-13 | 4 | auto-review-round2: 1/3 (tiêu chí 1 đạt; 2 và 3 chưa đạt vì U27 chưa ghi lần chạy và vài chỗ docs). Đã sửa: U27 chạy lại (17 test đạt), D11 mở→đã sửa, T95 cập nhật theo định nghĩa mới, số test 12, câu "không bao giờ thất bại", ghi giới hạn N4 vào overview. Không có Blocker/Major. Chờ `approve 4` |
| 2026-11-13 | 4 | Sửa F4: ô chọn ngày chi tiêu chặn quá 366 ngày (U28 đạt). Chờ approve 4 |
| 2026-11-13 | 4 | Người dùng gõ "apporve 4" (lỗi gõ của `approve 4`); UniBot ghi nhận là approve 4. Chuyển bước 5 |
| 2026-11-13 | 4 | `approve 4` (gõ lại đúng cú pháp). Bước 5: DELIVERY.md, stage |
