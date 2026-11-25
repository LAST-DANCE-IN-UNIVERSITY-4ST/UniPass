# UNI-91 Gợi ý hành trình: bàn giao

Ngày 23/11/2026. Trạng thái: `approve 4` đã nhận ngày 23/11/2026; 118 file đã stage (không gồm `.env`, `node_modules`, `frontend/test-results`). Chưa commit: người dùng commit rồi gửi `approve 5`.

## Làm gì
- **Phần lõi (đã có trong HEAD):** `POST /journeys/recommend` (công khai) trả tối đa 3 hành trình bus và metro, cước số nguyên từ công thức cước duy nhất, thời gian ước tính, hướng dẫn từng bước; trang web `/journey` ("Tìm đường").
- **Xếp hạng bằng AI (phần 2):** server hỏi dịch vụ `api/` (`POST /journeys/rank`) thứ tự các hành trình; lỗi, hết giờ, trả rỗng hoặc trả thiếu ứng viên thì dùng quy tắc cũ, vẫn trả 200. Phản hồi thêm `rankingModel`, `rankingModelVersion`, `choiceProbability`, `contrib`. Trang `/journey` hiện nhãn "AI xếp hạng", xác suất và thanh đóng góp.
- **Dữ liệu, huấn luyện, phiên bản (phần 3 và 4):** bộ dữ liệu gốc (6.000 cặp điểm hỏi server thật, giữ 792 truy vấn có từ 2 ứng viên; nhãn do bốn nhóm khách ảo chọn); bốn thuật toán (mô hình lựa chọn, cây quyết định, rừng ngẫu nhiên, tăng cường độ dốc); nhiều tập dữ liệu (mô phỏng, tải CSV, xóa); phiên bản (xem, sửa tên và ghi chú, xóa, đưa vào phục vụ); trang quản trị `/ai-models` ít chữ, tập dữ liệu xem toàn bộ dòng 20 dòng một trang. Quyền `AI:READ`, `AI:MANAGE` cho SYS_ADMIN (V51).
- Không thêm bảng, không đổi cột. AI không tính hay ghi số tiền; cước chỉ là đặc trưng đầu vào.

## Kết quả kiểm thử (23/11/2026, chi tiết ở `TEST.md`)
| Lớp | Kết quả |
|---|---|
| `TEST.md` | 113 ca đạt, 5 chờ người chạy trên thiết bị thật (T53, T54, T55, T68, T69), 0 không đạt, 0 chưa test |
| Java của task (bộ tính, client, dịch vụ, kịch bản, quyền) | 68 đạt |
| pytest `api/` | 61 đạt |
| Vitest `tests/features/journey` và `aiModels` | 40 đạt |
| Hồi quy số đã khóa | `FareCalculatorTest` 8, `DtiAllocationCalculatorTest` 9; 8.595, 18.625, 216.585 + 83.415 = 300.000 không đổi |
| Toàn bộ Java | 1.385 test, 7 lỗi, cả 7 ở ba lớp `Uni95*` của task UNI-95 (xem Việc còn mở) |
| Toàn bộ Vitest | 554 test, 39 lỗi: 36 đã có ở HEAD (so với một bản HEAD sạch), 2 chập chờn khi máy bận (đạt khi chạy riêng), 1 do thay đổi này (`navConfig` U10) đã sửa |

Kết quả đánh giá mô hình trên 159 truy vấn kiểm tra (nhãn mô phỏng): luôn chọn nhanh nhất 46/100, luôn chọn rẻ nhất 45/100, trọng số đặt tay 75/100, mô hình học 74/100 (cây quyết định 74, rừng ngẫu nhiên và tăng cường độ dốc 74). **Mô hình học không hơn trọng số đặt tay**; chênh lệch trong mức dao động ngẫu nhiên (sai số chuẩn khoảng 0,035). Báo cáo phải nói đúng như vậy, và dữ liệu là mô phỏng.

## Kết luận đối chiếu
`KHÔNG KHỚP` (SPECS mục 6). Lý do: hai phát hiện Major của UNI-95 chưa sửa; năm ca thiết bị thật chưa có người xác nhận; hai bước review bị bỏ qua theo yêu cầu (xem dưới); ba điểm Q48, Q49, Q50 là đề xuất chờ xác nhận.

## Hai bước review bị bỏ qua (theo yêu cầu người dùng 23/11/2026)
`auto-review` (`REVIEW.md`) và `auto-review-round2` (`REVIEW-2.md`) **không chạy**, nên không có điểm vòng 2. `auto-review-docs` cũng không chạy (không có `REVIEW.md` để cập nhật); UniBot tự cập nhật tài liệu `docs/overview/`, `docs/api/` và mục 6 của SPECS. Rà soát tĩnh bước 3 vẫn làm (quyền, tải tệp, không ghi tiền).

