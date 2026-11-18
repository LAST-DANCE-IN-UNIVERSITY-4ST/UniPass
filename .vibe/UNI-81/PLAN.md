# Plan: UNI-81 — Notification

Status: `APPROVED` (Q17–Q20 duyệt theo R, `approve 2` ngày 2026-11-11)
Framework: Spring Boot 3.4 (`server/`) cho toàn bộ logic. Next.js (`frontend/`) chỉ hiển thị và gọi API. Không có công thức tiền nào mới; số tiền trong thông báo lấy từ giá trị nghiệp vụ đã có (SPECS B11, Q18).
Spec: [SPECS.md](SPECS.md). Mỗi dòng dưới đây ghi mục spec nó thực hiện.

## 1. Kiến trúc (SPECS B7, Q3 A, Q13)

```
Service nghiệp vụ ──(cùng transaction)──> NotificationPublisher.publish(event)
                                           ├─ render mẫu (calculator), chọn kênh theo preference
                                           ├─ INSERT tblNotification: IN_APP = SENT, EMAIL = PENDING (ScheduledAt)
                                           └─ afterCommit: NotificationSignal.send(recipientId)   ──> Redis pub/sub
NotificationDispatcher (@Scheduled)  ──> claim PENDING ... FOR UPDATE SKIP LOCKED ──> EmailNotificationSender
Redis subscriber ──> NotificationStreamService ──> SseEmitter của người nhận (đúng tài khoản)
Web: SSE nhận tín hiệu ──> gọi lại API danh sách và đếm chưa đọc. Redis chết thì web polling.
```

- Redis chỉ mang tín hiệu `{recipientUserAccountId}`, không mang nội dung (Q13 R).
- Gửi lỗi render thì không tạo thông báo, ghi `tblSystemLog`, nghiệp vụ vẫn chạy (Q11 R).

## 2. Functions

| Hàm (interface ở `service`) | Input | Output | Lỗi | Spec |
|---|---|---|---|---|
| `NotificationPublisher.publish(NotificationEvent)` | mã mẫu, người nhận (`passengerId` hoặc `userAccountId`), biến, `payload` | `void` | Không ném lỗi nghiệp vụ; ghi `tblSystemLog` khi render hỏng hoặc không có người nhận | B4, B15, Q11 |
| `NotificationRecipientResolver.settlementApprovers(run, step)` | kỳ, bước | `List<UUID>` tài khoản nhân viên đủ điều kiện | không | B15, 08 §4.12 mục 1–2 |
| `NotificationService.list(page, size, unreadOnly)` | phân trang | `PageResponse<NotificationResponse>` | `UNAUTHORIZED` | Q15 |
| `NotificationService.unreadCount()` | | `long` | | Q15 |
| `NotificationService.markRead(id)` / `markAllRead()` | id | `NotificationResponse` / số dòng | `NOTIFICATION_NOT_FOUND` (404 cả khi thuộc người khác) | Q15 |
| `NotificationPreferenceService.get()` / `update(channel, enabled, quietStart, quietEnd)` | | `List<NotificationPreferenceResponse>` | `NOTIFICATION_CHANNEL_NOT_CONFIGURABLE` (422) với `IN_APP`; `NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY` (403) với nhân viên | Q10, 09 §4.6 |
| `NotificationDispatcher.dispatchDue()` | | số thông báo đã xử lý | log và thử lại lần quét sau | Q12 |
| `NotificationRetentionJob.purge()` | | số dòng xóa | | B10, Q4 B |
| `NotificationStreamService.subscribe(userAccountId)` | | `SseEmitter` | | Q14 |
| `NotificationSignal.send(userAccountId)` / `onSignal(...)` (Redis) | | | Redis lỗi thì chỉ log | Q13 |
| `NotificationRenderer.render(template, vars)` (calculator, thuần) | mẫu, biến (tiền là `long` VND) | title, body | `NOTIFICATION_TEMPLATE_VARIABLE_MISSING` | Q11 |
| `QuietHoursCalculator.scheduleAt(now, start, end, zone)` (calculator, thuần) | | `OffsetDateTime` | | Q10 |
| `NotificationRetryPolicy.next(attemptCount, now)` (calculator, thuần) | | `NextAttempt` hoặc `FAILED` | | Q12 |

## 3. Files

