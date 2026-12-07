# REVIEW UNI-97 (vòng 1, bước 4): lát tách theo phương tiện, cảnh báo theo tổ chức, luật liên thông và luật cấp thẻ

Người rà soát: `auto-review`, 04/12/2026. Đã đọc: `SPECS.md` (§4.13 Q53 đến Q74, §6.0), `PLAN.md` (§12, §12a, §13), `TEST.md` (từ dòng 90 đến hết), `docs/database/10-ai.md`, các file mã và test của lát cắt. Chưa chạy lại test (chỉ đọc kết quả đã ghi trong `TEST.md:159-171`). Trang overview đọc ở mức đối chiếu tên, không rà từng câu.

## 1. Kết luận

`KHÔNG KHỚP`

Lý do: ô Kết quả của T29 đến T39, T41 đến T44 và U23, U24 còn trống hoặc ghi "Chưa test" (`TEST.md:121-136`, `TEST.md:169`), T40 chỉ đạt ý (a). Có một câu hỏi CRITICAL (phân quyền) chưa có Answer (R1). Phần đã chạy (U20, U21, U22, U15b, ca T40 (a), SchemaMigrationTest, IamSeedScenarioTest) đạt. Khi các ca còn trống được viết và đạt, và R1, R4 có Answer, có thể xét lại.

Lát cắt này không chạm tiền, cước, giữ hoặc hoàn tiền, phân bổ DTi. Không có số khóa nào bị đổi (`SPECS.md:303`).

## 2. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Cảnh báo ngoài phạm vi tổ chức: mở chi tiết trả 403 hay 404 | PLAN D24 (`PLAN.md:342`), chưa có Answer | `FraudAlertScope.java:52-57` (cả `requireCanSee` và `requireCanReview` ném `FRAUD_ALERT_OUT_OF_SCOPE` 403); `FraudAlertQueryServiceImpl.java:85` | 403 làm lộ việc cảnh báo tồn tại (đoán mã UUID khó, nhưng vẫn là rò rỉ tồn tại giữa hai nhà vận hành). Chọn 403, hay 404 giống "không tìm thấy"? | Người vận hành quyết |
| R2 | CRITICAL | Nhãn huấn luyện từ cảnh báo do luật (liên thông, cấp thẻ) | Q68 chỉ nói `ALERT_REVIEW` lấy `ModeId` từ cảnh báo | `AiLabelServiceImpl.java:52-58` chép `alert.getModeId()`; `CrossModeTravelServiceImpl.java:82` gán `ModeId` của lần quẹt thứ hai; `CardVelocityServiceImpl.java:79` gán `null` | Cảnh báo luật bị `CONFIRMED` hoặc `FALSE_POSITIVE` có thành nhãn huấn luyện của model phương tiện không? Hiện: liên thông thành nhãn của phương tiện lần quẹt sau, cấp thẻ (ModeId NULL) không vào model nào | Không dùng nhãn từ cảnh báo luật để huấn luyện (luật không phải điểm model, Q69) |
| R3 | CRITICAL | Cảnh báo model có `OrganizationId` NULL | Q59 chỉ nói lấy từ chuyến `PRIMARY` mới nhất | `GuardScoringServiceImpl.java:194-195` (không có chuyến cùng phương tiện trong 24 giờ thì NULL, chỉ `REGULATOR` thấy) | Chấp nhận, hay suy đơn vị từ tuyến của lượt bị từ chối | Chấp nhận và ghi vào model card; thẻ chỉ có lượt bị từ chối thì đã có luật cấp thẻ |
| R4 | CRITICAL | Các vai trò đang có `FRAUD:VIEW` mất toàn bộ quyền xem | Q54 (`SPECS.md:221`) chỉ nói `CLEARING_CENTER` không xem tất cả; hậu quả cho `AUDITOR`, `SUPPORT_AGENT`, `CLEARING_APPROVER` không được nêu | `V23__security_share_open_ride.sql:56-64` gán `FRAUD:VIEW` cho bốn vai trò, ba trong số đó seed ở `FMC` (`StaffSeeder.java:44-49`, tổ chức `CLEARING_CENTER`); `FraudAlertQueryServiceImpl.java:57-65` trả danh sách rỗng, không báo lỗi, cho người không phải `REGULATOR` và có tổ chức khác với mọi cảnh báo | Kiểm toán viên, chăm sóc khách hàng, người duyệt bước 1 vẫn có quyền `FRAUD:VIEW` nhưng thấy danh sách rỗng và 403 khi mở chi tiết. Đúng ý Q54 hay cần ngoại lệ (ví dụ `AUDITOR` chỉ đọc)? Việc này đụng RBAC của Kiên (Q65) | Hỏi Kiên cùng lúc báo P1 |
| R5 | CRITICAL | Người duyệt trước thắng khi hai tổ chức cùng duyệt | Q74 (`SPECS.md:257`) | `FraudAlertReviewServiceImpl.java:78-81`; `BaseEntity` có `@Version`, `GlobalExceptionHandler.java:61` bắt lỗi khóa lạc quan | Hai giao dịch đồng thời cùng đọc `NEW`: một bên thành công, bên kia nhận lỗi khóa lạc quan, mã trả về có phải 409 hay 422 theo spec không (T40 (c) hiện chỉ định nghĩa trường hợp tuần tự, 422) | Xác nhận 409 cho ca đồng thời, thêm ca test |

