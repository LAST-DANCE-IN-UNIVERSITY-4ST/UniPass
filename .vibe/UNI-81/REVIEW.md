# REVIEW vòng 1: UNI-81 (thông báo)

Kết luận: `KHÔNG KHỚP`

Lý do: bảng "Unit-test run" trong `TEST.md:77-80` còn trống và U1 đến U15 (`TEST.md:57-73`) không có cột Result (luật `unipass-review` coi ô Result trống ở bước 4 là KHÔNG KHỚP). Ngoài ra có 1 Major xác nhận, 1 Major nghi ngờ và 4 câu hỏi CRITICAL chưa có đáp án. Không thấy Blocker. Cả 41 ca T đều `Đạt` theo `TEST.md:11-51`. Tôi không chạy test; số liệu 54 test server và 24 Vitest lấy theo lời người giao việc, không đối chiếu được từ báo cáo trong `server/target/`.

Phạm vi đọc: mã backend (publisher, notifier, resolver, dispatch, stream, repository, migration V37, cấu hình, các điểm gắn ở 6 service) và test trace. Phần frontend chỉ đối chiếu qua kết quả Vitest trong `TEST.md`, chưa đọc từng component.

Đã kiểm, không có lỗi:
- Outbox nằm trong giao dịch của người gọi: `NotificationPublisherImpl.java:79` dùng `REQUIRED`, dòng ghi ở `:111-125`; T1 cover rollback.
- Tín hiệu Redis chỉ gửi sau commit: `NotificationPublisherImpl.java:208-219`, chỉ mang `userAccountId` (`RedisNotificationSignal`), lỗi Redis được nuốt (T16).
- Tự từ chối (`REQUIRES_NEW`): `SettlementRunRejectHelper.java:57` gọi `settlementNotifier.rejected(...)` trong giao dịch mới, nên thông báo vẫn commit dù yêu cầu trả 409 (T29).
- Số tiền: `RIDE_CHARGED` lấy `fareAmount` đã ghi trên chuyến, không tính lại (`TapServiceImpl.notifyRideCharged`); `NotificationRenderer.formatMoney` dùng `long` và từ chối số âm. T7 đối chiếu 8.595đ và bus 6 km (5.700đ, hoàn 4.050đ), khớp CLAUDE.md.
- Loại maker khỏi người duyệt và loại người đã ký: `ApproverEligibility.select` và `NotificationRecipientResolverImpl.java:64-68`.
- Sở hữu hộp thư: `NotificationRepository.findOwned` trả 404 cho id của người khác; preference chỉ cho hành khách (403 với nhân viên).
- Cấu hình chỉ đọc từ env, không có fallback: `application.properties` (khối UNI-81), `NotificationProperties`, `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`. Không thấy bí mật trong mã.
- Mapper: `NotificationMapper` và `NotificationPreferenceMapper` có mặt; không có `toResponse` viết tay trong service.

## Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| 1 | CRITICAL (quyền xem, sở hữu dữ liệu) | Kế toán một nhà vận hành nhận tổng doanh thu và thực chi của cả kỳ (gồm các nhà vận hành khác) | B20, B21 yêu cầu "tiền" cụ thể; `srs-08-bu-tru.md` UP-CLR-13 nói kế toán trả lời cho tổ chức của mình; spec không nói kế toán thấy tổng của kỳ | `SettlementNotifierImpl.java:87,94-97` (SUBMITTED gửi `run.getTotalGrossRevenueVnd` và `run.getTotalNetPayableVnd` cho từng kế toán); `:116-122` (APPROVED cũng gửi tổng kỳ cho mọi bên trong `relatedParties`, gồm kế toán, xem `:200-201`) | Kế toán nhà vận hành có được thấy tổng doanh thu và thực chi toàn kỳ trong thông báo không, hay chỉ số liệu sao kê của tổ chức mình? | |
| 2 | CRITICAL (eligibility, phê duyệt) | Người nhận `IDENTITY_SUBMITTED`, `ENTITLEMENT_SUBMITTED` suy ra từ quyền `IDENTITY:REVIEW` và `ENTITLEMENT:REVIEW`, không lọc theo tổ chức | Q22 ghi "[suy ra, chờ xác nhận]"; ô Answer chỉ có lời người dùng yêu cầu, không xác nhận quy tắc | `NotificationPublisherImpl.java:181-190`, `NotificationRecipientRepository.findPermissionHolders` | Mọi nhân viên đang hoạt động giữ quyền đó, ở mọi tổ chức, đều nhận thông báo, đúng không? | |
| 3 | CRITICAL (eligibility, phê duyệt) | "Nhân viên FMC" được hiểu là nhân viên cùng tổ chức với người lập kỳ có `SETTLEMENT:READ` | Q27 ghi "[suy ra, chờ xác nhận]" | `SettlementNotifierImpl.java:209-215` | Định nghĩa này đúng chưa? Nếu người lập kỳ thuộc tổ chức khác FMC thì sao? | |
| 4 | CRITICAL (phê duyệt) | Khi một người ký cấp 2 chưa đủ (regulator ký trước), người duyệt cấp 2 còn lại không được báo gì (không nằm trong `relatedParties` nếu khác tổ chức) | T32 chỉ nói "không báo cần duyệt lần nữa"; B20 liệt kê "người duyệt bước kế tiếp" | `SettlementNotifierImpl.java:127-139,194-206` | Người cấp 2 còn lại có cần biết đồng nghiệp đã ký không, hay chỉ các bên đã liệt kê? | |
| 5 | CRITICAL (tiền) | `RIDE_CHARGED` bỏ qua chuyến có cước 0 (miễn phí Ring 1, `FREE_POOR`) | Q18 nói "chỉ khi tap-out chuyến trả bằng ví", không nói chuyến cước 0; `PLAN.md:197` ghi "để anh xác nhận" | `TapServiceImpl.notifyRideCharged` (`fareAmountVnd <= 0` thì return) | Chuyến miễn phí có cần thông báo "đi miễn phí" không? | |
| 6 | CRITICAL (tiền, phê duyệt) | Tài khoản bị khóa hoặc vô hiệu vẫn có thể được hỏi duyệt hoặc nhận sao kê, vì hai truy vấn không lọc trạng thái tài khoản | B15 chỉ nói vai trò và loại tổ chức; Q22 nói "tài khoản hoạt động" cho hồ sơ | `NotificationRecipientRepository.findCandidates`, `findCandidatesInOrganizations` (không join `UserAccount`), khác `findPermissionHolders` có `a.status = :status` | Người duyệt kỳ và kế toán nhà vận hành phải là tài khoản ACTIVE, đúng không? | |

## Phát hiện