## Việc còn mở
1. **UNI-95 (AnhNT9, 17/11/2026) trên mã lõi, chưa sửa:** F1 Major (bộ lập hành trình bỏ nhầm hành trình nhanh hơn khi hai điểm đến cho cùng chữ ký, một dòng sửa theo gợi ý của UNI-95), F2 Major (Pareto theo cước gần như vô tác dụng), F3 hệ số "Nhanh nhất" và vé thời gian (cần quyết), F4 docs 06 làm tròn khác Q23. Bảy test của ba lớp `Uni95JourneyOracleTest`, `Uni95JourneyRankingDocsTest`, `Uni95JourneyDocsExercisesTest` đỏ vì các phát hiện này, không do phần AI.
2. **Câu hỏi chờ xác nhận:** Q48 (sửa phiên bản chỉ đổi tên và ghi chú), Q49 (không xóa phiên bản đang phục vụ; có xóa tập dữ liệu), Q50 (trùng tên không phân biệt hoa thường).
3. **Năm ca trên thiết bị thật:** T53, T54, T55 (vị trí hiện tại, sai số lớn, bị chặn quyền) và T68, T69 (iPhone, mở bằng HTTPS) cần người thử.
4. **Lưu bền:** phiên bản và tập dữ liệu tạo trên giao diện nằm trong ổ của container `ai` (`/app/models`, `/app/data`), mất khi dựng lại image; muốn giữ cần gắn volume (chưa làm).
5. Hai điểm rất gần nhau vẫn có thể nhận hành trình có lên xe (phương án chỉ đi bộ tạm bỏ, Q38).
6. Học từ lựa chọn thật của khách chưa xây (cần bảng ghi lựa chọn và đồng ý cá nhân hóa).
7. Test cũ đã có sẵn đỏ ở HEAD, không thuộc UNI-91: 36 test Vitest (kể cả `navConfig` U1 và U2 kỳ vọng số mục menu cũ); `OrderSummary.tsx:79` còn một cảnh báo lint; `WalletSetupRequiredModal.tsx` không còn được dùng.

## Thay đổi cần báo chủ module
- **Kiên (đăng nhập và phân quyền):** migration `V51__ai_model_permissions.sql` thêm `AI:READ` và `AI:MANAGE` cho `SYS_ADMIN` (Q41); đã sửa kỳ vọng ma trận quyền của `IamSeedScenarioTest.t7_permissionMatrix` (SYS_ADMIN nay có sáu quyền) và `SchemaMigrationTest` (số migration 51); ghi ở `docs/database/01-iam-rbac.md` mục 8; tài khoản `fmc.sys-admin` hiện lại trong khung tài khoản demo ở trang đăng nhập (`demoStaffEmails.ts`); mục menu "Mô hình AI" cho SYS_ADMIN và cập nhật `navConfig.test.ts` U10.
- **Bảo (tuyến, trạm):** `StopResponse` thêm `latitude`, `longitude`; đọc `tblRouteVariantStop`; ghi ở `docs/database/02-organization-network.md` mục 7.
- **Tuấn Anh (vé, ví):** thêm `TicketLifecycle.hasUsablePassReadOnly` và `PassengerAccountService.findMyOpenAccountId`; chỉ đọc `WalletService.getBalance`.
- Dịch vụ AI: mở rộng ADR-0003 (Q34), ghi ở `docs/database/10-ai.md`.
- `NetworkScenarioSupport` ghim `unipass.journey.ranking-mode=RULE` để `.env` của máy không quyết định kết quả test.

## Môi trường
Biến mới (tên, không có giá trị ở đây): `JOURNEY_RANKING_MODE` (`MODEL` hoặc `RULE`), `AI_TRAIN_TIMEOUT_MS`; frontend `NEXT_PUBLIC_GEOCODER_URL`; dịch vụ AI tùy chọn `AI_JOURNEY_MODELS_DIR`, `AI_JOURNEY_DATA_DIR`. Đã thêm vào `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`. Chạy `node scripts/init-env.mjs` để `.env` có hai biến mới; môi trường CI cần cả hai nếu chạy test Spring. Phải dựng lại `server` và `ai` (`docker compose up -d --build server ai`) và đăng nhập lại SYS_ADMIN để có quyền mới. Điện thoại cần HTTPS để dùng vị trí: `npm run dev:https` trong `frontend/`.

## Lệnh đã dùng
`.\scripts\unipass-test.ps1 [-TestClasses "..."]`; `cd api; python -m pytest`; `cd frontend; npx vitest run tests/features/journey tests/features/aiModels` (PowerShell, ổ D hoa); `npx tsc --noEmit`; `npx eslint <file>`; `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs`; `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs`; `node scripts/export-openapi.mjs`; `node scripts/test-report.mjs UNI-91 --surefire <chỉ lớp của task> --vitest <chỉ file của task> --write` (nhớ giới hạn đầu vào: mã `T<số>` của UNI-89 trùng mã của UNI-91, nạp cả hai làm sai kết quả). Dữ liệu: `python scripts/collect_journey_candidates.py --pairs 6000`, `python scripts/simulate_journey_choices.py`, `python scripts/fit_journey_utility.py`.

## Một sự cố khi làm việc
Khi dọn một thư mục `git worktree` tạm (dùng để so các lỗi Vitest với HEAD), `git` xóa nhầm một phần `frontend/node_modules` qua liên kết thư mục. Đã khôi phục bằng `npm rebuild` và `npm install` từ lockfile; `package.json` và `package-lock.json` không đổi, `npm ls` không thiếu gói, `tsc` và Vitest chạy lại bình thường.

## File đã stage (118 file)
Mã máy chủ (`server/src/main`: controller, service, dto, config, constant, exception, migration `V51`), kiểm thử máy chủ (`server/src/test`), dịch vụ AI (`api/application`, `api/app`, `api/domain`, `api/scripts`, `api/tests`, `api/data`, `api/models/journey`, `api/Dockerfile`), giao diện (`frontend/src/features/aiModels`, `features/journey`, `services`, `types`, `lib/i18n`, `components/layout/navConfig.ts`, `app/(dashboard)/ai-models`), kiểm thử giao diện (`frontend/tests`), cấu hình (`.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`), tài liệu (`docs/api`, `docs/database` các file 00, 01, 02, 10, `docs/overview` ba chương), toàn bộ thư mục `.vibe/UNI-91/`. Không stage: `.env`, `frontend/test-results/`, `node_modules`.

## Thông điệp commit đề xuất
`UNI-91: AI journey ranking (learned model with rule fallback, datasets, versions, admin screen)`