## 3. Phát hiện

| # | Mức | Trạng thái | Mã/Tài liệu | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| D1 | Major | Xác nhận | Mã (test) | `TEST.md:121-136`, `TEST.md:169` | Q53, Q54, Q59, Q63, Q70, Q72, Q74 | Các nhánh nhiều rủi ro nhất chưa có test chạy: T33, T34 (tổ chức từ chuyến `PRIMARY`; D21 nói hai nguồn "phải cho cùng kết quả" nhưng chưa kiểm), T39 (ai thấy cảnh báo nào), T40 (b), (c) (`REGULATOR` duyệt, người sau bị 422), T41 (backfill migration trên dữ liệu thật), T42 (cả hai model `ACTIVE` mới retire `FRAUD_GUARD`; QG6 theo từng mã), T43 (bất biến tiền), T44, T29 đến T32. Chỉ có U20 đến U22 và T40 (a). Không thể kết luận `KHỚP SPEC` | Viết `GuardByModeScenarioTest` và `FraudAlertScopeScenarioTest` đúng kế hoạch (`PLAN.md:316`), chạy, điền Kết quả và Bằng chứng |
| D2 | Minor | Xác nhận | Mã | `GuardScoringServiceImpl.java:166-174` kết hợp `CrossModeTravelServiceImpl.java:69-70`, `:82` | PLAN D12, D19 (`PLAN.md:337`: "cùng loại") | Hai bộ lọc trùng lặp khác nhau. Cảnh báo liên thông đang `NEW` mang `ModeId` của lần quẹt thứ hai, nên `openAlertCards` (chỉ lọc theo `ModeId`, không theo loại) bỏ qua thẻ đó ở model cùng phương tiện dù lý do khác. Ngược lại cảnh báo model loại `IMPOSSIBLE_TRAVEL` (từ `AlertTypeCalculator`, vì tốc độ) đang mở làm luật liên thông bỏ qua thẻ, nên đơn vị của lần quẹt thứ hai có thể không nhận cảnh báo. Ví dụ: thẻ X có cảnh báo model BUS `IMPOSSIBLE_TRAVEL` cho nhà A, sau đó đi metro rồi buýt B quá nhanh: luật liên thông không báo nhà B | Lọc cảnh báo mở theo `ModelId` (model so với luật) hoặc theo cặp (loại, `ModelId`), không chỉ theo loại hoặc chỉ theo phương tiện; thêm ca test |
| D3 | Minor | Xác nhận | Mã | `CrossModeTravelServiceImpl.java:107-117` và `FraudAlertWriter.java:50` | Q53, Q55, D21 | Hai nguồn tổ chức khác nhau: luật liên thông lấy `tblRouteOperator PRIMARY` theo ngày (có thể NULL khi tuyến không có dòng hiệu lực); cảnh báo model lấy `tblRide.OrganizationId` (NOT NULL, `V10:49`). Nếu hai nguồn khác nhau thì cùng một tuyến có hai chủ. Cảnh báo liên thông với `OperatorId` NULL bị ép thành cảnh báo chỉ `REGULATOR` thấy mà không ghi cảnh báo | Dùng một hàm lấy tổ chức (sửa `NetworkQuery.operatorOrganizationId` hoặc `tblRide.OrganizationId`), kiểm bằng T33 |
| D4 | Minor | Xác nhận | Mã | `fraudView.ts:71-74` (frontend) | Q53, `V18` (BUS = 1, METRO = 2) | Giao diện tự dịch `modeId` 1 và 2 thành tên; một mã khác trả về chuỗi gì không được xử lý trong đoạn đã đọc. Không tính điểm hay lọc quyền ở trình duyệt, đúng quy tắc, chỉ lặp mã cố định | Lấy tên phương tiện từ API hoặc ghi hằng số cạnh `GuardMode` |
| D5 | Minor | Nghi ngờ | Mã | `GuardScoringServiceImpl.java:83-104` (`@Transactional` bao cả hai lời gọi HTTP chấm điểm và hai luật) | Q16 | Một lỗi ở luật cấp thẻ (ví dụ thiếu dòng registry `CARD_VELOCITY_RULE`, `AI_MODEL_UNAVAILABLE`) làm rollback toàn bộ cảnh báo đã ghi cho BUS và METRO; giao dịch giữ mở trong lúc gọi FastAPI. Xác nhận bằng cách chạy trên cơ sở dữ liệu thiếu dòng đó | Tách giao dịch theo phương tiện và theo luật, hoặc ghi rõ hành vi tất cả hoặc không |
| D6 | Minor | Xác nhận | Tài liệu | `PLAN.md:349-352` (§12a) và `PLAN.md:276` | PLAN §13.4 | Kế hoạch ghi `FraudAlertOrganizationResolver` vẫn là hàm mới, §12a ghi đã bỏ; F1 ở `SPECS.md:317` nói "ghi đổi kế hoạch ở bước 4" nhưng §13.4 chưa sửa. Cũng `TEST.md:115` ghi "Q85 đến Q67" (nhầm), T33, T39, T40 trích "Q85" không có trong spec | Sửa §13.4, sửa số hiệu Q trong `TEST.md` |
| D7 | Minor | Xác nhận | Mã (phạm vi) | `git status` | `PLAN.md` §13.5 | Cây làm việc có nhiều file ngoài danh sách của kế hoạch (ví dụ `PassengerIdentityController`, `EntitlementServiceImpl`, `CloudinaryEvidenceStorage`, `StaffAnalyticsController`, `TapAnalyticsDemoSeeder`) thuộc việc khác. Nếu cùng một commit với UNI-97 thì vi phạm "chỉ file trong PLAN.md" | Tách commit theo task trước khi `approve 5` |

