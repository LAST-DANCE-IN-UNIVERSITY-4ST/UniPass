# TEST — UNI-89

Spec: `.vibe/UNI-89/SPECS.md` APPROVED
Plan: `.vibe/UNI-89/PLAN.md`

Số liệu khóa (`CLAUDE.md`): metro 8,595 (ga 1→2), metro 18,625 (ga 1→12), bus 6 km = 3,000 + 450×6 = 5,700, hold UNI-27 = 9,750, vé 300,000. Dữ liệu đầu vào của ca thống kê dùng các số này; kết quả mong đợi là tổng cộng theo định nghĩa ở PLAN §2 (8,595 + 18,625 = 27,220; + 5,700 = 32,920; + 300,000 = 332,920).

## Generated cases

### A. Luồng tap (Q2 a, Q3 a+b, Q6 c, Q7: `srs-07` và luật khóa)

Cột "Có sẵn" là ca test đã có trong repo; bước 4 chạy lại và ghi kết quả. Ca ghi "Mới" chưa có, bước 4 viết thêm.

| Id | Spec | Kind | Input | Expected | Có sẵn | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|---|
| T1 | Luật khóa, Q3 a | function | Bus điện tử 6 km, ví đủ: tap-in rồi tap-out | Hold = cước đến cuối tuyến; release = hold − (3,000 + 450×6 = 5,700); ledger khớp | `UNI-100 T1`, `UNI-27 T4` | Đạt | TapRideScenarioTest, RideWalletScenarioTest (51 test chạy 2026-11-13) | 2026-11-13 |
| T2 | Luật khóa | function | Bus chỉ tap-in, không tap-out | Có FARE_HOLD, không có FARE_RELEASE, hold giữ làm cước | `UNI-100 T2`, `UNI-27 T5` | Đạt | TapRideScenarioTest, RideWalletScenarioTest (51 test chạy 2026-11-13) | 2026-11-13 |
| T3 | Luật khóa | function | Metro ga 1→2 và ga 1→12 | 8,595 và 18,625 VND, mỗi lần một dòng FARE_CHARGE | `UNI-100 T6`, `UNI-27 T13` | Đạt | UNI-27 T13 (metro 8,595 và 18,625) đạt; UNI-100 T6 lỗi có sẵn (xem SESSION) | 2026-11-13 |
| T4 | Luật khóa | function | Gửi lại cùng `deviceSeq` | Không trừ hai lần | `UNI-100 T5`, `UNI-27 T10` | Đạt | TapRideScenarioTest, RideWalletScenarioTest (51 test chạy 2026-11-13) | 2026-11-13 |
| T5 | Luật khóa, Ring 1 | function | Bus lên ở điểm Ring 1 trong 01/07/2026–30/06/2027 | Miễn cước (`WAIVED`, `FREE_ENTITLEMENT`) | `UNI-100 T4` | Đạt | TapRideScenarioTest, RideWalletScenarioTest (51 test chạy 2026-11-13) | 2026-11-13 |
| T6 | Luật khóa | function | Vé thời gian: tap-in | Chỉ kiểm tra hạn; tap-out không trừ ví | `T6` trong `NotificationRideScenarioTest` | Đạt | NotificationRideScenarioTest T6 | 2026-11-13 |
| T7 | `docs/database/07` §6 điểm 8, UNI-58 Q4 | function | Tap-in lần hai khi chuyến trước còn `OPEN` | Chuyến trước đóng `EXIT_INFERRED`, cước = số đã giữ; chuyến mới mở; phản hồi có `closedMissedRouteId`. (Đính chính: bản đầu ghi sai là bị từ chối `TAP_ALREADY_IN`, không có nguồn; code và tài liệu 07 nói khác) | Mới | Đạt | TapRideScenarioTest t7 (chạy lại: lớp còn 1 lỗi là T6 của UNI-100) | 2026-11-13 |
| T8 | — | function | Tap-out khi không có tap-in | **Bỏ**: không có nguồn trong `srs-07`/`docs/database`; code coi tap-out lặp của thẻ đã có chuyến là phát lại, chỉ thẻ chưa từng có chuyến mới `TAP_OUT_WITHOUT_IN`. Cần câu hỏi cho Bảo nếu muốn có ca này | — | Bỏ | | |
| T9 | `UNI-27 T2` | function | Tap-in bus khi số dư thấp hơn hold 9,750 | `INSUFFICIENT_BALANCE` (422), không ghi chuyến mới | `UNI-27 T2` (cấp ví) | Đạt | UNI-27 T2 (RideWalletScenarioTest) | 2026-11-13 |
| T10 | Q3 a, UP-RIDE | function | QR đã hết hạn hoặc sai | `QR_CODE_EXPIRED` (422) / `QR_CODE_INVALID` (400), không ghi chuyến | Cần kiểm | Đạt | TapRideScenarioTest t10 | 2026-11-13 |
| T11 | Q6 c, Q3 b | function | Sau tap-in và tap-out bus 6 km, passenger gọi `GET /rides/mine` | Chuyến `COMPLETED`, có giờ lên/xuống, điểm lên/xuống, `fareAmountVnd` = 5,700 | `RideQueryScenarioTest` / cần kiểm | Đạt | UNI-75 T16 (RideHistoryScenarioTest) | 2026-11-13 |
| T12 | Q6 c, Q10 a | function | Sau tap-in bus điện tử bằng ví, gọi `GET /rides/mine` | Chuyến `OPEN`, `heldAmountVnd` = hold backend đã ghi; vé thời gian thì `heldAmountVnd` null | Mới | Đạt | RideHistoryScenarioTest T12 | 2026-11-13 |
| T13 | Q6 c | function | Sau tap-out, passenger xem sổ cái | Có dòng FARE_HOLD và FARE_RELEASE đúng số | `UNI-27 T17` | Đạt | UNI-27 T17 | 2026-11-13 |
| T14 | Q6 c | function | Tap-out bus 6 km | Thông báo "-5.700đ", tuyến, hai trạm, 4.050đ trả lại | `NotificationRideScenarioTest T7` | Đạt | NotificationRideScenarioTest T7 | 2026-11-13 |

