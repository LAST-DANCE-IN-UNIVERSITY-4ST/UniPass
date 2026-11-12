Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (thông báo gắn vào cả ba module, SPECS B16)
Người phụ trách: Kiên
Mã Jira: UNI-81
Nguồn tham chiếu: `.vibe/UNI-81/SPECS.md`, `.vibe/UNI-81/PLAN.md`, `docs/database/09-dispute-notification-report.md` §4.4 đến §4.6 và §7, `docs/database/08-revenue-clearing.md` §4.11, §4.12, `docs/database/11-system-audit.md`, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-13, 14, 22, 26, 27, 28, 30, 32, 33

> Lưu ý cho người dán: chưa kết luận `KHỚP SPEC` (xem chương 3 mục 3.3.5 về các điểm còn mở). Các dòng ghi "chưa chốt" phụ thuộc câu hỏi CRITICAL của `REVIEW.md` chưa có đáp án.

# Chương 2 — Phân tích và thiết kế hệ thống thông báo

## 2.1. Yêu cầu chức năng

| Ca sử dụng | Tác nhân | Yêu cầu nghiệp vụ |
|---|---|---|
| Nhận thông báo từ sự kiện nghiệp vụ | Hành khách, nhân viên | B14, B15, B18, B19, Q5, Q22 đến Q28, Q30: 20 mã thông báo, người nhận là chủ nghiệp vụ của sự kiện. |
| Xem hộp thư | Mọi tài khoản đã đăng nhập | Q15: danh sách của chính mình (phân trang, lọc chưa đọc), đếm chưa đọc, đánh dấu đã đọc một hoặc tất cả. Thông báo của người khác trả 404. |
| Xem chi tiết một thông báo | Mọi tài khoản | Q21: hộp thoại tiêu đề, nội dung đầy đủ, giờ nhận, giờ đọc, trạng thái; mở ra thì đánh dấu đã đọc. |
| Đặt kênh và giờ yên tĩnh | Hành khách | Q10, 09 §4.6: bật hoặc tắt `EMAIL`, giờ yên tĩnh bắt đầu và kết thúc (cùng có hoặc cùng không). Nhân viên không có trang này (403). |
| Nhận tín hiệu tức thời | Mọi tài khoản | Q14: luồng SSE bằng cookie phiên; Q13: Redis chết thì polling 30 giây. |
| Gửi email | Hệ thống | Q8 A, Q12: gửi tới email đăng nhập của chủ tài khoản, thử lại tối đa 3 lần. |
| Dọn thông báo cũ | Hệ thống | B10, Q4 B: xóa dòng quá 90 ngày. |

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ

| Quy tắc | Nguồn tham chiếu |
|---|---|
| Thông báo được ghi trong cùng giao dịch của nghiệp vụ gọi. Giao dịch hủy thì không có dòng nào | B7, Q3 A, T1 |
| Tín hiệu Redis chỉ gửi sau khi giao dịch commit, chỉ mang id tài khoản người nhận, không mang nội dung. Redis lỗi thì chỉ ghi log, nghiệp vụ không lỗi | B7, Q13, T16 |
| `IN_APP` được coi là `SENT` ngay khi ghi. `EMAIL` bắt đầu ở `PENDING` với `ScheduledAt` | Q12, Q17 |
| Chưa có dòng lựa chọn: bật cả hai kênh. `EMAIL` tắt thì không tạo dòng `EMAIL`. `IN_APP` không tắt được (422 `NOTIFICATION_CHANNEL_NOT_CONFIGURABLE`) | Q10, U5, T10, T11 |
| Giờ yên tĩnh chỉ giữ `EMAIL` tới hết giờ (đặt `ScheduledAt`), `IN_APP` hiện ngay. Khoảng qua nửa đêm tính đúng (22:00 đến 06:00 lúc 23:00 thì 06:00 hôm sau). Múi giờ lấy từ cấu hình (khớp `DEFAULT_TZ` của 11) | Q10, 09 §4.6, U3, U4, T10 |
| Gửi lỗi: sau lần 1 chờ 1 phút (`AttemptCount` 1), sau lần 2 chờ 5 phút (`AttemptCount` 2), lần 3 thì `FAILED` kèm `ErrorMessage` | Q12, U6, T13 |
| Mẫu thiếu biến thì không tạo thông báo, ghi `tblSystemLog` mức WARN, nghiệp vụ gọi vẫn thành công | Q11 (2), U2, T17 |
| Tiền trong nội dung viết dạng `8.595đ`, tính bằng `long`, từ chối số âm; khoảng cách viết `6,4 km` bằng số nguyên mét; CCCD che chỉ còn bốn số cuối; giờ theo múi Việt Nam | Q11 (3), Q29, U1, U11 đến U13 |
| `RIDE_CHARGED` chỉ khi tap-out của chuyến trả bằng ví, số tiền là cước đã ghi trên chuyến, không tính lại. Vé kỳ hạn, tiền mặt, chuyến không tap-out: không báo. Chuyến cước 0 hiện **không báo** (chưa chốt: câu CRITICAL 5) | Q18, T7, T8 |
| `TICKET_ACTIVATED` chỉ ở lần tap hợp lệ đầu tiên của vé kỳ hạn `ISSUED`. Mua xong dùng `TICKET_PURCHASED` | Q20 A, Q30, T6, T35 |
| `SETTLEMENT_PENDING_APPROVAL`: người có vai trò và loại tổ chức của dòng `tblApprovalPolicy` của bước, trừ người lập kỳ, trừ người đã ký phiên bản này | B15, 08 §4.12 mục 1 và 2, U7, U14, T4, T32 |
| Mọi bước của kỳ bù trừ (tính, tính lại, trình duyệt, mỗi lần ký, từ chối kể cả tự động, nhà vận hành xác nhận hoặc từ chối sao kê) đều báo các bên liên quan; không báo hai lần, không báo người vừa thao tác | B20, Q24 đến Q28, T27 đến T34 |
| Tự từ chối vì dữ liệu đầu vào đổi (`REQUIRES_NEW`): thông báo vẫn commit dù yêu cầu trả 409 | Q25, UP-CLR-26, T29 |
| Hộp thư chỉ của chủ tài khoản. Không lộ `ProviderMsgId`, `ErrorMessage` ra response | Q15, U9, T12 |
| Giữ 90 ngày. Mốc xóa là ngày hôm nay trừ 90 ngày | B10, U8, T15 |

### 2.2.2. Điểm còn mở (chưa chốt, không viết thành quy tắc)

Các điểm dưới đây có trong mã nhưng chưa có đáp án của người dùng. Tài liệu không chọn thay. Nguồn: `.vibe/UNI-81/REVIEW.md` "Câu hỏi cho người" và mục 6.1 của `SPECS.md`.

| # | Điểm | Hiện trạng trong mã |
|---|---|---|
| 1 | Kế toán nhà vận hành thấy tổng doanh thu và thực chi cả kỳ (cả tổ chức khác) | `SETTLEMENT_SUBMITTED` và `SETTLEMENT_APPROVED` gửi tổng kỳ cho kế toán (REVIEW F1, Major) |
| 2 | Người nhận `IDENTITY_SUBMITTED`, `ENTITLEMENT_SUBMITTED` | Mọi nhân viên hoạt động giữ quyền `IDENTITY:REVIEW` hoặc `ENTITLEMENT:REVIEW`, không lọc theo tổ chức (Q22 là "suy ra") |
| 3 | "Nhân viên FMC" | Nhân viên cùng tổ chức với người lập kỳ và có `SETTLEMENT:READ` (Q27 là "suy ra") |
| 4 | Người duyệt cấp 2 còn lại khi một người cấp 2 đã ký | Không được báo nếu khác tổ chức với các bên liên quan |
| 5 | Chuyến cước 0 | Không báo |
| 6 | Trạng thái tài khoản của người duyệt và kế toán | Hai truy vấn ứng viên không lọc trạng thái tài khoản (REVIEW F5) |