Mã: sửa ở mã production. Tài liệu: sửa ở docs.

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận | Mã | `SettlementNotifierImpl.java:87,94-97,116-122,200-201` | B20, B21, UP-CLR-13 | Kỳ có sao kê của nhà vận hành A, B, C. Kế toán A nhận `SETTLEMENT_SUBMITTED` và `SETTLEMENT_APPROVED` nêu "Tổng doanh thu X, thực chi Y" của cả ba tổ chức, dù chỉ được xác nhận sao kê của A | Chờ trả lời câu 1; nếu chỉ số của mình, gửi riêng cho kế toán bản chỉ có số sao kê của tổ chức đó |
| F2 | Major | Nghi ngờ | Mã | `NotificationPublisherImpl.java:210-214`, `RedisNotificationSignal.send`, `application.properties` (khối Redis không đặt timeout) | Q13 (2): Redis chết thì server vẫn chạy | Redis dừng. Mỗi commit của tap-out hoặc nạp ví gọi `convertAndSend` trong `afterCommit` trên luồng của request; không có `spring.data.redis.timeout` hay `connect-timeout` nên Lettuce dùng mặc định dài, phản hồi nghiệp vụ có thể chậm theo số người nhận. T16 dùng Redis giả nên không bắt được | Đặt timeout ngắn qua env, hoặc gửi tín hiệu ở luồng riêng; thêm test với Redis chặn |
| F3 | Minor | Nghi ngờ | Mã | `NotificationPublisherImpl.java:79,111-125`; điểm gắn dùng `Map.of` (`SettlementNotifierImpl.java:117-122`; `OperatorStatementServiceImpl` đoạn `disputeStatement`, `"reason", statement.getConfirmComment()`) | Q11 (2): nghiệp vụ vẫn chạy khi mẫu lỗi | Giá trị null trong `Map.of` (lý do, tên người ký) hoặc lỗi ghi DB (cột `Title` varchar(200) ở `V37__notification.sql:26`) ném ra ngoài, đánh dấu giao dịch rollback-only: duyệt kỳ hoặc tap-out bị hủy vì thông báo. Trong `rejectDueToDataChanged` (`REQUIRES_NEW`) còn làm mất chính lần tự từ chối. SPECS §6 đã ghi rủi ro này nhưng chưa có biện pháp | Bọc lệnh gửi ở điểm gắn bằng try/catch ghi `tblSystemLog` (hoặc `Optional`/null-safe), cắt tiêu đề theo 200 ký tự |
| F4 | Minor | Xác nhận | Mã | `NotificationPublisherImpl.java:63-66`, `NotificationPreferenceServiceImpl`, `NotificationDispatchServiceImpl.java:45-46`, `NotificationRepository` (truy vấn con trên `Passenger`) | B12; `unipass-spring-boot` (không đọc repository của feature khác) | Module thông báo (Kiên) đọc `PassengerRepository`, entity `Passenger` (Bảo) và `UserAccountRepository` trực tiếp, không qua interface service | Đưa tra cứu hành khách thành một interface service hiện có hoặc mới và ghi vào `03-giao-dien-module.md` (file đó chưa nhắc thông báo) |
| F5 | Minor | Xác nhận | Mã | `NotificationRecipientRepository.findCandidates`, `findCandidatesInOrganizations`; dùng ở `NotificationRecipientResolverImpl.java:63,102` | B15, Q22 | Nhân viên đã bị khóa vẫn giữ vai trò `OPERATOR_ACCOUNTANT` hoặc vai trò duyệt vẫn được hỏi duyệt và nhận sao kê; `findPermissionHolders` thì có lọc | Thêm điều kiện trạng thái tài khoản (sau câu 6) |
| F6 | Minor | Nghi ngờ | Mã | `NotificationDispatchServiceImpl.java:54-65,86` | Q12 | `dispatchDue` giữ khóa dòng và một kết nối DB suốt lúc gọi SMTP (tối đa 50 thư). Với pool nhỏ, SMTP chậm làm kẹt kết nối; nếu commit lỗi sau khi thư đã đi thì thư gửi lại lần quét sau | Cân nhắc đánh dấu dòng đang xử lý rồi gửi ngoài giao dịch; hoặc ghi nhận rủi ro thư trùng |
| F7 | Minor | Nghi ngờ | Mã | `V37__notification.sql:71-72` ("Các sao kê của kỳ chuyển sang trạng thái chốt"); `IdentityReviewServiceImpl` (nextStep "Bạn đã có thể nộp hồ sơ ưu đãi") | B21; CLAUDE.md "Facts need a source" | Hai câu hành vi trong nội dung thông báo không thấy nguồn: `srs-08-bu-tru.md:36,147` nói không có trạng thái chốt, `APPROVED` khóa số; chưa thấy tài liệu nói định danh được duyệt mới nộp được ưu đãi | Dẫn nguồn hoặc bỏ/đổi lời (sửa V37 vì chưa merge) |
| F8 | Minor | Xác nhận | Tài liệu | `TEST.md:75-80` | unipass-review: ô Result trống | Bảng "Unit-test run" trống; U1 đến U15 không có cột Result nên không truy được kết quả từng unit behavior | Điền qua `scripts/test-report.mjs`; thêm cột Result cho U1 đến U15 |
| F9 | Minor | Xác nhận | Tài liệu | `SPECS.md:109-130`; `PLAN.md:46,168-170`; `TEST.md:15` | Truy vết | SPECS §6 còn "CHƯA CHẠY TEST" và cột Bước 4 trống. PLAN ghi `V35__notification.sql` (thực tế `V37`) và tên docs `uni-80-*` (key đúng UNI-81). T5 dẫn thêm `NotificationProfileScenarioTest#T3` (hồ sơ ưu đãi), không chứng minh T5; T7 dẫn "UNI-100 T1" | Cập nhật ở bước docs |
| F10 | Nit | Xác nhận | Mã | `StreamHub`: `NotificationStreamHub.java` nằm ở package `controller`, giữ trạng thái luồng và `@Scheduled` | `unipass-spring-boot` (controller chỉ HTTP) | Hub là hạ tầng chứ không có quy tắc nghiệp vụ; PLAN §13 đã ghi lý do tách khỏi `service.impl` | Giữ nguyên nếu team chấp nhận, hoặc chuyển sang package `config` |
| F11 | Nit | Xác nhận | Mã | `docker-compose.yml` (khối `redis`), `application.properties` | `unipass-backend`: secret rỗng thì startup lỗi | `REDIS_PASSWORD` rỗng vẫn khởi động Redis và kết nối không xác thực; mật khẩu hiện trong tham số tiến trình của container | Thêm kiểm tra không rỗng khi khởi động (theo rule) |

## Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Không có test kiểm tín hiệu Redis chỉ gửi sau commit (không gửi khi rollback) | B7, Q13 | Một test với `NotificationSignal` giả, đếm lần gọi sau rollback và sau commit | S | Vừa |
| P2 | Không có test cho người nhận bị khóa, kế toán không thấy tổng kỳ | B15, B20 | Thêm ca T sau khi trả lời câu 1 và 6 | S | Vừa |
| P3 | Hết hạn nạp ví chỉ báo khi có người hỏi trạng thái | Q30 | Ghi rõ là "designed, not built" trong overview; tác vụ quét nền nếu còn thời gian | M | Nếu còn thời gian |
| P4 | Tên sản phẩm vé trong thông báo là mã (`ProductCode`) | Q29 | Hỏi có nên thêm cột tên hiển thị không (không tự đổi schema) | S | Sau 20/11 |
| P5 | Docs còn mâu thuẫn phạm vi | Q1 A | Cập nhật `00-danh-gia-va-pham-vi.md`, `srs-09-khieu-nai.md`, `man-hinh-ky-duyet-sao-ke.md`, `01-tong-quan.md`, `03-giao-dien-module.md`, nhật ký thiết kế của 09 ở bước docs (theo PLAN §7) | M | Vừa |

## Cập nhật docs

Bước docs, 2026-11-12 (`auto-review-docs`). Không sửa mã production, test hay giá trị kỳ vọng. Các phát hiện loại `Mã` chưa được sửa ở mã, nên docs không mô tả hành vi sai là đúng: overview ghi chúng là "chưa chốt" hoặc "còn mở" và trạng thái dán là `Chưa khớp spec`.