### 3.1 Database và cấu hình (Kiên)

| File | Việc | Spec |
|---|---|---|
| `server/src/main/resources/db/migration/V39__notification.sql` | Tạo `tblNotificationTemplate`, `tblNotification`, `tblNotificationPreference` đúng 09 §4.4–4.6; `tblNotification` là bảng thường, khóa chính `NotificationId` (bigint identity), giữ `BusinessDate`, thêm `CreatedAt` và `AttemptCount`; chỉ mục theo `(PassengerId, CreatedAt DESC)`, `(UserAccountId, Status)` WHERE chưa đọc, `(Status, ScheduledAt)` WHERE `PENDING`; seed mẫu (Q17) | Q2 A, Q4 B, Q12, Q17 |
| `server/src/main/resources/application.properties` | Khóa cấu hình đọc từ env (mục 8) | Q12–Q14 |
| `server/pom.xml` | Thêm `spring-boot-starter-data-redis` (phiên bản do Spring Boot 3.4.13 quản lý) | B8 |
| `docker-compose.yml` | Dịch vụ `redis` (tag ghim, bind `127.0.0.1`, mật khẩu từ `.env`) và biến môi trường cho `server`. **Tuấn Anh sở hữu file này, cần báo** | B8, Q13 |
| `.env.example` | Tên biến mới, không có giá trị bí mật | Q13 |

### 3.2 Backend mới, `server/src/main/java/vn/unipass/` (Kiên)

| Tầng | File |
|---|---|
| entity | `entity/NotificationTemplate.java`, `entity/Notification.java`, `entity/NotificationPreference.java`, `entity/NotificationPreferenceId.java` |
| enums | `enums/NotificationChannel.java`, `enums/NotificationStatus.java`, `enums/NotificationTemplateCode.java` |
| repository | `repository/NotificationTemplateRepository.java`, `repository/NotificationRepository.java` (có truy vấn nhận việc `FOR UPDATE SKIP LOCKED`), `repository/NotificationPreferenceRepository.java` |
| service | `service/NotificationPublisher.java`, `service/NotificationService.java`, `service/NotificationPreferenceService.java`, `service/NotificationRecipientResolver.java`, `service/NotificationSignal.java` |
| service/impl | `NotificationPublisherImpl`, `NotificationServiceImpl`, `NotificationPreferenceServiceImpl`, `NotificationRecipientResolverImpl`, `NotificationDispatcher`, `NotificationStreamService`, `EmailNotificationSender`, `RedisNotificationSignal`, `NotificationRetentionJob` |
| service/calculator | `NotificationRenderer`, `QuietHoursCalculator`, `NotificationRetryPolicy`, `ApproverEligibility` |
| controller | `controller/NotificationController.java`, `controller/NotificationPreferenceController.java`, `controller/NotificationStreamController.java` |
| dto | `dto/request/notification/UpdateNotificationPreferenceRequest.java`, `dto/response/notification/NotificationResponse.java`, `NotificationPreferenceResponse.java`, `UnreadCountResponse.java` |
| mapper | `mapper/NotificationMapper.java`, `mapper/NotificationPreferenceMapper.java` |
| config | `config/NotificationProperties.java`, `config/RedisConfig.java` (listener container và template) |
| constant, exception | Thêm khóa vào `ResponseMessage` (`NOTIFICATION_LIST_SUCCESS`, `NOTIFICATION_READ_SUCCESS`, `NOTIFICATION_PREFERENCE_SUCCESS`, ...) và `ErrorCode` (`NOTIFICATION_NOT_FOUND`, `NOTIFICATION_CHANNEL_NOT_CONFIGURABLE`, `NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY`, `NOTIFICATION_TEMPLATE_VARIABLE_MISSING`) |

### 3.3 Lời gọi `NotificationPublisher` vào module khác (Q5, Q6 B, Q17–Q20)

Chỉ thêm một lời gọi sau khi nghiệp vụ đã ghi, trong cùng transaction, không đổi logic hiện có. File của người khác, **cần báo owner** (mục 7).