### B. C4 Thống kê chi tiêu, backend (`GET /wallets/{id}/spending-summary`)

Fixture: ví của passenger A có ba chuyến đã xong trong tháng 11/2026, metro 8,595, metro 18,625, bus 5,700, một dòng `TICKET_PURCHASE` 300,000; một chuyến bus 5,700 ở kỳ liền trước.

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T20 | Q12 b, PLAN §2 | function | Khoảng chứa cả bốn khoản, không lọc | `metroVnd` 27,220; `busVnd` 5,700; `ticketVnd` 300,000; tổng 332,920; `rideCount` 3 | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T21 | Q12 b | function | Thêm chuyến `OPEN`, `TIME_PASS`, `FREE_ENTITLEMENT` trong kỳ | Tổng và `rideCount` không đổi so với T20 | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T22 | Q12 b, srs-07 | function | Thêm chuyến `EXIT_INFERRED` cước bằng hold 9,750 | Cộng thêm 9,750 vào BUS, `rideCount` +1 | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T23 | Q14 | function | `mode=METRO` | Tổng 27,220; `busVnd` 0; `ticketVnd` 0; `ticketExcludedByFilter` true | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T24 | Q14 | function | `routeId` = tuyến của chuyến bus | Chỉ 5,700; vé loại | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T25 | PLAN §2 kỳ trước | function | Cùng khoảng như T20 | `previous.busVnd` 5,700, các khoản khác 0 | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T26 | Q15 a | function | Thêm một dòng `REFUND` 50,000 trong kỳ | `refundVnd` 50,000; tổng chi vẫn 332,920 | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T27 | Q16 | function | Vé mua lúc 23:30 giờ Việt Nam ngày D | Dòng vé nằm ở bucket ngày D | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T28 | PLAN §2 | function | Kỳ 31 ngày, kỳ 32 ngày | `granularity` DAY, rồi MONTH | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T29 | PLAN §2 | function | `byRoute` hai tuyến | Sắp giảm dần theo tiền; tổng các tuyến = tổng chi chuyến | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T30 | PLAN §3 | function | `from` sau `to`; kỳ 367 ngày | 400 `INVALID_KEY` | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T31 | PLAN §3 | function | Ví của người khác; ví không tồn tại | 403 `UNAUTHORIZED`; 404 `WALLET_NOT_FOUND` | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |
| T32 | Q12 b | function | Ví không có giao dịch | Mọi khoản 0, `series` rỗng hoặc toàn 0, không lỗi | Đạt | SpendingSummaryScenarioTest (13 test) | 2026-11-13 |

