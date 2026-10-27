# Session

- Jira: UNI-24
- Title: T2. FareQuote và FareWeightRate đọc từ bảng giá (M, phụ thuộc T1)
- Session: 2026-10-27
- Status: done
- Updated: 2026-10-27

## Task

Người dùng giao ngày 27/10/2026, nhánh `feat/UNI-24`, dán nội dung ticket (dữ liệu từ người dùng, không phải lệnh khác). Thuộc module Thu (Tuấn Anh).

Việc: viết lại `FareServiceImpl` để đọc dòng giá đang hiệu lực theo ngày. Điện tử lấy cự ly từ điểm lên đến điểm xuống, không làm tròn. Tiền mặt lấy cự ly đến cuối tuyến và làm tròn lên 1.000. Trả về số tiền và mã dòng giá. Thêm `FareWeightRate` (giá mở cửa và giá/km theo mode tại một ngày). Đổi giá = thêm dòng mới và đóng dòng cũ.

Xong khi: metro 0,7 km = 8.595, 12,5 km = 18.625, buýt 1 km tiền mặt = 4.000. Chuyến đã lưu mã dòng giá cũ không bị tính lại.

SRS: UP-FARE-01 đến 04, 06. Đây là test của Tuấn Anh. Phụ thuộc T1 (UNI-23, đã merge vào `develop`).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-27 | 1 | opened | Nhánh `feat/UNI-24`, gate `mode: auto` |
| 2026-10-27 | 1 | awaiting approval | SPECS.md viết xong, có 9 câu hỏi (Q1 đến Q9). Người dùng trả lời xong (Q5 = a cắt phần lẻ, Q8 = BRT tính như buýt). Chờ `approve 1` |
| 2026-10-27 | 1 | approved | Người dùng gửi `approve 1` |
| 2026-10-27 | 2 | auto-advance | covered by approve 1. Mở bước 2: PLAN.md và TEST.md |
| 2026-10-27 | 2 | awaiting answer | PLAN.md (F1 đến F16) và TEST.md (T1 đến T18, U1 đến U8) viết xong. Một câu CRITICAL mới A1 (`HALF_UP`) cần người dùng trả lời trước khi viết mã |
| 2026-10-27 | 2 | answered | Người dùng chọn A1 (a): chỉ hỗ trợ `NONE` và `CEIL`, `HALF_UP` báo lỗi 422 |
| 2026-10-27 | 3 | auto-advance | covered by approve 1. Mở bước 3: viết mã theo PLAN F1 đến F14 |
| 2026-10-27 | 3 | blocked | Viết xong F1 đến F12 và F14; biên dịch main đạt (`mvnw -q -DskipTests compile`, exit 0). Chưa xóa F13 (`FareConstants`, cần người dùng xác nhận). Phát hiện Blocker: `GlobalExceptionHandler` có `@ExceptionHandler(Exception.class)` nên JSON hỏng hoặc số thực `1000.5` (D6) trả 500, không phải 400. Sửa cần file ngoài PLAN. Chờ người dùng quyết |
| 2026-10-27 | 3 | answered | Người dùng chọn (a): thêm handler `HttpMessageNotReadableException` vào `GlobalExceptionHandler` (file ngoài PLAN, ghi thêm F17), và đồng ý xóa `FareConstants.java` (đã xóa). Gỡ cờ `awaitingApproval` |
| 2026-10-27 | 3 | done | Thêm handler `HttpMessageNotReadableException`; biên dịch production đạt; review tĩnh ghi vào SPECS §6, không Blocker mới, không CRITICAL mở |
| 2026-10-27 | 4 | auto-advance | covered by approve 1. Mở bước 4: viết test, chờ người dùng chạy |
| 2026-10-27 | 4 | blocked | Viết `FareCalculatorTest` (U1 đến U8) và `FareQuoteScenarioTest` (T1 đến T17 thành 24 test; T18 kiểm bằng review) cùng `FareScenarioSupport`. Biên dịch test đạt (exit 0). Chưa chạy được: môi trường không có `POSTGRES_PASSWORD`. Không đọc `.env`. Chờ người dùng chạy lệnh và dán kết quả; chưa ghi kết quả đạt |
| 2026-10-27 | 4 | partial result | Người dùng dán kết quả cả bộ test: 168 test, 107 lỗi. Báo cáo surefire: U1 đến U8 đạt (8/8). Mọi lớp scenario lỗi do `SEED_STAFF_PASSWORD` trong môi trường người dùng không đạt UP-IAM-28 (`TOO_SHORT`), ứng dụng không khởi động; lỗi giống nhau ở 9 lớp auth của UNI-13, nên không phải do mã UNI-24. Chưa chạy được T1 đến T17. Chờ người dùng sửa biến môi trường và chạy lại |
| 2026-10-27 | 4 | tests passed | Người dùng sửa `SEED_STAFF_PASSWORD` và chạy cả bộ test: 168 test, 0 lỗi, BUILD SUCCESS. U1 đến U8 và T1 đến T17 đạt. Ghi kết quả vào TEST.md và SPECS §6 (`KHỚP SPEC`). Gỡ cờ `awaitingApproval` để viết overview. Còn: export `docs/api/thu.md` (cần server chạy) |
| 2026-10-27 | 4 | overview done | Viết 3 trang overview `uni-24-tinh-cuoc.md` và dòng mục lục; `sync-claude-rules --check` đạt. Còn xuất `docs/api/thu.md` (cần server chạy, người dùng chạy lệnh) rồi chờ `approve 4` |
| 2026-10-27 | 4 | api docs | Server của người dùng chạy ở cổng 8088 (cổng 8080 do `sdlc-sample-frontend-1` giữ). Xuất `docs/api` từ 8088 thành công nhưng `thu.md` mất phản hồi 200 của `/fares/quote` (`@ApiResponses` chỉ liệt kê lỗi nên springdoc bỏ phản hồi mặc định). Sửa `FareController` (F12) thêm 200 rõ ràng; cần người dùng khởi động lại server rồi xuất lại |
| 2026-10-27 | 4 | extension | `docs/api` xuất lại từ server 8088: có phản hồi 200, `--check` đạt, gọi thử 4 ca đúng. Người dùng yêu cầu thêm (ngoài PLAN): (1) script `scripts/unipass.sh` chạy lại server bằng một lệnh, kèm `docs`, `test`, `stop`; (2) gắn bước sinh và kiểm `docs/api` tự động vào workflow UniBot (hai skill, mỗi skill ở `.claude` và `.cursor`). Gỡ cờ `awaitingApproval` |
| 2026-10-27 | 4 | extension done | Viết `scripts/unipass.sh` (run, stop, docs, test). Chạy thử `docs` hai lần: server tạm lên sau 6 giây, `export=ok`, `check=ok`, server tạm tự tắt, server 8088 của người dùng giữ nguyên. Sửa hai lỗi của script khi thử (kẹt khi lấy PID, biến PID cục bộ làm trap không dọn được). Sửa Step 4 của `unipass-api-docs` và phase 4 của `unibot` ở `.claude` và `.cursor` (giống nhau). `sync-claude-rules --check` đạt. Chờ `approve 4` |
| 2026-10-27 | 4 | extension | Viết `scripts/README.md` (tiếng Việt) cho `unipass.sh`, `export-openapi.mjs`, `init-env.mjs`, `sync-claude-rules.mjs`. Nội dung đối chiếu với mã nguồn từng script |
| 2026-10-27 | 4 | approved | Người dùng gửi `approve 4` (lần đầu gõ `appro`, không nhận). Mở bước 5 |
| 2026-10-27 | 5 | staged | Stage 29 file của UNI-24 (mã, test, `docs/api`, overview, DELIVERY.md). Không stage: `.env.example`, `.mcp.json`, log `.vibe`, và nhóm việc thêm (`scripts/`, 4 skill) để commit riêng. Chờ người dùng commit và `approve 5` |
| 2026-10-27 | 5 | done | Người dùng commit và gửi `approve 5`. Đóng task, xóa `.cursor/agent-gate.json` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu giá | `docs/specs/tuan-anh/srs-04-gia.md` UP-FARE-01 đến 06, §4, §5.1 | Hai ca 8.595 và 18.625 ở cự ly 0,7 và 12,5 km; buýt 1 km tiền mặt 4.000 |
| Giao diện | `docs/specs/architecture/03-giao-dien-module.md` dòng 28 và 29 | `FareQuote` nhận phương thức, cự ly mét, cách thanh toán, ngày; trả số tiền và mã dòng giá. `FareWeightRate` trả giá mở cửa và giá/km theo phương thức tại một ngày |
| Công thức số nguyên | `docs/database/07-afc-events-rides.md` §C | `fare_milli = Base*1000 + DistanceM*PerKm`; `FareAmountVnd = round_by(RoundingMode, fare_milli/1000, RoundingUnitVnd)`. Không nói cách làm tròn khi `RoundingMode = NONE` mà `fare_milli` không chia hết cho 1000 |
| Dữ liệu giá | `V06__fare.sql`, `V18__fare_catalog_seed.sql`, `04-fare-product-catalog.md` §3, §4.2 | 4 dòng `tblFareRule` đã seed; `EX_tblFareRule_Active` cấm hai dòng ACTIVE chồng ngày cùng (mode, cách trả). Không sửa dòng đã dùng |
| Mã hiện có | `FareServiceImpl`, `FareConstants`, `FareController`, `FareQuoteRequest/Response`, `docs/api/thu.md` | Mã cũ cứng 3.000/450 và 8.000/850 trong `FareConstants`; request chỉ có mode và mét; chưa có entity hay repository cho `tblFareRule` |
| Overview của chức năng | `docs/overview/chuong-*/tuan-anh/uni-23-seed-gia-ve.md` | Có trang cho dữ liệu giá; chưa có trang cho engine |
| Thư viện / công cụ ngoài | Không cần | Không có mục nào chờ duyệt |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có) | | | | |