R2, R3 và F5 (tên đơn vị) là các mục đã biết; F5 chỉ là thiếu tính năng (Minor), không tính lỗi.

Không phát hiện: số tiền bị chạm, float, khóa ngoại từ bảng tiền sang bảng AI, `toResponse` viết tay (mapper MapStruct được dùng ở `FraudAlertQueryServiceImpl.java:66`, `:86`), cấu hình cứng trong mã mới. `V54` chỉ thêm cột, giữ tên cột cũ, có chỉ mục cho ba khóa ngoại mới (`V54:81-83`), khớp Q65. Luật cấp thẻ tính biên 15:00 và 60:00 là trong cửa sổ (`CardVelocityCalculator.java:32-35`, khớp Q73). Luật liên thông dùng trần của cặp khác loại, bỏ qua khi thiếu điểm dừng hoặc cùng phương tiện (`CrossModeTravelCalculator.java:25-30`, khớp Q61).

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Báo Kiên về quyền `AI:FRAUD_REVIEW` gán cho `REGULATOR_APPROVER` (`V54:104-110`) và về R4 | Q65, Q74: "báo Kiên trước khi merge lát 2" | Soạn tin cho Kiên, kèm câu hỏi R4. Chưa kiểm `tblRoleConflict` cho `REGULATOR_APPROVER` (Q74 hẹn kiểm ở bước 3) | S | Có |
| P2 | Danh sách rỗng không phân biệt "không có cảnh báo" và "ngoài phạm vi" | Q53, Q54 | Màn hình ghi tên đơn vị đang xem (kèm F5: thêm `organizationName` vào DTO) | S | Có |
| P3 | Giai đoạn chuyển model: khi chỉ `FRAUD_GUARD` cũ `ACTIVE`, `run()` ném 409 (`GuardScoringServiceImpl.java:94-96`) và cảnh báo dừng đến khi một model theo phương tiện lên `ACTIVE` | Q63 | Ghi vào hướng dẫn demo thứ tự train BUS rồi METRO rồi thăng cấp; thứ tự thăng cấp cần kịch bản | S | Có |
| P4 | Thẻ mô phỏng cũ có `ModeId` NULL không vào model nào (F4 của `SPECS.md:320`) | Q68 | Ghi vào `DELIVERY.md`, nhắc chạy lại mô phỏng | S | Có |
| P5 | Ca thử race hai người duyệt cùng lúc | Q74 | Thêm một ca test đồng thời (R5) | M | Có, nếu còn thời gian |