### C. Màn hình (Vitest, bước 3a rồi bước 4)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T40 | 4.8 | screen | Mở `/spending`, mock API trả dữ liệu T20 | Thẻ hiện 332.920 ₫ (định dạng vi), Bus 5.700, Metro 27.220, Vé 300.000, 3 chuyến | Đạt | tests/components/spending/SpendingScreen.test.tsx | 2026-11-13 |
| T41 | 4.8 | screen | Bấm "Tháng trước" | Gọi API với từ–đến của tháng trước | Đạt | tests/components/spending/SpendingScreen.test.tsx | 2026-11-13 |
| T42 | 4.8, Q14 | screen | Chọn Metro | Gọi API `mode=METRO`; hiện "Vé không thuộc bộ lọc này" | Đạt | tests/components/spending/SpendingScreen.test.tsx | 2026-11-13 |
| T43 | 4.8 | screen | Bấm một dòng chuyến trong danh sách | Mở biên lai/timeline chuyến đó | Đạt | tests/components/spending/SpendingRideTable.test.tsx | 2026-11-13 |
| T44 | Q16 | screen | Bấm "Xuất CSV" | Tệp CSV có tiêu đề và đúng số dòng chuyến đang lọc | Đạt | tests/components/spending/SpendingRideTable.test.tsx | 2026-11-13 |
| T45 | 4.8 | screen | Ví không có dữ liệu | Hiện trạng thái trống, không lỗi | Đạt | tests/components/spending/SpendingScreen.test.tsx | 2026-11-13 |
| T46 | C3 (đã có trong `RideDetail`) | screen | Mở chi tiết chuyến `COMPLETED` | Timeline: lên (trạm, giờ) → di chuyển → xuống (trạm, giờ) → cước (số tiền) | Đạt | tests/components/ride/RideDetailModal.test.tsx | 2026-11-13 |
| T47 | C3 | screen | Mở chi tiết chuyến `EXIT_INFERRED` | Timeline ghi "không ghi nhận tap-out"; số tiền là hold | Đạt | tests/components/ride/RideDetailModal.test.tsx | 2026-11-13 |
| T48 | Q10 a | screen | `ActiveJourneyCard`, ví, `heldAmountVnd` 9,750 | Hiện "Tạm giữ 9.750 ₫" | Đạt | tests/components/ride/ActiveJourneyCard.test.tsx | 2026-11-13 |
| T49 | Q10 a | screen | `ActiveJourneyCard`, vé thời gian | Hiện "Vé hợp lệ · Không trừ ví", không có số tiền | Đạt | tests/components/ride/ActiveJourneyCard.test.tsx | 2026-11-13 |
| T50 | Q9a | screen | Chuyến `OPEN`, mở bản đồ | Có icon xe và dòng "vị trí ước tính" | Đạt | tests/components/ride/RideDetailModal.test.tsx | 2026-11-13 |
| T51 | Q9 | screen | Chuyến vừa chuyển sang `COMPLETED` | Icon dừng ở trạm xuống, đóng mô phỏng | Đạt | tests/components/ride/RideDetailModal.test.tsx | 2026-11-13 |
| T52 | Responsive | screen | Màn 360 px | Không cuộn ngang; bộ lọc gọn | Chưa test | Không tự động hóa; người dùng xem ở approve ui (T44 có U9) | 2026-11-13 |