| File | Điểm gắn | Mã | Người nhận | Owner |
|---|---|---|---|---|
| `service/impl/IdentityReviewServiceImpl.java` | cuối `approve`, `reject` | `IDENTITY_REVIEWED` | hành khách có hồ sơ | Bảo |
| `service/impl/EntitlementReviewServiceImpl.java` | cuối `approve`, `reject` | `ENTITLEMENT_REVIEWED` | hành khách có hồ sơ | Bảo |
| `service/impl/SettlementRunServiceImpl.java` | cuối `submitRun` (bước 1), `approveRun` khi lên `LEVEL_1_APPROVED` (bước 2), khi `APPROVED`, và `rejectRun` | `SETTLEMENT_PENDING_APPROVAL`, `SETTLEMENT_APPROVED`, `SETTLEMENT_REJECTED` | người duyệt đủ điều kiện (resolver); người lập kỳ (Q19) | Kiên |
| `service/impl/TicketLifecycleServiceImpl.java` | nhánh `activateOnFirstTap` vừa chuyển ISSUED sang ACTIVE | `TICKET_ACTIVATED` (Q20 A) | chủ tài khoản của vé | Tuấn Anh |
| `service/impl/WalletServiceImpl.java` | cuối `doTopUp` | `WALLET_TOPUP` (chỉ `IN_APP`) | chủ ví | Tuấn Anh |
| `service/impl/TapServiceImpl.java` | `tapOut`, nhánh `STORED_VALUE`, sau `completeRide` | `RIDE_CHARGED` (Q18) | chủ tài khoản của thẻ | Bảo |

Tuân thủ `architecture/03-giao-dien-module.md`: các service trên chỉ gọi interface `NotificationPublisher`, không chạm repository hay entity thông báo. Interface mới cần ghi vào bảng của file đó (cập nhật ở bước 4).

### 3.4 Frontend, `frontend/src/` (Kiên)

| File | Việc | Spec |
|---|---|---|
| `types/notification.ts` | Kiểu `Notification`, `NotificationPreference` | Q15 |
| `services/notificationService.ts` | Gọi list, unread-count, mark-read, mark-all-read, preference | Q15 |
| `stores/notificationStore.ts` | Zustand: số chưa đọc, 10 mục mới nhất | Q16 |
| `features/notifications/hooks/useNotificationStream.ts` | `EventSource`; mất kết nối hoặc lỗi thì polling 30 giây | Q14, Q13 |
| `features/notifications/components/NotificationBell.tsx` | Chuông, số chưa đọc, danh sách thả xuống 10 mục | Q16 (a) |
| `features/notifications/components/NotificationInbox.tsx` | Hộp thư đầy đủ, lọc chưa đọc, phân trang | Q16 (b) |
| `features/notifications/components/NotificationPreferenceForm.tsx` | Bật tắt `EMAIL`, giờ yên tĩnh (chỉ hành khách) | Q16 (c) |
| `app/(dashboard)/notifications/page.tsx`, `app/(dashboard)/notifications/settings/page.tsx` | Route | Q16 |
| `components/layout/AppHeader.tsx` | Thay nút chuông giữ chỗ bằng `NotificationBell` | B13 |
| `lib/i18n/dictionaries/vi.json`, `en.json` | Khóa `notifications.*` | unipass-frontend |
| Menu điều hướng (sidebar) | Thêm mục "Thông báo" nếu cần | Q16 |

## 4. Tệp test sẽ thêm ở bước 4 (chưa tạo)

| Tệp | Loại |
|---|---|
| `server/src/test/java/vn/unipass/notification/NotificationScenarioSupport.java`, `NotificationScenarioTest.java` | Scenario T, PostgreSQL thật; Redis và `JavaMailSender` là bản giả (Q13 R) |
| `server/src/test/java/vn/unipass/notification/NotificationUnitTest.java` | Unit U |
| `server/src/test/java/vn/unipass/mapper/NotificationMapperTest.java` | Unit cho mapper |
| `frontend/src/features/notifications/__tests__/notificationStore.test.ts`, `useNotificationStream.test.ts` | Vitest |

Lệnh: `cd server && sh ./mvnw -B -Dtest='Notification*Test,NotificationMapperTest' test` (chuỗi biến môi trường theo `running-server-tests`: `SEED_WALLET_DEMO=false`, `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`, `POSTGRES_HOST=localhost`). Frontend: `cd frontend && npx vitest run src/features/notifications`.

## 5. Mapper (unipass-spring-boot)