## 5. Bảng trace (rút gọn)

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| Q53, Q59 `ModeId`, `OrganizationId` | `V54`, `FraudAlertWriter`, `GuardScoringServiceImpl.raiseAlert` | T33, T34 | Chưa test |
| Q54, Q72, Q74 phạm vi xem và duyệt | `AlertScopeCalculator`, `FraudAlertScope`, `FraudAlertQueryServiceImpl`, `FraudAlertReviewServiceImpl` | U22, T39, T40 | U22 đạt; T40 (a) đạt; còn lại chưa test |
| Q55, Q61 luật liên thông | `CrossModeTravelCalculator`, `CrossModeTravelServiceImpl` | U20, T35 đến T37 | U20 đạt; T35 đến T37 chưa test |
| Q60, Q67, Q73 luật cấp thẻ | `CardVelocityCalculator`, `CardVelocityServiceImpl` | U21, T38 | U21 đạt; T38 chưa test |
| Q56, Q58, Q62 đặc trưng theo phương tiện | `FraudFeatureBuilderImpl` | T29, T30, T44 | Chưa test |
| Q57, Q71 k riêng, mô phỏng theo phương tiện | `AiGuardProperties`, `GuardScoringServiceImpl`, `GuardSimulationServiceImpl` | T31, T32, U15b, U24 | U15b đạt; còn lại chưa test |
| Q63, Q64, Q68, Q70 model theo mã, nhãn có `ModeId` | `GuardModel`, `AiGuardModelServiceImpl`, `AiLabelServiceImpl` | T41, T42, U23 | Chưa test |
| UP-AI-04, UP-AI-05 AI không chạm tiền | toàn lát | T43 | Chưa test |

Mã khớp phần lớn các câu Q53 đến Q74 khi đọc; còn lệch hai điểm cần quyết (R1, R4) và hai chỗ lệch nhỏ so với kế hoạch (D2, D3). Test mới chỉ phủ phần tính thuần, chưa phủ phần quyền và dữ liệu thật.

## 6. Cập nhật docs

`auto-review-docs`, 04/12/2026. Không sửa mã, thư mục `api/`, test hay giá trị kỳ vọng.