### D. Sao kê ví (S1–S4, 4.9)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T60 | 4.9 S1 | screen | Mock 3 dòng: hôm nay, hôm qua, ngày khác | Ba tiêu đề nhóm "Hôm nay", "Hôm qua", ngày; dòng nằm đúng nhóm | Đạt | tests/components/wallet/WalletLedgerList.test.tsx | 2026-11-13 |
| T61 | 4.9 S2 | screen | Dòng `TOPUP` CR 100,000 | Hiện "+100.000đ", số dư sau, icon nạp | Đạt | tests/components/wallet/WalletLedgerList.test.tsx | 2026-11-13 |
| T62 | 4.9 S2 | screen | Dòng chuyến (TRIP) held 9,750, released 4,050, paid 5,700 | Số tiền chính "−5.700đ"; phụ "Đã giữ 9.750đ · Hoàn 4.050đ" (số do API trả) | Đạt | tests/components/wallet/WalletLedgerList.test.tsx | 2026-11-13 |
| T63 | 4.9 S2 | screen | Dòng `HOLD_OPEN` (chưa xuống xe) | Có nhãn "Đang tạm giữ"; số tiền là số đã giữ | Đạt | tests/components/wallet/WalletLedgerList.test.tsx | 2026-11-13 |
| T64 | 4.9 S3 | screen | Bấm một dòng chuyến | Chuyển sang `/wallet/transactions/{id}`; trang bill có trạng thái, số tiền lớn, hành trình lên → xuống, đã giữ/đã hoàn/thực trả, mã, số dư sau | Đạt | tests/components/wallet/WalletLedgerList.test.tsx | 2026-11-13 |
| T65 | 4.9 S3 | screen | Bấm "Sao chép mã" | Mã giao dịch được ghi vào clipboard | Đạt | tests/components/wallet/StatementBillScreen.test.tsx | 2026-11-13 |
| T66 | 4.9 S3 | screen | Bấm "Tải biên lai" | Gọi tạo PNG với đúng số tiền và mã | Đạt | tests/components/wallet/StatementBillScreen.test.tsx | 2026-11-13 |
| T67 | 4.9 S4 | screen | Bấm chip "Nạp" rồi "7 ngày" | Gọi API `category=TOPUP` và `from`/`to` của 7 ngày; danh sách làm mới | Đạt | tests/components/wallet/WalletLedgerList.test.tsx | 2026-11-13 |
| T68 | 4.9 S4 | screen | Còn trang tiếp, bấm "Xem thêm" | Gọi trang kế tiếp và nối vào danh sách | Đạt | tests/components/wallet/WalletLedgerList.test.tsx | 2026-11-13 |
| T70 | 4.9 S3 | screen | Mở thẳng `/wallet/transactions/{id}` khi không có dữ liệu nhớ | Tìm trong sao kê; có thì hiện bill, không có thì cảnh báo "Không tìm thấy giao dịch này" và nút về lịch sử | Đạt | tests/components/wallet/StatementBillScreen.test.tsx | 2026-11-13 |
| T69 | Responsive | screen | Màn 360 px | Trang bill vừa màn hình, không cuộn ngang | Chưa test | Không tự động hóa; người dùng xem ở approve ui (T44 có U9) | 2026-11-13 |

### E. Màn quét AFC mô phỏng (4.10)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T80 | 4.10 Q20 | screen | Mở `/gate` với máy đã lưu | Hiện tên điểm, mã thiết bị, "Sẵn sàng · Đưa mã QR vào" | Đạt | tests/components/gate/GateKiosk.test.tsx | 2026-11-13 |
| T81 | 4.10 Q19 a | screen | Hai khách quẹt liên tiếp trên Máy vào | Cả hai gửi `BOARD`, màn không tự đổi chiều | Đạt | tests/components/gate/GateKiosk.test.tsx | 2026-11-13 |
| T82 | 4.10 Q19 a | screen | Bật Máy ra rồi quẹt | Gửi `ALIGHT` với đúng thiết bị, tuyến, điểm | Đạt | tests/components/gate/GateKiosk.test.tsx | 2026-11-13 |
| T83 | 4.10 Q20 | screen | Quẹt lên thành công (hold 9,750, dư 90,250 do server trả) | Màn lớn "Mời lên xe", hiện 9.750 ₫ và 90.250 ₫ | Đạt | tests/components/gate/GateKiosk.test.tsx | 2026-11-13 |
| T84 | 4.10 Q20 | screen | Server từ chối "Vé hết hạn" | Màn lớn "Từ chối" kèm lý do | Đạt | tests/components/gate/GateKiosk.test.tsx | 2026-11-13 |
| T85 | 4.10 Q20 | screen | Sau kết quả vài giây | Tự về "Sẵn sàng" | Đạt | tests/components/gate/GateKiosk.test.tsx | 2026-11-13 |
| T86 | 4.10 Q18, rà soát G1 | screen | Quẹt lỗi rồi một khách khác quẹt QR khác | Khách sau dùng số thiết bị mới, không nhận lại số của lần lỗi | Đạt | tests/components/gate/GateTapPanel.test.tsx (10 test đạt sau sửa G1) | 2026-11-13 |