Thêm một điểm tài liệu chưa nhất quán: `09-dispute-notification-report.md` §6 mục 6 nói không nhúng số CCCD trong nội dung thông báo, còn thông báo định danh nêu CCCD che bốn số cuối theo yêu cầu "chi tiết" của Q29. Cần người xác nhận mức che chấp nhận được.

### 2.2.3. Máy trạng thái của một thông báo

```mermaid
stateDiagram-v2
    [*] --> SENT : IN_APP được ghi
    [*] --> PENDING : EMAIL được ghi (ScheduledAt, có thể lùi tới hết giờ yên tĩnh)
    PENDING --> SENT : Gửi thư được (SentAt)
    PENDING --> PENDING : Gửi lỗi lần 1 hoặc 2 (AttemptCount tăng, ScheduledAt lùi 1 phút rồi 5 phút)
    PENDING --> FAILED : Gửi lỗi lần 3 (ErrorMessage)
    SENT --> READ : Người nhận đọc (ReadAt)
    FAILED --> [*]
    READ --> [*]
```

## 2.3. Phân tích tĩnh

```mermaid
erDiagram
    tblNotificationTemplate ||--o{ tblNotification : "tạo từ mẫu"
    tblPassenger ||--o{ tblNotification : "hành khách nhận"
    tblUserAccount ||--o{ tblNotification : "nhân viên nhận"
    tblPassenger ||--o{ tblNotificationPreference : "lựa chọn kênh"

    tblNotificationTemplate {
        int NotificationTemplateId PK
        varchar TemplateCode "UX cùng Channel"
        varchar Channel "IN_APP hoặc EMAIL"
        varchar TitleTemplate
        text BodyTemplate "placeholder {{var}}"
        boolean IsActive
    }

    tblNotification {
        bigint NotificationId PK "bảng thường, không khóa ghép"
        date BusinessDate
        int NotificationTemplateId FK
        varchar Channel
        uuid PassengerId "NULL"
        uuid UserAccountId "NULL"
        varchar Title "đã render, tối đa 200"
        text Body
        jsonb Payload
        varchar Status "PENDING, SENT, FAILED, READ"
        timestamptz CreatedAt "thêm ở UNI-81"
        smallint AttemptCount "thêm ở UNI-81"
        timestamptz ScheduledAt
        timestamptz SentAt
        timestamptz ReadAt
    }

    tblNotificationPreference {
        uuid PassengerId PK
        varchar Channel PK
        boolean IsEnabled
        time QuietHoursStart
        time QuietHoursEnd
    }
```

Bốn điểm lệch so với 09 (khóa chính và phân vùng, `CreatedAt`, `AttemptCount`, ràng buộc duy nhất `(TemplateCode, Channel)`) và quyết định của người dùng ở từng điểm được ghi ở `docs/database/09-dispute-notification-report.md` §7 (Nhật ký thay đổi thiết kế). Không có bảng hay cột nào bị xóa. Kiểu dữ liệu `AttemptCount` lấy theo `V39__notification.sql`.

Chỉ mục: `(PassengerId, CreatedAt DESC)`, `(UserAccountId, Status)` với `Status <> 'READ'`, `(Status, ScheduledAt)` với `Status = 'PENDING'`, `(BusinessDate)`, `(NotificationTemplateId)`.

### 2.3.1. Mã thông báo