| Phát hiện | Việc đã làm | File |
|---|---|---|
| D1 (Mã, test) | Không sửa tài liệu để che; ghi "Chưa test" ở chương 3 và SPECS 6.2, kết luận giữ `KHÔNG KHỚP` | `SPECS.md` §6, chương 3 |
| D2 (Mã, UniBot đã sửa) | Ghi hành vi mới (lọc cảnh báo mở theo model hoặc luật) ở chương 2 mục 2.6a; SPECS 6.2 ghi "Đã sửa" | chương 2, `SPECS.md` |
| D3, D4, D5, D7 (Mã) | Chỉ ghi vào SPECS 6.2, chưa sửa mã nên không đổi mô tả hành vi | `SPECS.md` |
| D6 (Tài liệu) | UniBot đã sửa `PLAN.md` §13.4 và số Q trong `TEST.md`; SPECS 6.2 ghi "Đã sửa" | `SPECS.md` |
| R1, R4 (CRITICAL) | Thêm vào SPECS 6.1 (Trả lời: Chờ) và vào "điểm chưa chốt" chương 2, 3.4; chương 2 nay nói 403 chưa chốt | `SPECS.md`, chương 2, chương 3 |
| R2, R3, R5 | Như trên | như trên |
| P1 đến P5 | Ghi vào SPECS 6.3 | `SPECS.md` |
| API | `scripts/unipass.sh docs` cho `check=ok`; `docs/api/` là bản sinh từ chú thích mã, không sửa tay. Mô tả 403 `FRAUD_ALERT_OUT_OF_SCOPE` của chi tiết và duyệt chưa có trong chú thích (dòng 1208, 1257 chỉ ghi thiếu `AI:FRAUD_REVIEW`); cần UniBot thêm chú thích nếu R1 chốt | không đổi |
| Trạng thái dán | Giữ `Chưa khớp spec` (kết luận `KHÔNG KHỚP`; kiểm đọc được còn lỗi cũ ở các đoạn đã có từ trước) | chương 3 |

---

# REVIEW UNI-97, lát §4.14: khóa ngoại `tblRoute.ModeId` đến `tblTransportMode` (vòng 1, 07/12/2026)

Người rà soát: `auto-review`. Đã đọc: `SPECS.md:259-303` (§4.14, Q92 đến Q96, G-FK2), `PLAN.md:354-380` (§14), `TEST.md:174-185` (T-FK1 đến T-FK6), `V55__route_mode_fk.sql`, `V18__fare_catalog_seed.sql:4-5,28-47`, phần diff của `SchemaMigrationTest.java` (version 55, `uni97TFk1` đến `uni97TFk4`, hàm `routeInsert`), `docs/database/02-organization-network.md:246` và dòng nhật ký 280. Không chạy lại test; chỉ đọc kết quả đã ghi: `SchemaMigrationTest` 31/31 và 15 lớp scenario 265/265 (`TEST.md:180-185`). Lát này không chạm tiền, cước, giữ hoặc hoàn tiền, phân bổ.

## 1. Kết luận (lát §4.14)

`KHỚP SPEC`

Điều kiện đã kiểm: không có ô Kết quả trống hoặc lỗi (`TEST.md:180-185` đều "Đạt"), không có câu hỏi CRITICAL mở (Q92 đến Q96 đều có Answer, `SPECS.md:267-271`), không có Blocker hay Major. Còn bốn Minor và Nit ở mục 3, trong đó F2 và F3 nên xử lý trước `approve 4`. Kết luận này chỉ cho lát §4.14, không thay đổi kết luận `KHÔNG KHỚP` của lát trước ở các mục 1 đến 6.

## 2. Câu hỏi cho người (lát §4.14)

Không có câu hỏi CRITICAL mới. Q92 (phạm vi chỉ `tblRoute`), Q93 (`RESTRICT`), Q94 (chỉ mục), Q95 (tên, số V55), Q96 (không dòng lệch) đều có Answer. Một điểm Nghi ngờ về Q96 ở F4 chỉ là rủi ro vận hành, không phải câu hỏi nghiệp vụ.

## 3. Phát hiện (lát §4.14)