| File | Hàm | Nguồn đến đích | Thay cho |
|---|---|---|---|
| `mapper/NotificationMapper.java` | `toResponse(Notification)` | `Notification` đến `NotificationResponse` (bỏ `ProviderMsgId`, `ErrorMessage`) | không có hàm viết tay nào |
| `mapper/NotificationPreferenceMapper.java` | `toResponse(NotificationPreference)` | đến `NotificationPreferenceResponse` | không |

## 6. Mẫu thông báo (bản nháp để anh duyệt, Q17)

Tiền định dạng `7.000đ` (dấu chấm ngăn nghìn, Q11). Chỉ tiếng Việt.

| Mã | Tiêu đề | Nội dung | Kênh (Q17 R) |
|---|---|---|---|
| `IDENTITY_REVIEWED` | Kết quả duyệt định danh | `Hồ sơ định danh của bạn đã được {{result}}.{{reasonLine}}` | IN_APP, EMAIL |
| `ENTITLEMENT_REVIEWED` | Kết quả duyệt ưu đãi | `Hồ sơ ưu đãi {{entitlementName}} của bạn đã được {{result}}.{{reasonLine}}` | IN_APP, EMAIL |
| `TICKET_ACTIVATED` | Vé đã kích hoạt | `Vé {{productName}} của bạn đã kích hoạt, hiệu lực đến {{validTo}}.` | IN_APP, EMAIL |
| `RIDE_CHARGED` | Chuyến đi vừa tính cước | `Chuyến đi của bạn vừa bị trừ {{amount}}.` | IN_APP |
| `WALLET_TOPUP` | Nạp ví thành công | `Ví của bạn vừa được nạp {{amount}}.` | IN_APP |
| `SETTLEMENT_PENDING_APPROVAL` | Kỳ bù trừ chờ bạn duyệt | `Kỳ {{runNo}} đang chờ duyệt cấp {{step}}.` | IN_APP, EMAIL |
| `SETTLEMENT_APPROVED` | Kỳ bù trừ đã được duyệt | `Kỳ {{runNo}} đã được duyệt đủ hai cấp.` | IN_APP, EMAIL |
| `SETTLEMENT_REJECTED` | Kỳ bù trừ bị từ chối | `Kỳ {{runNo}} bị từ chối. Lý do: {{reason}}.` | IN_APP, EMAIL |

`{{result}}` là "duyệt" hoặc "từ chối". `reasonLine` rỗng khi duyệt.

## 7. Thay đổi so với thiết kế gốc và việc báo team (schema change rule)

Không có cột hay bảng nào bị xóa. Có ba lệch so với 09 §4.5, cần ghi (Q4 B):

| Điểm | Thiết kế gốc | UNI-81 | Ghi vào |
|---|---|---|---|
| Phân vùng và khóa chính | Phân vùng theo `BusinessDate`, khóa ghép | Bảng thường, khóa chính `NotificationId`, job xóa 90 ngày | `docs/database/09-dispute-notification-report.md` mục "Nhật ký thay đổi thiết kế" |
| Cột thời gian tạo | Chỉ mục dùng `CreatedAt` nhưng bảng không có | Thêm cột `CreatedAt` | cùng mục trên |
| Cột đếm thử lại | Không có | Thêm `AttemptCount` | cùng mục trên |

File docs cần cập nhật ở bước 4 (không làm bây giờ): `docs/database/00-danh-gia-va-pham-vi.md` (mục P1), `docs/specs/shared/srs-09-khieu-nai.md` (UP-DSP-01), `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` dòng 46, `docs/specs/architecture/01-tong-quan.md` dòng 28 và `03-giao-dien-module.md` (Q1 A), `docs/agent/orchestrator.md` bảng Approved (Redis và Spring Data Redis).

`DELIVERY.md` mục "Thay đổi thiết kế cần báo team" phải ghi: **Tuấn Anh** (file `docker-compose.yml`, `WalletServiceImpl`, `TicketLifecycleServiceImpl`); **Bảo** (`IdentityReviewServiceImpl`, `EntitlementReviewServiceImpl`, `TapServiceImpl`). Anh là người báo họ.

## 8. Biến môi trường (chỉ tên)

`REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `NOTIFICATION_RETENTION_DAYS`, `NOTIFICATION_DISPATCH_INTERVAL`, `NOTIFICATION_MAX_ATTEMPTS`, `NOTIFICATION_RETRY_DELAYS`, `NOTIFICATION_SSE_HEARTBEAT`, `NOTIFICATION_REDIS_CHANNEL`. Giá trị mặc định đề xuất theo SPECS Q12 và Q14 chỉ nằm trong `.env.example`, không có trong mã.

## 9. API docs (unipass-api-docs)

| Endpoint | Tag | Auth | Lỗi |
|---|---|---|---|
| `GET /notifications` | Notification | Đăng nhập (mọi tài khoản) | 401 |
| `GET /notifications/unread-count` | Notification | Đăng nhập | 401 |
| `POST /notifications/{id}/read` | Notification | Đăng nhập, chỉ của mình | 401, 404 `NOTIFICATION_NOT_FOUND` |
| `POST /notifications/read-all` | Notification | Đăng nhập | 401 |
| `GET /notifications/preferences` | Notification | Hành khách | 401, 403 |
| `PATCH /notifications/preferences/{channel}` | Notification | Hành khách | 401, 403, 422 `NOTIFICATION_CHANNEL_NOT_CONFIGURABLE` |
| `GET /notifications/stream` | Notification | Đăng nhập (cookie phiên) | 401 |

Bước 3: chú thích OpenAPI bằng tiếng Anh. Bước 4: `scripts/unipass.sh docs` (hoặc chuỗi thủ công trong memory `running-server-tests`) rồi stage `docs/api/`. Không có literal `/api/v1` trong controller.

## 10. Docs overview (tạo ở bước 4, chưa tạo)

- `docs/overview/chuong-1-co-so/kien/uni-81-thong-bao.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-81-thong-bao.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-81-thong-bao.md`

## 11. Số liệu khóa và phạm vi tiền

UNI-81 hiển thị tiền nhưng không tính tiền. Hai số khóa được dùng làm đối chiếu trong test (trích, không tính lại): **8.595** (metro 2A ga 1 đến 2) cho định dạng `8.595đ` trong `RIDE_CHARGED`; **hold/release bus** cho kiểm tra số tiền trong thông báo bằng đúng `fareAmountVnd` mà `TapServiceImpl.tapOut` trả về.

## 12. Rủi ro và điểm cần anh để ý khi duyệt

1. **Sửa file của Tuấn Anh và Bảo (Q6 B):** sáu file ở mục 3.3, mỗi file một lời gọi. Có thể xung đột merge nếu họ đang sửa chung.
2. **Hạn 20/11:** còn 9 ngày. Thứ tự cắt nếu trễ (Q2): giờ yên tĩnh, rồi trang cài đặt kênh, rồi `EMAIL`.
3. **Thứ tự bước:** backend và migration trước, sau đó màn hình. Màn hình cần `approve ui` trước khi chạy lint và test.
4. **Q17–Q20 chưa trả lời:** mục 3.3 và mục 6 phụ thuộc chúng.

## 13. Thay đổi so với kế hoạch khi code (bước 3, ghi để người đọc đối chiếu)

| Thay đổi | Lý do |
|---|---|
| Thêm `repository/NotificationRecipientRepository.java`, `domain/notification/*` (5 record), `service/NotificationDispatchService.java` và `impl/NotificationDispatchServiceImpl`, `impl/NotificationDispatchScheduler`, `service/NotificationSignalListener.java`, `impl/EmailNotificationSender` | Tách đúng tầng: truy vấn người duyệt, việc quét gửi và dọn 90 ngày, tín hiệu Redis tới luồng web |
| `NotificationStreamService` đổi thành `controller/NotificationStreamHub` | Quy tắc tầng: `service.impl` không được dùng kiểu servlet/`SseEmitter` |
| `NotificationRetentionJob` gộp vào `NotificationDispatchScheduler` (dọn một lần mỗi ngày nghiệp vụ) | Không thêm biến môi trường chu kỳ dọn |
| Cài đặt kênh dùng `PATCH /notifications/preferences/{channel}` thay vì `PUT` | `apiRequest` của frontend chỉ có GET, POST, PATCH, DELETE; không sửa file dùng chung |
| Thêm biến môi trường `NOTIFICATION_TIMEZONE` | Múi giờ của giờ yên tĩnh phải đọc từ `.env` (rule backend), khớp `DEFAULT_TZ` của 11 |
| `V39__notification.sql`: `tblNotificationTemplate` unique theo `(TemplateCode, Channel)` thay vì chỉ `TemplateCode`; thêm chỉ mục cho khóa ngoại `NotificationTemplateId` | Q17 cần hai dòng mẫu cho một mã (IN_APP và EMAIL). Lệch thứ tư so với 09, ghi vào "Nhật ký thay đổi thiết kế" ở bước 4 |
| Sửa `server/src/test/java/vn/unipass/passenger/IdentityVerificationUnitTest.java` (thêm một đối số vào constructor) | `IdentityReviewServiceImpl` có thêm `NotificationPublisher`; test hiện có khởi tạo trực tiếp |
| `TicketLifecycleServiceImpl` thêm `TransitAccountRepository` | Tìm hành khách của tài khoản vé |
| Frontend thêm `features/notifications/components/NotificationItem.tsx`, `features/notifications/lib/formatNotificationTime.ts`; `components/layout/navConfig.ts` thêm quy tắc route dùng chung `/notifications` (cài đặt chỉ cho hành khách); không thêm mục sidebar | Hàng thông báo dùng chung cho chuông và hộp thư; chặn nhân viên vào trang cài đặt (Q16 (c)) |
| Tên sản phẩm trong `TICKET_ACTIVATED` lấy từ `tblTicketProduct.ProductCode` | `tblTicketProduct` không có cột tên hiển thị |
| `RIDE_CHARGED` bỏ qua chuyến có cước 0 | Không có gì bị trừ để báo; ghi để anh xác nhận |

### 13b. Thay đổi sau lần xem giao diện đầu (2026-11-11)

| Thay đổi | Lý do |
|---|---|
| Thêm `features/notifications/components/NotificationDetailModal.tsx`; `NotificationItem` truyền cả thông báo; chuông và hộp thư mở modal | Q21: xem chi tiết thông báo |
| `NotificationPreferenceForm` dùng `App.useApp()` thay vì `message` tĩnh của antd | Cảnh báo "Static function can not consume context" hiện như lỗi ở overlay của Next; lưu thật ra đã thành công |
| `useNotificationStream`: polling 30 giây chạy luôn, thêm làm mới khi tab hiện lại; không phụ thuộc trạng thái luồng | Luồng SSE có thể bị proxy giữ lại khiến chuông phải tải lại trang mới cập nhật |
| `NotificationStreamController` đặt `Cache-Control: no-cache, no-transform` và `X-Accel-Buffering: no` | Để rewrite của Next và nginx không nén hoặc giữ đệm luồng sự kiện |

## 14. Trạng thái sau bước 3 (cập nhật 2026-11-12)

### 14.1 Bảng mã thông báo (20 mã, 10 gửi hành khách, 10 gửi nhân viên)

| Mã | Gắn ở | Người nhận | Kênh |
|---|---|---|---|
| `IDENTITY_RECEIVED` | `PassengerIdentityApplicationServiceImpl.submit` | Hành khách | App |
| `IDENTITY_SUBMITTED` | cùng chỗ | Nhân viên giữ `IDENTITY:REVIEW` | App, email |
| `IDENTITY_REVIEWED` | `IdentityReviewServiceImpl.approve`, `reject` | Hành khách | App, email |
| `ENTITLEMENT_RECEIVED` | `PassengerEntitlementApplicationServiceImpl.submitApplication` | Hành khách | App |
| `ENTITLEMENT_SUBMITTED` | cùng chỗ | Nhân viên giữ `ENTITLEMENT:REVIEW` | App, email |
| `ENTITLEMENT_REVIEWED` | `EntitlementReviewServiceImpl.approve`, `reject` | Hành khách | App, email |
| `WALLET_TOPUP` | `TopUpPaymentServiceImpl.credit`, `WalletServiceImpl.doTopUp` | Hành khách | App |
| `WALLET_TOPUP_FAILED` | `TopUpPaymentServiceImpl.applyOutcome` | Hành khách | App, email |
| `TICKET_PURCHASED` | `TicketOrderServiceImpl.settleOrder` | Hành khách | App, email |
| `TICKET_CANCELLED` | `TicketOrderServiceImpl.doCancelTicket` | Hành khách | App, email |
| `TICKET_ACTIVATED` | `TicketLifecycleServiceImpl.activateOnFirstTap` | Hành khách | App, email |
| `RIDE_CHARGED` | `TapServiceImpl.tapOut` | Hành khách | App |
| `SETTLEMENT_STATEMENT_READY` | `SettlementNotifier.calculated` (tính và tính lại kỳ) | Kế toán nhà vận hành của tổ chức có sao kê | App, email |
| `SETTLEMENT_SUBMITTED` | `SettlementNotifier.submitted` | Kế toán các đơn vị, nhân viên FMC | App |
| `SETTLEMENT_PENDING_APPROVAL` | `SettlementNotifier` (trình duyệt và khi cấp 1 xong) | Người duyệt của bước | App, email |
| `SETTLEMENT_STEP_APPROVED` | `SettlementNotifier.approvalSigned` (ký chưa đủ) | Các bên liên quan | App |
| `SETTLEMENT_APPROVED` | `SettlementNotifier.approvalSigned` (đủ hai cấp) | Các bên liên quan | App, email |
| `SETTLEMENT_REJECTED` | `SettlementNotifier.rejected`, gọi từ `rejectRun` và `SettlementRunRejectHelper` | Các bên liên quan | App, email |
| `SETTLEMENT_STATEMENT_CONFIRMED` | `OperatorStatementServiceImpl.confirmStatement`, `autoConfirmOne` | Người lập kỳ, nhân viên FMC | App |
| `SETTLEMENT_STATEMENT_DISPUTED` | `OperatorStatementServiceImpl.disputeStatement` | Người lập kỳ, nhân viên FMC | App, email |

### 14.2 File thêm hoặc đổi so với mục 3

| Thay đổi | Lý do |
|---|---|
| `service/SettlementNotifier.java`, `service/impl/SettlementNotifierImpl.java` | Gom thông báo kỳ bù trừ; dùng được cả trong giao dịch riêng của tự từ chối (Q25, Q28) |
| `service/calculator/NotificationFormats.java` | Cách viết ngày giờ, kỳ, km, CCCD che bớt thống nhất (Q29) |
| `ApproverEligibility.selectEffective`, `selectAll`; `NotificationRecipientRepository.findPermissionHolders`, `findPermissionHoldersInOrganization`, `findCandidatesInOrganizations` | Tìm người nhận theo quyền hoặc theo tổ chức (Q22, Q24 đến Q28) |
| `NotificationPublisher.publishToPermissionHolders`; `NotificationRecipientResolver.permissionHolders`, `permissionHoldersInOrganization`, `statementAccountants` | Người nhận phía nhân viên |
| `NotificationEvent.forStaff` có thêm bản có bảng tiền | Thông báo nhân viên có số tiền |
| `features/notifications/lib/notificationMeta.ts`, `NotificationDetailModal.tsx`, `NotificationItem.tsx`, `NotificationInbox.tsx`, `NotificationBell.tsx` | Giao diện chuyên nghiệp, chi tiết (Q21, Q32) |
| `TopUpPaymentServiceImpl`, `TicketOrderServiceImpl`, `OperatorStatementServiceImpl`, `PassengerIdentityApplicationServiceImpl`, `PassengerEntitlementApplicationServiceImpl` | Thêm lời gọi thông báo; các file test dựng tay hai service nộp hồ sơ được cập nhật theo constructor |
| `frontend/src/services/identityService.ts` (một dòng: `body: { rejectReason }`) | Sửa lý do từ chối bị bọc JSON hai lần. File của Bảo; cần báo |
| `scripts/init-env.mjs`, `.env.example` | Quy tắc develop: biến mới phải có trong `KEYS`; `REDIS_PASSWORD` để trống |

### 14.3 Điểm tin cậy thấp, cần người đọc xác nhận
- Người nhận phía FMC (Q27) và người nhận quyền duyệt hồ sơ (Q22) được suy ra, chưa có câu trả lời trực tiếp của người dùng cho quy tắc chi tiết.
- Tên sản phẩm vé trong thông báo là mã sản phẩm (`tblTicketProduct` không có cột tên).
- Thông báo hết hạn của nạp ví chỉ phát khi có người hỏi trạng thái (Q30).
- `RIDE_CHARGED` bỏ qua chuyến có cước bằng 0.

