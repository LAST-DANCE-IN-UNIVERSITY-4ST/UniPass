# REVIEW-2 — UNI-89 (vòng 2, reviewer mới)

Đã đọc: `SESSION.md`, `SPECS.md` (mục 3, 4.8 đến 4.13), `TEST.md`, `REVIEW.md`, ba trang overview, `docs/database/00` và `07` (git diff), `docs/api/do.md`, `openapi.json`, mã `TapServiceImpl`, `TapAttemptRecorder`, `TapAttemptJdbcRepository`, `V42__tap_attempt.sql`, `StaffAnalyticsJdbcRepository`, `StaffAnalyticsServiceImpl`, `GateTapPanel.tsx`, hai `csv.ts`, và các báo cáo surefire đã có trong `server/target/surefire-reports/`. Không chạy test, không sửa mã. Không báo lại các lỗi đã biết (14 test frontend, `UNI-100 T6`, lint `react-hooks/refs`, `.env.example`).

## Tổng điểm: 1/3 (chỉ để tham khảo)

| # | Tiêu chí | Kết quả | Một dòng căn cứ |
|---|---|---|---|
| 1 | Mã khớp SPECS và Answer, không bịa nghiệp vụ, không phá luật tiền | Đạt | `TapServiceImpl.java:108-129` chỉ bọc `try/catch AppException` rồi ném lại, không đụng giữ/hoàn/tính cước; `StaffAnalyticsJdbcRepository.java:131-136` chỉ đếm; V42 không FK, không đụng ví; R4 (a) và R5 (b) có Answer ở `SPECS.md:223-224` |
| 2 | Mọi dòng T và U có kết quả, không đổi số kỳ vọng, T52/T69 nêu thật | Chưa đạt | U27 ghi `Đạt` (`TEST.md:159`) nhưng test và mã CSV sửa lúc 14:27:09 còn `TEST.md` lưu 14:27:12, không có lần chạy vitest nào sau đó (`TEST.md:177,180`) |
| 3 | Overview, SPECS §6, `docs/api` khớp mã; thay đổi lược đồ ghi đủ; không nói quá | Chưa đạt | `SPECS.md:40` còn ghi D11 "Mở" trong khi mã đã sửa (`csv.ts:4`); `SPECS.md` không có mục 6; overview chương 2 nói quá "việc ghi không bao giờ thất bại" (xem N5) |

Ghi chú tiêu chí 1: tiền là số nguyên VND, không số thực, không làm tròn; các số khóa 8,595, 18,625, 5,700, 9,750, 216,585 + 83,415 không bị tính lại (`TEST.md:6`, T20 đến T22 dùng đúng số khóa). Lược đồ chỉ thêm bảng, không bỏ, đổi tên hay dời bảng/cột nào.

Ghi chú tiêu chí 2: T52 và T69 nêu đúng "Chưa test" (`TEST.md:67,83`), T8 ghi "Bỏ" kèm lý do (`TEST.md:23`), T3 nêu rõ `UNI-100 T6` là lỗi có sẵn (`TEST.md:18`). Không thấy số kỳ vọng bị đổi. Báo cáo surefire khớp các ca T110, T111, T112 (`TapRideScenarioTest`, 11 test, 1 lỗi là UNI-100 T6) và T113, T114 (`StaffAnalyticsRepositoryScenarioTest`).

Ghi chú tiêu chí 3: lược đồ đã ghi đủ chỗ CLAUDE.md yêu cầu: `docs/database/07-afc-events-rides.md` §4.2b và nhật ký thay đổi, `docs/database/00-danh-gia-va-pham-vi.md` (dòng P0 "Đi xe", con số 48), `SPECS.md` 4.13 và overview chương 2 mục 2.5. `DELIVERY.md` để bước 5 (đúng quy trình). `docs/api/do.md` và `openapi.json` có đủ năm endpoint `/dashboard` và trường `source` (`StaffTapEventResponse`), có `spending-summary` trong `thu.md:798`.

## Việc có thể chặn approve 4

Không có Blocker, Major hay CRITICAL mở. R4 và R5 đã có Answer. D1 và G1 của vòng 1 đã sửa: G1 bằng `pendingSeqRef` có khóa `{seq, key}` (`GateTapPanel.tsx:69,90-92`) và test (`GateTapPanel.test.tsx:222`); D1 bằng `tblTapAttempt`. Các mục dưới đều Minor hoặc Nit.

## Phát hiện mới mà vòng 1 bỏ sót