| # | Mức | Trạng thái | Mã/Tài liệu | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | Mã (test) | `SchemaMigrationTest.java` `uni97TFk3` (dòng `assertEquals("23503", failureState("DELETE FROM tblTransportMode WHERE ModeCode = 'BUS'"))`); `V18:41-47` | Q93, T-FK3 | Ca T-FK3 không phân biệt được FK mới với FK cũ. `tblFareRule` đã có FK `FK_tblFareRule_Mode ... on delete restrict` (`V18:42`) và `V18` seed quy tắc cước cho BUS (con số 3,450 ở T17), nên `DELETE` dòng BUS bị `23503` ngay cả khi V55 chưa tồn tại. Phần chứng minh thật chỉ là câu kiểm `confdeltype = 'r'` của `fk_tblroute_mode`, mà câu này cũng không xác nhận cột hay bảng đích. Kết quả "Đạt" ở `TEST.md:182` vì vậy yếu hơn mô tả "Có tuyến ModeId = 1; xóa dòng BUS bị từ chối" | Làm ca độc lập với `tblFareRule`: dùng một dòng `tblTransportMode` tạm (mã mới) chỉ được `tblRoute` tham chiếu, rồi `DELETE` kỳ vọng `23503`; hoặc kiểm `pg_constraint` theo `conrelid = 'tblroute'::regclass`, `confrelid = 'tbltransportmode'::regclass`, `confdeltype = 'r'`. Không đổi giá trị kỳ vọng |
| F2 | Minor | Xác nhận | Tài liệu | `PLAN.md:376-377` (§14.3) so với `docs/overview/` và `.vibe/UNI-97/DELIVERY.md` | "Schema change rule" (CLAUDE.md), Q92 | Kế hoạch yêu cầu ghi thay đổi vào trang overview mạng lưới, `SPECS.md` và `DELIVERY.md`. `grep` `FK_tblRoute_Mode` và `tblRoute.ModeId` trong `docs/overview` và `DELIVERY.md` không trả dòng nào; chỉ có `docs/database/02-organization-network.md:280` và `SPECS.md` §4.14 | Sau khi `approve 4`, `auto-review-docs` hoặc UniBot ghi thêm vào trang overview mạng lưới và `DELIVERY.md` (bước 5). Nếu overview chỉ mô tả hành vi, ghi ngắn: "tuyến chỉ nhận `ModeId` có trong bảng phương tiện" |
| F3 | Minor | Xác nhận | Tài liệu | `docs/database/02-organization-network.md:280` ("Báo Bảo (chủ `tblRoute`)") | CLAUDE.md "Owners" (Bảo giữ routes, stops; Tuấn Anh giữ routes, stops, tap và ride từ 16/11) | Dòng nhật ký nói "Báo Bảo" nhưng không có bằng chứng đã báo, và bảng Owners hiện ghi routes và stops thuộc Tuấn Anh (Collect, Measure) còn Bảo giữ tìm tuyến và điểm dừng cho khách. Ghi sai chủ sở hữu thì người nhận tin không đúng | Xác nhận chủ `tblRoute` theo `docs/report/00-phan-cong.md` rồi sửa tên trong dòng nhật ký, và gửi tin thực tế |
| F4 | Minor | Nghi ngờ | Mã (vận hành) | `V55__route_mode_fk.sql:5-6`; `SPECS.md:271` | Q96 | Q96 chỉ kiểm trên DB local của người vận hành ("kết quả chỉ đúng cho DB đó", `SPECS.md:271`). Flyway chạy khi server khởi động. Môi trường khác có dòng `tblRoute.ModeId` ngoài `{1, 2}` thì `ADD CONSTRAINT` lỗi và server không lên. Migration không có bước kiểm hay thông báo rõ. Xác nhận bằng cách chạy truy vấn Q96 trên từng DB sẽ nhận V55 | Chạy truy vấn Q96 trên mọi DB dùng chung trước khi merge; ghi vào `DELIVERY.md`. Không thêm lệnh sửa dữ liệu trong migration nếu chưa có Answer |
| F5 | Nit | Xác nhận | Mã (chú thích) | `V03__network.sql:2` | Q95 | Comment đầu V03 vẫn nói `ModeId` không có khóa ngoại. Hợp lệ vì migration đã áp dụng không được sửa (Q95: "Không sửa V03") và comment V55 giải thích lệch này | Không sửa. Chỉ ghi nhận để người đọc sau không tin comment V03 |