| Nhóm | Mã | Gắn ở | Kênh |
|---|---|---|---|
| Hành khách | `IDENTITY_RECEIVED`, `ENTITLEMENT_RECEIVED` | Nộp hồ sơ định danh, ưu đãi | App |
| Hành khách | `IDENTITY_REVIEWED`, `ENTITLEMENT_REVIEWED` | Duyệt hoặc từ chối hồ sơ | App, email |
| Hành khách | `WALLET_TOPUP` | Nạp ví thành công (trực tiếp và qua ZaloPay) | App |
| Hành khách | `WALLET_TOPUP_FAILED`, `TICKET_PURCHASED`, `TICKET_CANCELLED`, `TICKET_ACTIVATED` | Nạp ví thất bại hoặc hết hạn, mua, hủy, kích hoạt vé | App, email |
| Hành khách | `RIDE_CHARGED` | Tap-out chuyến trả bằng ví | App |
| Nhân viên | `IDENTITY_SUBMITTED`, `ENTITLEMENT_SUBMITTED` | Hành khách nộp hồ sơ | App, email |
| Nhân viên | `SETTLEMENT_STATEMENT_READY` | Tính và tính lại kỳ | App, email |
| Nhân viên | `SETTLEMENT_SUBMITTED`, `SETTLEMENT_STEP_APPROVED`, `SETTLEMENT_STATEMENT_CONFIRMED` | Trình duyệt, ký chưa đủ, xác nhận sao kê | App |
| Nhân viên | `SETTLEMENT_PENDING_APPROVAL`, `SETTLEMENT_APPROVED`, `SETTLEMENT_REJECTED`, `SETTLEMENT_STATEMENT_DISPUTED` | Cần duyệt, duyệt đủ, từ chối, nhà vận hành từ chối sao kê | App, email |

Nguồn: `.vibe/UNI-81/PLAN.md` §14.1. Mã `DISPUTE_UPDATED` của 09 không dùng vì khiếu nại để trên giấy (SPECS Q5).

## 2.4. Phân tích động

### 2.4.1. Ghi thông báo và đẩy tín hiệu

```mermaid
sequenceDiagram
    participant Biz as Service nghiệp vụ
    participant P as NotificationPublisherImpl
    participant R as NotificationRenderer
    participant DB as PostgreSQL
    participant Sig as RedisNotificationSignal
    participant Hub as NotificationStreamHub
    actor U as Trình duyệt (SSE)

    Biz->>P: publish(event) trong giao dịch nghiệp vụ
    P->>DB: đọc mẫu và lựa chọn kênh
    P->>R: render(mẫu, biến)
    alt Thiếu biến
        P->>DB: ghi tblSystemLog (WARN), không tạo dòng
    else Đủ biến
        P->>DB: INSERT tblNotification (IN_APP = SENT, EMAIL = PENDING)
    end
    Note over Biz,DB: Giao dịch commit hoặc rollback cùng nghiệp vụ
    P-->>Sig: afterCommit: send(userAccountId)
    Sig->>Hub: Redis pub/sub (chỉ id người nhận)
    Hub-->>U: sự kiện "notification" (SSE)
    U->>Biz: gọi lại danh sách và đếm chưa đọc
```

### 2.4.2. Gửi email và dọn dẹp

```mermaid
sequenceDiagram
    participant S as NotificationDispatchScheduler
    participant D as NotificationDispatchServiceImpl
    participant DB as PostgreSQL
    participant M as EmailNotificationSender

    S->>D: dispatchDue() mỗi chu kỳ
    D->>DB: nhận tối đa 50 dòng PENDING đến hạn (FOR UPDATE SKIP LOCKED)
    loop mỗi dòng
        D->>M: gửi tới LoginIdentifier của chủ tài khoản
        alt Gửi được
            D->>DB: Status = SENT, SentAt
        else Lỗi
            D->>D: NotificationRetryPolicy.next(AttemptCount)
            D->>DB: PENDING với ScheduledAt mới, hoặc FAILED sau lần 3
        end
    end
    S->>D: purge() mỗi ngày nghiệp vụ
    D->>DB: xóa dòng có BusinessDate trước (hôm nay trừ 90 ngày)
```

Ghi chú: `dispatchDue` giữ khóa dòng suốt lúc gọi SMTP. `REVIEW.md` F6 (Minor, nghi ngờ) ghi nhận rủi ro: pool kết nối nhỏ và SMTP chậm có thể kẹt kết nối, và nếu commit lỗi sau khi thư đã đi thì thư gửi lại ở lần quét sau. Chưa xử lý.