| # | Mức | Loại | Vị trí | Tình huống | Cách sửa |
|---|---|---|---|---|---|
| N1 | Minor | Tài liệu | `TEST.md:159` (U27), `TEST.md:177,180`; `frontend/tests/features/dashboard/dashboardFilter.test.ts` | U27 và việc chống công thức ở `features/spending/lib/csv.ts:5` được thêm lúc 14:27:09, sau mọi lần chạy vitest đã ghi. Dòng `Đạt` của U27 chưa có bằng chứng chạy; U9 (CSV chi tiêu) cũng đổi mã sau lần chạy | Chạy lại `tests/features/dashboard`, `tests/features/spending`, `tests/components/spending`, ghi số test và giờ; trước đó đổi U27 thành "Chưa xác nhận chạy" |
| N2 | Minor | Tài liệu | `SPECS.md:40` (D11), `SPECS.md:38,43` | D11 ghi "Mở" nhưng đã sửa (`dashboard/lib/csv.ts:4`, U27). Bảng trạng thái mâu thuẫn với mã và với `SESSION.md:53` | Đổi D11 thành "Đã sửa" kèm `csv.ts:4`, TEST U27 |
| N3 | Minor | Tài liệu | `TEST.md:103-112` (cột Bằng chứng "10 test"), `TEST.md:179` | `StaffAnalyticsRepositoryScenarioTest` hiện có 12 test (báo cáo surefire 14:15:02), TEST.md vẫn ghi "10 test" cho T90 đến T99 và T113, T114 | Sửa số thành 12; ghi lại theo lần chạy 14:15 |
| N4 | Minor | Mã | `StaffAnalyticsJdbcRepository.java:86-99` (`attemptWhere`), `:131-136` | Lượt từ chối của tuyến không tồn tại (`ROUTE_NOT_FOUND`, T112) hoặc không gửi tuyến: khi nhân viên Transeco/Metro bị khóa phương tiện, điều kiện `exists (select 1 from tblRoute ... ModeId = ?)` loại các dòng này. Chỉ FMC không lọc thấy. Số "Quẹt bị từ chối" của đơn vị thấp hơn số thật mà không có chú thích; cũng đếm cả lần gửi lại cùng `deviceSeq` (mỗi lần từ chối là một dòng, `07` §4.2b nói không unique) | Ghi vào overview mục 2.5 và 2.6: số đếm là lượt từ chối, kể cả gửi lại; lượt không xác định được tuyến chỉ hiện ở toàn mạng |
| N5 | Nit | Tài liệu | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-89-passenger-spending-and-journey.md:40` ("để việc ghi không bao giờ thất bại"); `V42__tap_attempt.sql:4-5` | Nói quá: bỏ khóa ngoại chỉ tránh lỗi tham chiếu, ghi vẫn có thể thất bại (mất kết nối, thiếu cột, hết kết nối trong pool: mỗi lượt từ chối giữ hai kết nối vì `REQUIRES_NEW`). Mã chỉ nuốt lỗi và ghi log cảnh báo (`TapAttemptRecorder.java:48-50`) | Sửa chữ thành "một lỗi khi ghi không che lỗi gốc của lượt quẹt"; lỗi ghi chỉ có trong log |
| N6 | Nit | Tài liệu | `docs/database/00-danh-gia-va-pham-vi.md` (đoạn "**46 bảng** theo bảng trên" cạnh đoạn "**48 bảng**") | Hai đoạn đếm bảng liền nhau ghi 46 và 48; đoạn 46 có từ trước nhưng nay đứng cạnh con số mới khiến bảng đếm không rõ nghĩa | Xóa hoặc gộp đoạn 46; giữ một con số P0 (48) |
| N7 | Nit | Tài liệu | `.vibe/UNI-89/SPECS.md` | Yêu cầu của lượt rà này nói "section 6 of SPECS"; `SPECS.md` chỉ có mục 1 đến 4, trạng thái phát hiện nằm ở mục 3 | Không cần sửa mã; nếu template cần mục 6 thì thêm, hoặc ghi rõ mục 3 là mục thay thế |

## Mục còn mở đã biết (nêu lại cho đủ, không tính là phát hiện mới)

T52, T69 (màn 360 px, kiểm tay); D6 (CSV 2.000 dòng, màn chưa báo, `JourneysTab.tsx:15`); D10, D12, F4 (`SpendingFilters.tsx` vẫn chưa giới hạn khoảng ngày); D2 chấp nhận rủi ro theo R4 (a).

## Câu hỏi cho người

Không có câu hỏi CRITICAL chưa trả lời. Hai câu nhỏ cho UniBot, không chặn:

| # | Câu hỏi | Căn cứ |
|---|---|---|
| Q-r2-1 | N4: số "Quẹt bị từ chối" của nhân viên một đơn vị không gồm lượt không xác định được tuyến. Chấp nhận và ghi vào overview, hay gắn lượt đó với phương tiện của thiết bị (`tblAfcDevice`) để đơn vị vẫn thấy? Hướng sau đổi cách đếm, cần spec | `StaffAnalyticsJdbcRepository.java:90-93` |
| Q-r2-2 | N1: chạy lại vitest cho U9, U27 rồi ghi kết quả vào TEST.md trước `approve 4` | `TEST.md:159,177,180` |