Không phát hiện: đổi hay bỏ cột, bảng (V55 chỉ `ADD CONSTRAINT` và `CREATE INDEX`, khớp "Schema change rule"); thứ tự migration (V55 sau V18 nơi `tblTransportMode` được tạo); tên `FK_tblRoute_Mode` và `ON DELETE RESTRICT` khớp mẫu V18 và `02-organization-network.md:246`; chỉ mục theo quy tắc `unipass-backend` (Q94); chỉ `tblRoute` (Q92, không lấn sang `tblRide`, `tblVehicle`, `tblPassAllocationLine`); không đổi entity (Hibernate `validate` vẫn đạt); không chạm số khóa; không có float, endpoint hay màn hình. Ca T-FK1 (`23503` với ModeId 99), T-FK2 (1 và 2 được nhận) và T-FK4 (chỉ mục tồn tại) kiểm đúng điều chúng nêu. Câu chèn `routeInsert` dùng mã duy nhất mỗi ca nên không đụng nhau.

## 4. Đề xuất bổ sung (lát §4.14)

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P6 | Ba bảng còn lại (`tblRide`, `tblVehicle`, `tblPassAllocationLine`) cùng thiếu FK `ModeId` | Q92 để mở (G-FK2) | Giữ trong Gaps. Khi quyết, cân nhắc thêm FK dạng `NOT VALID` rồi `VALIDATE` riêng để tránh khóa lâu trên bảng lớn | M | Không bắt buộc |
| P7 | Ca kiểm trực tiếp ràng buộc bằng `pg_constraint` (bảng cha, bảng con, cột) | T-FK3, T-FK4 | Thêm một ca đọc `pg_constraint` cho `fk_tblroute_mode` thay cho kiểm `confdeltype` rời | S | Có |

## 5. Bảng trace (lát §4.14)

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| Q93 từ chối ModeId lạ | `V55:5-6` | T-FK1 `uni97TFk1` | Đạt (`TEST.md:180`) |
| Q93 nhận ModeId 1 và 2 | `V55:5-6` | T-FK2 `uni97TFk2` | Đạt (`TEST.md:181`) |
| Q93 `ON DELETE RESTRICT` | `V55:5-6` | T-FK3 `uni97TFk3` | Đạt, nhưng chưa tách khỏi FK của `tblFareRule` (F1) |
| Q94 chỉ mục | `V55:8` | T-FK4 `uni97TFk4` | Đạt (`TEST.md:183`) |
| Q95 phiên bản 55, migrate lần hai không đổi | `V55`, `SchemaMigrationTest` version "55" | T-FK5 | Đạt (`TEST.md:184`) |
| G-FK1 không vỡ test scenario chèn `tblRoute` | không đổi | T-FK6 | Đạt, 15 lớp 265 ca (`TEST.md:185`) |
| Q96 không dòng lệch | không áp dụng | truy vấn Q96 | Chỉ đúng trên DB local (F4) |
| Nhật ký thiết kế | `docs/database/02-organization-network.md:280` | không áp dụng | Có; overview và `DELIVERY.md` chưa ghi (F2) |

## 6a. Cập nhật docs (lát §4.14)

`auto-review-docs`, 07/12/2026. Không sửa mã, test, giá trị kỳ vọng; không ghi `DELIVERY.md` (bước 5).

| Phát hiện | Việc đã làm | File |
|---|---|---|
| F1 (Mã, UniBot đã sửa) | Ghi `uni97TFk3` nay đọc `pg_constraint`, 31/31, vào trace | `.vibe/UNI-97/SPECS.md` §6.5 |
| F2 (Tài liệu) | Thêm đoạn "Cập nhật 07/12/2026" về khóa ngoại vào mục 3.5 trang mạng lưới; `DELIVERY.md` để bước 5 | `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-59-mang-luoi-seed.md` |
| F3 (Tài liệu, UniBot đã sửa) | Chủ `tblRoute` là Tuấn Anh ở nhật ký thiết kế; ghi nhận trong SPECS §6.5 | `SPECS.md` |
| F4 (vận hành) | Không đổi docs; ghi vào SPECS §6.5 là kết quả Q96 chỉ đúng DB local | `SPECS.md` |
| F5 (Nit) | Không đổi: comment V03 giữ nguyên theo Q95 | không |
| P6, P7 | P6 giữ ở G-FK2; P7 đã làm trong sửa F1 | `SPECS.md` |
| API | Không có endpoint đổi, không chạy `scripts/unipass.sh docs`, `docs/api/` không đổi | không |