| Phát hiện | Việc đã làm, file đã đổi hoặc lý do không đổi |
|---|---|
| F1 | Chưa sửa mã, chờ câu 1. Docs không đổi quy tắc; ghi là điểm còn mở ở `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-81-thong-bao.md` §2.2.2, `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-81-thong-bao.md` §3.3.5 và `SPECS.md` §6, §6.1 |
| F2 | Chưa sửa mã. Ghi ở overview chương 3 §3.3.5 và SPECS §6 (T16 dùng Redis giả, chưa chạy Redis thật) |
| F3 | Chưa sửa mã. Ghi ở overview chương 3 §3.3.5 và SPECS §6 (dòng Logic) |
| F4 | Chưa sửa mã. Ghi ở overview chương 2 §2.5.2. Đã thêm giao diện `NotificationPublisher`, `SettlementNotifier` vào `docs/specs/architecture/03-giao-dien-module.md` bảng 2 (đề xuất của F4 về ghi file đó) |
| F5 | Chưa sửa mã, chờ câu 6. Ghi ở overview chương 2 §2.2.2, chương 3 §3.3.5, SPECS §6.1 |
| F6 | Chưa sửa mã. Ghi ở overview chương 2 §2.4.2 và chương 3 §3.3.5 |
| F7 | Chưa sửa mã (sửa `V37` là việc của code). Hai câu chưa có nguồn không được chép vào overview; ghi ở chương 3 §3.3.5 |
| F8 | `TEST.md`: thêm cột Result và Bằng chứng cho U1 đến U15 (tất cả `Đạt`, từ `server/target/surefire-reports`, `NotificationUnitTest` 19 test), điền bảng "Unit-test run" (54 test server, 24 Vitest do người giao việc báo, chưa đối chiếu `vitest.json`) |
| F9 | `TEST.md`: gỡ phần bằng chứng gắn nhầm khỏi T1 (test T7 của chuyến đi) và T5 (test T3 của hồ sơ ưu đãi); nguyên nhân là tên test chứa "UNI-100 T1" và "UNI-102 T5", chạy lại `scripts/test-report.mjs --write` sẽ gắn nhầm lại cho tới khi mã test đổi tên. `SPECS.md` §6: cột Bước 4 theo Result của `TEST.md`, kết luận `CHƯA KẾT LUẬN KHỚP SPEC`, thêm §6.1 liệt kê 6 câu CRITICAL còn MỞ. `PLAN.md`: `V35` thành `V37`, `uni-80-*` thành `uni-81-*` |
| F10 | Chưa sửa mã. Overview chương 3 §3.1.2 ghi lý do `NotificationStreamHub` nằm ở `controller` |
| F11 | Chưa sửa mã. Không có thay đổi docs (rule về secret rỗng không nằm trong docs overview) |
| P5 (đề xuất) | Cập nhật: `docs/database/09-dispute-notification-report.md` §7 (bốn điểm lệch thiết kế và hai điểm tài liệu chưa nhất quán), `docs/database/00-danh-gia-va-pham-vi.md` (hàng P1), `docs/specs/shared/srs-09-khieu-nai.md` UP-DSP-01, `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md`, `docs/specs/architecture/01-tong-quan.md`, `docs/specs/architecture/03-giao-dien-module.md`, `docs/agent/orchestrator.md` bảng Approved (Redis, Spring Data Redis, `redis:8.8.3-alpine`) |
| P1, P2, P3, P4 | Không đổi docs: P1 và P2 là test chưa viết; P3 ghi "designed, not built" ở overview chương 1 §1.2; P4 chờ người trả lời |
| Overview và API | Tạo ba trang `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/kien/uni-81-thong-bao.md` và thêm một hàng vào `docs/overview/00-muc-luc.md` (trạng thái `Chưa khớp spec`). `node scripts/export-openapi.mjs` chạy được (5 file ghi); `docs/api/chia-duyet.md` và `openapi.json` đổi, mô tả endpoint còn nhắc "UNI-80" vì chú thích nằm trong mã production. Chưa stage |

Điểm cần người xác nhận thêm (docs không tự chọn): `09-dispute-notification-report.md` §6 mục 6 (không nhúng số CCCD) so với thông báo định danh nêu CCCD che bốn số cuối; §6 mục 3 (người nhận là `SETTLEMENT:APPROVE`) so với việc chọn theo `tblApprovalPolicy`.