### F. Dashboard tap cho nhân viên (4.11)

Số liệu kiểm: 15/1/2025 (thứ Tư), taps lên 4, xuống 3, từ chối 1; chuyến hoàn tất 3, đang đi 1, quá hạn 1, tự đóng 1; cước 5.700 + 8.595 + 18.625 + 9.750 = 42.670; metro 8.595 + 18.625 = 27.220.

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T90 | 4.11, Q21, Q22 | function | Tổng kỳ | Lên 4, xuống 3, từ chối 1; hoàn tất 3, đang đi 1, quá hạn 1, tự đóng 1, đủ điều kiện 5, cước 42.670 | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T91 | 4.11 | function | Lọc Metro | Lên 1, xuống 1, hoàn tất 2, cước 27.220 | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T92 | 4.11 | function | Xu hướng một ngày | Theo giờ: 08h lên 3, 09h xuống 2, 17h lên 1, 18h xuống 1 | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T93 | 4.11 | function | Bản đồ nhiệt | Thứ Tư (3) các giờ 8, 9, 17, 18 với 3, 2, 1, 1 | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T94 | 4.11 | function | Top ga | Lên: ga A 3, ga B 1; xuống: ga B 3 | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T95 | 4.11 | function | Theo phương tiện | BUS 2 chuyến đã xong 15.450 (5.700 + 9.750); METRO 2 chuyến đã xong 27.220; chuyến đang mở không tính (định nghĩa sửa theo rà soát D5: số chuyến và cước cùng một tập) | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T96 | 4.11 | function | Cặp đi - đến | A→B 2, B→A 1 | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T97 | 4.11 | function | Lọc trạng thái chuyến | Hoàn tất 3, đang đi 1, quá hạn 1, tự đóng 1, tất cả 6 | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T98 | 4.11 | function | Lọc ga B | 3 chuyến | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T99 | 4.11 | function | Danh sách quẹt | Quẹt từ chối có mã lý do; tổng 8; mới nhất trước | Đạt | StaffAnalyticsRepositoryScenarioTest (12 test) | 2026-11-13 |
| T100 | 4.11 | screen | Mở dashboard | 8 chỉ số theo số server trả (42.670 ₫, 60%, tự đóng 1) | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |
| T101 | 4.11 | screen | So kỳ trước | "+2 (+100%)", "+22.670 ₫" | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |
| T102 | 4.11 | screen | Chọn Hôm nay | Chưa gọi lại API đến khi bấm Áp dụng; sau đó gọi với từ = đến | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |
| T103 | 4.11, Q23 | screen | Nhân viên một đơn vị | Không có công tắc phương tiện | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |
| T104 | 4.11 | screen | Chưa chọn tuyến | Lọc ga yêu cầu đúng một tuyến | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |
| T105 | 4.11 | screen | Tab Chuyến đi, bấm Xem | Hành khách đã che; ngăn chi tiết có đã giữ 9.750, đã hoàn 4.050 | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |
| T106 | 4.11, Q24 | screen | Tab Cần kiểm tra | Hiện quẹt từ chối kèm lý do và chuyến quá hạn; chỉ xem | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |
| T107 | 4.11 | screen | API lỗi | Hiện thông báo lỗi, không hiện dashboard trống | Đạt | tests/components/dashboard/StaffDashboardScreen.test.tsx | 2026-11-13 |

