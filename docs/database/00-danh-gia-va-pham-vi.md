# Đánh giá thiết kế so với văn bản và quy trình đang chạy

Ngày đối chiếu: 07/10/2026. Hạn đồ án: **20/11/2026** (~6,5 tuần).

## 1. Kết luận

Công thức giá và phân bổ DTi **đúng** với QĐ 3316/QĐ-UBND ngày 27/06/2025, đã đính chính bởi QĐ 3553/QĐ-UBND ngày 30/06/2025. Diễn giải và bảng giá nằm ở [can-cu-qd-3316.md](can-cu-qd-3316.md). Mô hình tài khoản – thẻ – sổ cái **đúng hướng** ABT.

Thiết kế **chưa chuẩn vận hành** ở ba điểm so với quy trình Trung tâm QL&ĐH GT Hà Nội đang áp dụng từ 01/07/2026 (cổng [vedientuonline.com.vn](https://vedientuonline.com.vn/), tường thuật trên [Báo Lao Động](https://laodong.vn/xa-hoi/cach-doi-sang-the-dien-tu-khi-ve-thang-giay-xe-buyt-het-hieu-luc-tu-17-1724136.ldo) và [VTV](https://www.vietnam.vn/ha-noi-trien-khai-dong-loat-the-ve-giao-thong-dien-tu-tren-xe-buyt-tro-gia)):

| Điểm | Thiết kế trước khi sửa | Quy trình nhà nước | Đã sửa ở |
|---|---|---|---|
| Cước vé lượt xe buýt điện tử | Trừ tiền một lần lúc xuống xe | Lên xe: tạm giữ cước **đến cuối tuyến**. Xuống xe: hoàn phần thừa. Quên xuống: giữ nguyên số đã tạm giữ | `05`, `07` (`FARE_HOLD` / `FARE_RELEASE`, `HeldAmountVnd`) |
| Số thẻ đang dùng | Nhiều QR/NFC cùng lúc trên một ví | **Một tài khoản định danh; tại một thời điểm chỉ một** thẻ ảo hoặc thẻ vật lý | `05` unique partial |
| Đăng ký thẻ cứng không cần app | Không có hồ sơ | Web: CCCD, SĐT, 3 ảnh, đối tượng, địa chỉ, mua vé, thanh toán; giao 3–5 ngày làm việc hoặc nhận tại 1 Kim Mã | `06` `tblPhysicalCardRequest` |

Ba điểm nữa cần có trong dữ liệu, không phải sai công thức:

- **UNI-99 (09/12/2026):** bốn bảng `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine`, `tblRing1SubsidyCalc`, `tblRing1SubsidyLine` vào P0, để tính doanh thu trợ giá của người miễn vé (chi tiết `08-revenue-clearing.md` §9).
- Miễn cước xe buýt khi **điểm lên nằm trong Vành đai 1**, 01/07/2026–30/06/2027 (không gồm xe buýt du lịch). `tblStop.ZoneCode`. Căn cứ: NQ 68/2026/NQ-HĐND Điều 8 khoản 1 (15/06/2026). Điều 8 viết "hành trình di chuyển trong phạm vi khu vực Vành đai 1". Đã chốt 16/11/2026 (UNI-90 R1 b): miễn chỉ khi **cả điểm lên và điểm xuống** trong Vành đai 1 (9 phường, NQ 57/2025 Điều 3 khoản 6).
- Thêm đối tượng **hộ nghèo** (`FREE_POOR`). Người ≥ 60 tuổi dùng CCCD hoặc thẻ ảo — ngưỡng là **từ 60**, không phải “trên 60”.
- QR thẻ ảo **đổi mỗi 30 giây**.

Bộ ~91 bảng **đúng để bảo vệ đồ án trên giấy**. Hạn nộp là **20/11/2026**. Phần 3 vẫn là phạm vi code (~39 bảng P0). Hai ngày 07–08/10 khóa bộ não agent (5 bước, không code sản phẩm). Tuần 14–20/11 dành cho test bù trừ, số liệu demo và slide — lịch cũ đến 12/11 không còn chỗ cho việc này. Mỗi công thức giá, tạm giữ và DTi chỉ code ở **một** backend. Next.js chỉ là màn hình. Nếu câu trả lời QA trễ, cắt buffer tuần cuối, không thêm bảng.

## 2. Những gì đã khớp, giữ nguyên

- Vé lượt = giá mở cửa + cự ly × giá/km. Bus 3.000 + 450; metro 8.000 + 850.
- Tiền mặt: cự ly đến cuối tuyến, làm tròn lên nghìn. Nhân viên bấm “Vé lượt”, in vé, không tap-out.
- Vé thời gian: tap-in chỉ kiểm tra hạn; tap-out để thống kê và chia DTi, không trừ ví.
- DTi, doanh thu vé miễn phí, ΔG — domain `04` và `08`.
- Duyệt bù trừ hai cấp: Trung tâm QL&ĐH và Sở Giao thông Vận tải. Kỳ có trợ giá thì Sở Tài chính cùng duyệt cấp 2 (Q93, 30/10/2026).
- AI không ghi số tiền.

## 3. Phạm vi code đến 20/11

Chỉ code các bảng **P0**. Bảng còn lại giữ trong tài liệu (để hội đồng thấy thiết kế đầy đủ) nhưng **không migration** trong đợt này.

| Nhóm | Bảng P0 (code) | Để trên giấy |
|---|---|---|
| Đăng nhập | `tblUserAccount`, `tblStaff`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblUserRole`, `tblMfaFactor` (thêm 17/10/2026 theo Q23; từ 22/10/2026 giữ mã OTP đăng ký, đăng nhập nhân viên, quên mật khẩu, Q54), `tblUserSession` và `tblUserSession_ATTRIBUTES` (phiên máy chủ của Spring Session JDBC, thêm 22–23/10/2026 theo UNI-11, Q55, Q60) | Ép MFA riêng cho từng thao tác nhạy cảm, service client, role conflict và vai trò theo loại tổ chức `tblRoleOrganizationType` (kiểm bằng if trong service, Q56) |
| Mạng | `tblOrganization`, `tblTransportMode` (thêm 27/10/2026 theo UNI-23, Q3: khóa ngoại `ModeId` của `tblFareRule`), `tblRoute`, `tblRouteOperator` (thêm 30/10/2026 theo UNI-58 Q1 a: snapshot nhà vận hành lên chuyến), `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice`, `tblTimetableNotice`, `tblRouteServiceWindow` (từ 11/11/2026 thêm bốn tọa độ hiển thị hai đầu bến, không phải điểm dừng cước), `tblTerminalDeparture` (thêm 11/11/2026 theo yêu cầu hotfix: giờ xuất bến hai đầu, chỉ hiển thị và gợi ý chuyến, không tính cước, không khóa ngoại `tblRoute`), `tblPublishedRouteStop` (thêm 11/11/2026: điểm dừng từng chiều để vẽ bản đồ, không phải điểm dừng cước, không khóa ngoại `tblStop`), `tblMetroLineSnapshot`, `tblMetroStationSnapshot`, `tblMetroStationDeparture` (thêm 11/11/2026 theo yêu cầu hotfix: giờ tàu tại ga từ metrohanoi.vn, chỉ hiển thị và gợi ý chuyến, không tính cước, không thay cự ly `tblRouteVariantStop`) | Ngân hàng, xe, ca chạy, chứng chỉ thiết bị |
| Hành khách | `tblPassenger`, `tblPassengerIdentity`, `tblEntitlementType`, `tblPassengerEntitlement`, `tblEntitlementEvidence` (P0 từ 05/11/2026 theo UNI-102 Q3 b: lịch sử minh chứng duyệt), `tblPassengerConsent` (P0 từ 04/12/2026 theo UNI-97 Q82: bằng chứng đồng ý chính sách, chỉ mã `PRIVACY`) | Người giám hộ, các mã consent khác ngoài `PRIVACY`, rút lại đồng ý |
| Giá | `tblLegalDocument` (thêm 27/10/2026 theo UNI-23, Q1: căn cứ pháp lý của dòng giá), `tblFareRule`, `tblTicketProduct`, `tblTicketPrice` | Ma trận ga, snapshot chiều dài mạng, mô phỏng ΔG |
| Ví | `tblTransitAccount`, `tblAccountBalance`, `tblFareMedium`, `tblLedgerEntry` | Lịch sử gắn thẻ |
| Bán vé | `tblTicketOrder`, `tblTicketOrderLine`, `tblPassengerTicket`, `tblPayment`, `tblPhysicalCardRequest` | Ca bán (tiền mặt demo ghi `CollectedByOrganizationId` trên payment) |
| Đi xe | `tblTapEvent`, `tblRide`, `tblTapAttempt` (thêm 13/11/2026 theo UNI-89 R5 b: ghi lượt quẹt bị từ chối, không đụng `tblTapEvent`) | Raw event, adjustment, blacklist, khóa ngày (demo không có dữ liệu muộn) |
| Bù trừ | `tblPassAllocation`, `tblPassAllocationLine`, `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval`, `tblApprovalPolicy` (thêm 30/10/2026 theo UNI-55, Q100), `tblStatementEvidence` (thêm 30/10/2026 theo UNI-55, Q94) | Vé miễn phí tháng, quỹ không đi, lịch, khấu trừ, payout ngân hàng, tiền mặt thu hộ (Q11), kỳ điều chỉnh (Q88) |
| AI | `tblTicketRecommendation`, `tblFraudAlert`, `tblAiModelRegistry`, và từ 02/12/2026 (UNI-97) thêm ba bảng `tblFraudAlertRide`, `tblAiFeatureSnapshot`, `tblAiLabel` (xem `10-ai.md` Nhật ký thay đổi thiết kế) (`tblAiModelRegistry` thêm 02/11/2026 theo UNI-37 — chỉ một dòng cho model xác suất chấp nhận gợi ý, không FK tiền). UNI-91 (23/11/2026) không thêm bảng: mô hình xếp hạng hành trình lưu dạng tệp ở dịch vụ AI, thêm hai quyền `AI:READ` và `AI:MANAGE` (`V51`) | Forecast, what-if, RAG |
| Nền | `tblIdempotencyKey` | Audit hash-chain, outbox, job (dùng log ứng dụng) |
| Thông báo (**P1**, thêm 12/11/2026 theo UNI-81, Q1 A) | `tblNotificationTemplate`, `tblNotification`, `tblNotificationPreference` (domain 09, kênh `IN_APP` và `EMAIL`; bốn lệch thiết kế ghi ở `09-dispute-notification-report.md` §7) | Khiếu nại và báo cáo của domain 09; kênh `PUSH`, `SMS`, `WEBHOOK`; `tblOutboxMessage` (hàng đợi gửi dùng chính `tblNotification`, UNI-81 Q3 A) |

**46 bảng** theo bảng trên (thêm `tblMfaFactor` ngày 17/10/2026; thêm hai bảng phiên của Spring Session JDBC ngày 23/10/2026 theo UNI-11; thêm `tblLegalDocument` và `tblTransportMode` ngày 27/10/2026 theo UNI-23; thêm `tblApprovalPolicy` và `tblStatementEvidence` ngày 30/10/2026 theo UNI-55). Không tính `tblSystemLog` (log ứng dụng, migration V14). Sản phẩm vé của bài toán chỉ là vé ngày, vé tuần và vé tháng đa phương thức liên thông: một vé dùng chung buýt và metro, không giới hạn số tuyến. Không bán vé lượt, vé một phương thức, vé dài hạn hay vé tập thể. Demo: đăng ký → mua một trong ba vé đó → quẹt lên/xuống → chia DTi → duyệt 2 cấp → gợi ý vé + 1 rule gian lận.
**P1** là mức do UNI-81 đưa vào ngày 12/11/2026: bảng được code như P0 nhưng không nằm trong con số bên dưới và không nằm trong ba test bắt buộc. Con số **48 bảng** chỉ tính P0.

**48 bảng** theo bảng trên (thêm `tblTapAttempt` ngày 13/11/2026 theo UNI-89 R5 b; thêm `tblMfaFactor` ngày 17/10/2026; thêm hai bảng phiên của Spring Session JDBC ngày 23/10/2026 theo UNI-11; thêm `tblLegalDocument` và `tblTransportMode` ngày 27/10/2026 theo UNI-23; thêm `tblApprovalPolicy` và `tblStatementEvidence` ngày 30/10/2026 theo UNI-55; thêm `tblAiModelRegistry` ngày 02/11/2026 theo UNI-37, ADR-0003 phần "Sửa đổi" — một service FastAPI riêng chỉ cho model gợi ý, không đụng công thức tiền). Không tính `tblSystemLog` (log ứng dụng, migration V14). Sản phẩm vé của bài toán chỉ là vé ngày, vé tuần và vé tháng đa phương thức liên thông: một vé dùng chung buýt và metro, không giới hạn số tuyến. Không bán vé lượt, vé một phương thức, vé dài hạn hay vé tập thể. Demo: đăng ký → mua một trong ba vé đó → quẹt lên/xuống → chia DTi → duyệt 2 cấp → gợi ý vé + 1 rule gian lận.

## 4. Lịch (07/10 → 20/11)

Lịch này giả định người trả lời câu hỏi QA trong ngày. Agent không rút ngắn thời gian chờ đó.

| Tuần | Việc | Xong khi |
|---|---|---|
| 07–08/10 | Khóa agent: 5 bước, convention Next.js / FastAPI / Spring Boot, clean code. Không tạo app rỗng | Một task Jira đi hết vòng mà không tự điền chỗ tài liệu bỏ trống |
| 09–15/10 | Migration P0 + seed ba vé đa phương thức (ngày, tuần, tháng) + 1 tuyến bus, 1 tuyến metro, 8–12 điểm dừng có `ZoneCode` | Test đơn vị: 8.595đ và bus 1 km tiền mặt = 4.000đ |
| 16–22/10 | API ví, đơn vé, thẻ vật lý, kích hoạt vé tháng đa phương thức lần quẹt đầu | Mua vé tháng ưu tiên đúng 250.000 đồng |
| 23–29/10 | Tap-in hold, tap-out release, quên xuống, vé thời gian không trừ tiền, miễn Vành đai 1 | Một kịch bản A đi metro + BRT trong file nghiệp vụ ra đúng 216.585 / 83.415 |
| 30/10–06/11 | Job phân bổ + settlement + 2 API duyệt | Tổng dòng = giá vé; maker không tự duyệt |
| 07–13/11 | Web tối thiểu + AI gợi ý vé (so sánh giá các gói trên lịch sử ride) + rule hai lần quẹt không thể di chuyển kịp | Demo được trước hội đồng |
| 14–20/11 | Test lại bù trừ, số liệu demo cố định, slide, không thêm bảng | Chỉ sửa lỗi chặn demo |

Không làm trong đợt này: EMV, PostGIS, partition, payout Kho bạc, LLM viết báo cáo, forecast, và không code trùng một công thức ở cả FastAPI lẫn Spring Boot. Nêu trong slide là “đã thiết kế, ngoài phạm vi hiện thực”.

## 5. Ba test bắt buộc trước khi nộp

1. Ga 1 → ga 2 tuyến 2A = 8.595; ga 1 → ga 12 = 18.625.
2. Bus điện tử 6 km: hold = cước đến cuối tuyến giả lập; release = hold − (3.000 + 450×6). Quên xuống thì release = 0.
3. Vé 300.000đ, metro 651.200 và bus 250.800 trọng số → 216.585 + 83.415 = 300.000.