## 2.5. Thiết kế chi tiết thành phần phần mềm

### 2.5.1. Hàm thuần (`service.calculator`)

| Lớp | Việc | Spec |
|---|---|---|
| `NotificationRenderer` | Thay `{{var}}` bằng giá trị; ném `NOTIFICATION_TEMPLATE_VARIABLE_MISSING` khi thiếu; tiền là `long`, viết `8.595đ` | Q11 |
| `QuietHoursCalculator.scheduleAt` | Tính `ScheduledAt` theo giờ yên tĩnh và múi giờ cấu hình | Q10 (2) |
| `NotificationRetryPolicy.next` | Chờ 1 phút, 5 phút, rồi `FAILED` | Q12 |
| `NotificationChannelPolicy` | Quyết định kênh theo dòng lựa chọn (mặc định bật, `IN_APP` luôn có) | Q10 |
| `ApproverEligibility` | `select`, `selectEffective`, `selectAll`: chọn tài khoản đủ điều kiện, loại người lập, người đã ký, quyền hết hạn | 08 §4.12, UP-CLR-27, UP-IAM-09 |
| `NotificationFormats` | Cách viết ngày giờ, kỳ, km, CCCD che | Q29 |

### 2.5.2. Interface ở tầng service và điểm gắn

Các module khác chỉ gọi interface `NotificationPublisher` (và `SettlementNotifier` cho kỳ bù trừ), không chạm repository hay entity thông báo (SPECS B12, `docs/specs/architecture/03-giao-dien-module.md`). Điểm gắn:

| Service | Mã | Chủ module |
|---|---|---|
| `PassengerIdentityApplicationServiceImpl`, `IdentityReviewServiceImpl` | `IDENTITY_*` | Bảo |
| `PassengerEntitlementApplicationServiceImpl`, `EntitlementReviewServiceImpl` | `ENTITLEMENT_*` | Bảo |
| `TapServiceImpl.tapOut` | `RIDE_CHARGED` | Bảo |
| `WalletServiceImpl`, `TopUpPaymentServiceImpl` | `WALLET_TOPUP`, `WALLET_TOPUP_FAILED` | Tuấn Anh |
| `TicketOrderServiceImpl`, `TicketLifecycleServiceImpl` | `TICKET_*` | Tuấn Anh |
| `SettlementRunServiceImpl`, `SettlementRunRejectHelper`, `OperatorStatementServiceImpl` | `SETTLEMENT_*` | Kiên |

Module thông báo (Kiên) hiện đọc `PassengerRepository`, `UserAccountRepository` và entity `Passenger` của Bảo trực tiếp. `REVIEW.md` F4 (Minor) nói điều này trái quy tắc B12 và đề xuất đưa tra cứu hành khách thành interface service. Chưa sửa.

### 2.5.3. Giao diện lập trình

| Phương thức, đường dẫn | Ai gọi | Ghi chú |
|---|---|---|
| `GET /notifications` | Mọi tài khoản | Phân trang, `unreadOnly` |
| `GET /notifications/unread-count` | Mọi tài khoản | |
| `POST /notifications/{notificationId}/read` | Chủ thông báo | 404 `NOTIFICATION_NOT_FOUND` kể cả khi thuộc người khác |
| `POST /notifications/read-all` | Mọi tài khoản | Trả số dòng đổi |
| `GET /notifications/preferences` | Hành khách | 403 với nhân viên |
| `PATCH /notifications/preferences/{channel}` | Hành khách | 422 với `IN_APP` |
| `GET /notifications/stream` | Mọi tài khoản (cookie phiên) | `text/event-stream`, heartbeat cấu hình được |

Kết đoạn: chương 2 mô tả thông báo như một dòng ghi trong giao dịch nghiệp vụ, hai kênh với trạng thái và thử lại rõ ràng, 20 mã gắn vào ba module qua interface, và liệt kê trung thực sáu điểm quy tắc người nhận còn chờ người xác nhận.