### G. Ghi nhận quẹt bị từ chối (4.13, bảng `tblTapAttempt`)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T110 | 4.13 R5 b | function | Quẹt với QR không hợp lệ | Có một dòng `tblTapAttempt` (`QR_CODE_INVALID`, `IN`, đúng tuyến, điểm, thiết bị, không có thẻ); `tblTapEvent` không tăng | Đạt | TapRideScenarioTest t110 | 2026-11-13 |
| T111 | 4.13 | function | Quẹt chấp nhận | Không có dòng `tblTapAttempt` mới | Đạt | TapRideScenarioTest t111 | 2026-11-13 |
| T112 | 4.13 | function | Quẹt lỗi tuyến với QR đọc được | Dòng ghi mã `ROUTE_NOT_FOUND` và giữ mã thẻ | Đạt | TapRideScenarioTest t112 | 2026-11-13 |
| T113 | 4.13 | function | 1 từ chối trong `tblTapEvent` + 2 lần trong `tblTapAttempt` | Quẹt bị từ chối = 3; lọc Metro = 0 | Đạt | StaffAnalyticsRepositoryScenarioTest t113 | 2026-11-13 |
| T114 | 4.13 | function | Danh sách quẹt bị từ chối | 3 dòng, mới nhất trước, mỗi dòng có nguồn; tổng chấp nhận 7; tất cả 10 | Đạt | StaffAnalyticsRepositoryScenarioTest t114 | 2026-11-13 |
| T108 | 4.13 | screen | Tab Giao dịch quẹt | Hiện một lần chấp nhận và một lần từ chối kèm lý do, hai mã không đụng nhau | Đạt | StaffDashboardScreen.test.tsx | 2026-11-13 |

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches | Result |
|---|---|---|---|---|---|---|---|
| U1 | PLAN §2 | `from`=1/11, `to`=30/11 (30 ngày) | `previousWindow` | 2/10 → 31/10 | PLAN §2 kỳ trước | Lệch một ngày, kỳ khác độ dài | Đạt |
| U2 | PLAN §2 | kỳ đúng 31 ngày và 32 ngày | `granularity` | DAY rồi MONTH | SPECS 4.8 | Sai ngưỡng 31 | Đạt |
| U3 | Q9 | 3 trạm cách nhau, `secondsPerStage`=5, `elapsedMs`=0 | `simulatedPosition` | Tại trạm 1 | Q9 b | Bắt đầu sai trạm | Đạt |
| U4 | Q9 | cùng dữ liệu, `elapsedMs`=2500 (nửa chặng) | `simulatedPosition` | Giữa trạm 1 và trạm 2 (trung điểm) | Q9b (1) | Nội suy sai | Đạt |
| U5 | Q9 | `elapsedMs` lớn hơn tổng thời gian | `simulatedPosition` | Dừng ở trạm cuối, `done` | Q9 | Chạy vượt cuối tuyến | Đạt |
| U6 | Q9 | đã tap-out ở trạm 2 | `simulatedPosition` | Về đúng trạm 2, dừng | Q9, Q11 | Tap-out sớm mà icon không dừng | Đạt |
| U7 | Q9 | `secondsPerStage` ≤ 0 hoặc không phải số | `simulatedPosition` | Dùng mặc định 5, không lỗi | Q9b, giả định mặc định 5 | Chia cho 0 | Đạt |
| U8 | 4.8 | "Tháng này", "Tháng trước", "7 ngày" tại 13/11/2026 | `spendingRangePreset` | 1/11–13/11; 1/10–31/10; 7/11–13/11 | 4.8 | Sai biên tháng | Đạt |
| U9 | Q16 | Hai chuyến, một tên tuyến có dấu phẩy | `buildSpendingCsv` | Tiêu đề + 2 dòng; ô có dấu phẩy được đặt trong dấu nháy | Q16 | CSV vỡ cột | Đạt |
| U10 | Q10 a | `RideRecord.heldAmountVnd`=9,750 | `RideHistoryMapper.toResponse` | `heldAmountVnd` = 9,750; null giữ null | Q10 a | Mất trường khi map | Đạt |
| U12 | 4.9 S1 | Mốc `2026-11-13T00:30+07:00` và `2026-11-12T23:30+07:00` | `groupByDay` (hôm nay 13/11 giờ VN) | Hai nhóm "today" và "yesterday" (không lệch theo UTC) | 4.9 S1 | Gom sai ngày do múi giờ | Đạt |
| U13 | 4.9 S2 | `direction` CR/DR, `entryType` | `ledgerDisplayAmount` | CR → dấu +, DR → dấu −; chuyến: `paidVnd` nếu có, không thì `heldVnd` | 4.9 S2 | Sai dấu, sai số hiển thị | Đạt |
| U14 | 4.9 S2 | `summaryCode` HOLD_OPEN / HOLD_KEPT / TRIP | `ledgerStatus` | holding / settled / success | 4.9 S2 | Nhãn trạng thái sai | Đạt |
| U15 | 4.10 Q18 | Đồng hồ 1,8e12 ms; hai lần gọi cùng mili giây; đồng hồ lùi | `nextDeviceSeq` | Bắt đầu từ đồng hồ (không phải 1); tăng ít nhất 1; không bao giờ lùi | 4.10 Q18 | Tải lại trang quẹt trùng số cũ | Đạt |
| U16 | 4.10 Q20, CLAUDE.md | Quẹt lên hold 9,750; xuống 5,700 hoàn 4,050; metro 8,595 | `describeTapOutcome` | Hiện đúng số server trả; mời lên xe; cước chuyến; hoàn lại | CLAUDE.md số khóa | Hiện sai số, sai tông màu | Đạt |
| U17 | 4.10 Q20 | Quẹt lên đóng chuyến trước; EXIT_INFERRED; từ chối | `describeTapOutcome`, `describeTapError` | Cảnh báo kèm lý do; từ chối kèm lý do hoặc 3 số thiếu số dư | 4.10 | Không phân biệt cảnh báo và từ chối | Đạt |
| U20 | 4.11 | Hôm nay 13/11/2026 | `dashboardPresetRange` | Hôm nay, hôm qua, 7 ngày (7/11–13/11), 30 ngày (15/10–13/11) | 4.11 | Lệch biên kỳ | Đạt |
| U21 | 4.11 | Bộ lọc khởi đầu | `initialDashboardFilter` | 7 ngày, tất cả phương tiện; đơn vị khóa theo phương tiện | 4.11 Q23 | Mở đầu sai phạm vi | Đạt |
| U22 | 4.11 | Chế độ, 2 tuyến, 1 ga | `activeFilterCount` | 3; kỳ không tính | 4.11 | Đếm sai số bộ lọc | Đạt |
| U23 | 4.11 | 3 hoàn tất trên 5 | `completionPercent` | 60; 1/3 = 33,3; 0/0 không có tỷ lệ | 4.11 công thức | Chia cho 0, lấy lượt lên trừ xuống | Đạt |
| U24 | 4.11 | Hai kỳ | `changeLabel` | +2 (+100%), −1 (−25%), 0, +3 khi kỳ trước bằng 0 | 4.11 | Sai dấu, chia cho 0 | Đạt |
| U25 | 4.11 | 18, 65 phút | `formatDuration` | "18 phút", "1 giờ 05 phút" | 4.11 | Định dạng sai | Đạt |
| U27 | 4.11 Q24 | Ô chữ bắt đầu bằng `=`, `+`, `-`, `@` | `toCsv` | Có dấu nháy đầu để bảng tính không chạy như công thức; số giữ nguyên | OWASP CSV injection | Chèn công thức qua CSV | Đạt |
| U28 | 4.8, PLAN §2 | Kỳ 366 ngày, 367 ngày, kỳ ngược | `isWithinSpendingLimit` | 366 hợp lệ; 367 và kỳ ngược không hợp lệ | PLAN §2 (kỳ tối đa 366 ngày, tính cả hai đầu) | Chọn kỳ mà API từ chối | Đạt |
| U26 | 4.11 Q24 | Ô có dấu phẩy và nháy | `toCsv` | Ô được đặt trong nháy, nháy được nhân đôi | RFC 4180 | CSV vỡ cột | Đạt |
| U30 | 4.11 | from sau to | `StaffAnalyticsServiceImpl.overview` | `INVALID_KEY` | 4.11 | Nhận kỳ sai | Đạt |
| U31 | 4.11 Q23 | Nhân viên bus xin METRO | `overview` | Vẫn chỉ bus | Q23 | Nhân viên đơn vị xem được đơn vị khác | Đạt |
| U32 | 4.11 | Nhân viên FMC | `overview` | Được lọc theo phương tiện | Q23 | Khóa nhầm FMC | Đạt |
| U33 | 4.11 | Ngày tương lai, không có ngày | `overview` | Cắt về hôm nay (giờ Việt Nam) | 4.11 | Kỳ vượt hôm nay | Đạt |
| U34 | 4.11 Q23 | Mã hành khách | `journeys` | `UP-••••` và 4 ký tự cuối, không gì khác | Q23 | Lộ mã hành khách | Đạt |
| U35 | 4.11 Q22 | Chuyến mở 13 giờ, 2 giờ; tự đóng | `journeys` | Quá hạn, đang đi, tự đóng | Q22 | Sai trạng thái chuyến | Đạt |
| U36 | 4.11 | Trạng thái, loại, kết quả lạ; giá trị trống | `journeys`, `taps` | `INVALID_KEY`; trống = không lọc | 4.11 | Nhận giá trị lạ | Đạt |
| U37 | 4.11 | Kỳ 1/1–13/11/2026 | `overview` | Cắt còn 90 ngày: 16/8 – 13/11 | 4.11 | Kỳ quá 90 ngày | Đạt |
| U38 | 4.11 Q23 | FMC không lọc; có lọc tuyến hoặc phương tiện; nhân viên bus | `exceptions` | Chỉ FMC không lọc đọc cảnh báo gian lận | Q23 | Lộ cảnh báo cho nhân viên đơn vị | Đạt |
| U11 | Q12 b | Tiền là số nguyên VND | Dựng `SpendingSummaryResponse` | Không có trường số thực; không có phép chia tiền | CLAUDE.md số nguyên VND | Số thực, làm tròn | Đạt |

## Unit-test run

| Command | Result |
|---|---|
| `unipass test SpendingSummaryScenarioTest,SpendingPeriodCalculatorTest,RideHistoryScenarioTest,TapRideScenarioTest,RideWalletScenarioTest,NotificationRideScenarioTest` | 51 test: đạt 48, lỗi 3 ở lần chạy đầu; sau sửa chuẩn kiểm T7 và bỏ T8, `TapRideScenarioTest` còn 1 lỗi là T6 của UNI-100 (không tìm thấy ga `METRO_G01`, chưa xác định nguyên nhân). Lớp khác đạt hết |
| `cd frontend && npx vitest run tests/components/gate tests/features/gate tests/components/wallet/WalletLedgerList.test.tsx tests/components/wallet/StatementBillScreen.test.tsx tests/components/ride tests/components/spending tests/features/ride tests/features/spending tests/features/wallet/ledgerPresentation.test.ts` | Đạt toàn bộ (các file của UNI-89) |
| `unipass test TapRideScenarioTest,StaffAnalyticsRepositoryScenarioTest,StaffAnalyticsServiceImplTest,RideWalletScenarioTest,NotificationRideScenarioTest` | 54 test, đạt 53; lỗi duy nhất là UNI-100 T6 (có sẵn). Gồm T110–T114 mới |
| `unipass test StaffAnalyticsRepositoryScenarioTest,StaffAnalyticsServiceImplTest,SpendingSummaryResponseTest` | 12 + 10 + 1 test, đạt hết (sau sửa theo rà soát: T95 chỉ đếm chuyến đã xong, kiểm giá trị lọc, kỳ 90 ngày, phạm vi cảnh báo) |
| `cd frontend && npx vitest run tests/components/dashboard tests/features/dashboard tests/features/spending` | đạt hết (dashboard 9 + 9 test; spending U9; sau thêm U27 CSV chống công thức: 17 test đạt) |
| `cd frontend && npx vitest run` (toàn bộ) | 486 test: 472 đạt, 14 lỗi ở 9 file (LoginForm, EntitlementApplyForm, EntitlementReviewPanel, NotificationBell, NotificationInbox, RecommendationCard, WalletTopUpForm, demoStaffEmails, navConfig). Chạy lại đúng 9 file đó trên bản sạch của HEAD: cùng 14 lỗi, nên không do UNI-89 |
