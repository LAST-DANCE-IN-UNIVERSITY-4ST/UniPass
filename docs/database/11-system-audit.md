# 11 – Hệ thống nền: Audit, Outbox, Idempotency, Tham số & Job

## 1. Phạm vi

Hạ tầng **xuyên suốt** mọi domain:

- Nhật ký kiểm toán chống chối bỏ (cơ quan nhà nước giám sát).
- Outbox gửi sự kiện tích hợp (thông báo, đồng bộ blacklist, cổng thanh toán).
- Idempotency cho mọi lệnh ghi tiền / phát hành vé.
- Tham số vận hành (grace khóa ngày, ngưỡng vào ga…).
- Lịch sử job & sequence số chứng từ.

Không chứa nghiệp vụ giá/vé; chỉ bảo đảm vận hành an toàn và tái lập được.

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblUserAccount ||--o{ tblAuditLog : "actor"
  tblUserAccount ||--o{ tblIdempotencyKey : "owner"
  tblNumberSequence ||--o{ tblNumberSequence : "per key"
  tblJobDefinition ||--o{ tblJobRun : "1-n"
  tblOutboxMessage ||--o| tblOutboxMessage : "replay"

  tblAuditLog {
    bigint AuditLogId PK
    date BusinessDate PK
    uuid ActorUserAccountId FK
    varchar ActionType
    bytea RowHash
  }
  tblIdempotencyKey {
    varchar IdempotencyKey PK
    varchar RequestHash
    varchar ResponseStatus
  }
  tblOutboxMessage {
    bigint OutboxMessageId PK
    varchar AggregateType
    varchar EventType
    varchar Status
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblAuditLog`, `tblOutboxMessage` | **F** – bigint + partition theo ngày | Ghi rất nhiều, append-only; hash chuỗi để phát hiện sửa |
| `tblIdempotencyKey` | PK = chuỗi khóa nghiệp vụ (varchar) | **Không partition** — UNIQUE toàn cục; TTL xóa mềm/job purge sau N ngày |
| `tblSystemParameter` | R – PK = `ParameterCode` | Tra cứu theo mã ổn định giữa các môi trường |
| `tblNumberSequence` | R – PK = `SequenceKey` | Cấp số `OrderNo`/`RunNo`… atomically |
| `tblJobDefinition` | R – int/code | |
| `tblJobRun` | bigint identity hoặc UUID | Mỗi lần chạy |

## 4. Chi tiết bảng

### 4.1 `tblAuditLog` — nhật ký kiểm toán (AC-MIN, partition)

> **Mục đích:** Bảng này ghi lại "ai đã làm gì, với cái gì, vào lúc nào" cho mọi thao tác quan trọng trong hệ thống (đăng nhập, tạo/sửa/xóa dữ liệu, duyệt bù trừ, xem thông tin nhạy cảm…), kèm giá trị trước/sau khi thay đổi. Đây là bằng chứng chống chối bỏ: khi có tranh chấp hoặc cơ quan giám sát (ví dụ Sở GTVT) yêu cầu kiểm tra, hệ thống phải chứng minh được một thao tác thực sự xảy ra và không bị sửa lại sau đó — vì vậy mỗi dòng còn được nối hash với dòng trước để phát hiện nếu có ai đó cố tình chỉnh sửa log. Dữ liệu được chính các service nghiệp vụ tự động ghi vào ngay khi xử lý xong một hành động (không ai được sửa/xóa thủ công), và được đội kiểm toán (AUDITOR) hoặc bộ phận vận hành tra cứu khi cần truy vết sự cố hay thanh tra.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| AuditLogId | bigint | NN | PK | |
| BusinessDate | date | NN | PK | |
| OccurredAt | timestamptz | NN | | |
| ActorUserAccountId | uuid | NN | IX | `SYSTEM` cho job |
| ActorIp | inet | NULL | | |
| ActionType | varchar(40) | NN | | `LOGIN`, `LOGIN_FAILED`, `CREATE`, `UPDATE`, `DELETE`, `APPROVE`, `EXPORT`, `PII_VIEW`, `SETTLEMENT_RUN`… |
| EntityType | varchar(40) | NN | | Tên bảng logic `tblSettlementRun`… |
| EntityId | varchar(40) | NN | | UUID/bigint stringify |
| OrganizationId | int | NULL | | Phạm vi org (nếu có) |
| BeforeJson | jsonb | NULL | | Trạng thái trước (không chứa secret/PII thô nếu có thể) |
| AfterJson | jsonb | NULL | | |
| RequestId | uuid | NULL | | Correlation |
| PrevRowHash | bytea | NULL | | Hash dòng audit trước (cùng partition/ngày hoặc chuỗi toàn cục) |
| RowHash | bytea | NN | | `SHA-256(AuditLogId \|\| … \|\| PrevRowHash)` |

Index: `(EntityType, EntityId, OccurredAt DESC)`, `(ActorUserAccountId, OccurredAt DESC)`, BRIN `(OccurredAt)`.

**Quyền DB:** chỉ `INSERT, SELECT`. Trigger chặn `UPDATE/DELETE`. Job xuất cho `AUDITOR` qua view che PII.

Chuỗi hash giúp phát hiện sửa log (tấn công nội bộ). Với yêu cầu cao hơn có thể ký `RowHash` bằng KMS theo lô mỗi giờ.

### 4.2 `tblOutboxMessage` — transactional outbox (AC-MIN, partition theo ngày tạo)

> **Mục đích:** Bảng này là "hàng đợi" tạm chứa các sự kiện cần báo cho hệ thống khác biết (vé đã phát hành, danh sách đen cập nhật, thanh toán thành công, bù trừ chờ duyệt…), trước khi được một worker nền gửi đi (qua Kafka/queue) tới các bên liên quan như hệ thống thông báo, cổng thanh toán hay đối tác vận hành. Mục đích chính là đảm bảo không bao giờ mất sự kiện: vì bản ghi outbox được ghi cùng một transaction với nghiệp vụ gốc (ví dụ cùng lúc tạo vé), nên nếu nghiệp vụ đã thành công thì sự kiện chắc chắn sẽ được gửi đi sau đó, kể cả khi hệ thống gặp sự cố giữa chừng. Service nghiệp vụ là nơi tạo ra bản ghi, còn worker gửi sự kiện (outbox publisher) là nơi đọc và xử lý, cập nhật trạng thái từ `NEW` sang `PUBLISHED` hoặc `FAILED`.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| OutboxMessageId | bigint | NN | PK | |
| CreatedDate | date | NN | PK | |
| AggregateType | varchar(40) | NN | | `PassengerTicket`, `BlacklistEntry`, `Payment`, `SettlementRun` |
| AggregateId | varchar(40) | NN | | |
| EventType | varchar(60) | NN | | `ticket.issued`, `blacklist.updated`, `payment.succeeded`, `settlement.pending_approval` |
| Payload | jsonb | NN | | |
| Status | varchar(12) | NN | | `NEW`, `PUBLISHED`, `FAILED`, `DEAD` |
| Attempts | smallint | NN | | |
| NextAttemptAt | timestamptz | NN | | |
| PublishedAt | timestamptz | NULL | | |
| LastError | varchar(500) | NULL | | |
| IdempotencyKey | varchar(80) | NN | UX | Tránh publish trùng khi retry TX |

Pattern: **cùng transaction** với ghi nghiệp vụ (`INSERT ticket` + `INSERT outbox`). Worker đọc `NEW` → publish Kafka/queue → `PUBLISHED`. Consumer phía kia vẫn phải idempotent.

### 4.3 `tblIdempotencyKey` (AC-NONE / TTL)

> **Mục đích:** Bảng này lưu "dấu vân tay" của mỗi yêu cầu ghi tiền hoặc phát hành vé (mua vé, nạp ví, tính cước, hoàn tiền, bù trừ…) cùng kết quả xử lý của nó. Mục tiêu là chống xử lý trùng: khi ứng dụng khách gửi lại cùng một yêu cầu do mất mạng, timeout hay người dùng bấm nút hai lần, hệ thống nhận ra yêu cầu đã xử lý (qua khóa idempotency) và trả lại đúng kết quả cũ thay vì trừ tiền/phát vé lần thứ hai. Khóa này do chính service xử lý giao dịch tạo ra ngay khi bắt đầu xử lý một yêu cầu, và được client (app di động, thiết bị soát vé, cổng thanh toán…) gửi kèm mỗi lần gọi lại cùng một thao tác; dữ liệu chỉ tồn tại tạm thời rồi bị job dọn dẹp xóa theo `ExpiresAt`.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| IdempotencyKey | varchar(120) | NN | PK | vd `TICKET_ORDER:user:client-key`, `FARE:ride:123`, `LEDGER:TOPUP:pay-uuid` |
| UserAccountId | uuid | NULL | IX | |
| RequestHash | char(64) | NN | | Hash body — cùng key khác body → 409 Conflict |
| ResponseCode | int | NULL | | HTTP/status nghiệp vụ đã trả |
| ResponseBody | jsonb | NULL | | Replay response |
| Status | varchar(12) | NN | | `IN_PROGRESS`, `COMPLETED`, `FAILED` |
| CreatedAt | timestamptz | NN | | |
| ExpiresAt | timestamptz | NN | | |

Luồng: `INSERT … ON CONFLICT` lấy khóa → nếu `COMPLETED` trả response cũ → nếu `IN_PROGRESS` chờ/409 → nếu mới thì xử lý trong TX rồi cập nhật `COMPLETED`.

**Vì sao không UNIQUE trên bảng partition:** UNIQUE của PG chỉ bảo đảm trong từng partition; khóa tiền phải toàn cục → bảng riêng không partition (purge theo `ExpiresAt`).

### 4.4 `tblSystemParameter` (AC-FULL)

> **Mục đích:** Bảng này lưu các tham số vận hành toàn hệ thống dưới dạng mã–giá trị, ví dụ số dư tối thiểu để được tap-in, số ngày ân hạn trước khi khóa dữ liệu một ngày kinh doanh, hay thời gian lưu idempotency key. Mục đích là cho phép đội vận hành điều chỉnh các ngưỡng/hành vi nghiệp vụ mà không cần sửa code hay deploy lại hệ thống, đồng thời giữ giá trị nhất quán giữa các môi trường (dev/staging/production) vì tra cứu theo mã cố định. Quản trị viên hệ thống (`SYS_ADMIN`) là người cập nhật tham số (có audit log kèm theo với tham số ảnh hưởng tới tiền), còn hầu như mọi service nghiệp vụ khác đều đọc tham số này khi cần áp dụng một ngưỡng hoặc cấu hình trong lúc xử lý.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ParameterCode | varchar(60) | NN | PK | |
| ValueType | varchar(10) | NN | | `INT`, `BIGINT`, `BOOL`, `STRING`, `JSON` |
| ValueText | varchar(500) | NN | | Lưu dạng text, parse theo Type |
| Description | varchar(300) | NN | | |
| IsSensitive | bool | NN | | Không trả ra API public |
| UpdatedAt / UpdatedBy | timestamptz / uuid | NN | | |

Seed tối thiểu:

| ParameterCode | Ví dụ | Ý nghĩa |
|---|---|---|
| `MIN_ENTRY_BALANCE_VND` | `5000` | Số dư tối thiểu cho phép tap-in ví |
| `MAX_RIDE_HOURS` | `4` | Cửa sổ ghép tap-out / inferred exit |
| `LATE_DATA_GRACE_DAYS` | `2` **[Q9]** | Trước soft-lock |
| `IDEMPOTENCY_TTL_DAYS` | `7` | |
| `BLACKLIST_SYNC_BATCH` | `1000` | |
| `NOTIFICATION_RETENTION_DAYS` | `90` | |
| `DEFAULT_TZ` | `Asia/Ho_Chi_Minh` | Tính BusinessDate |

Tham số ảnh hưởng tiền phải có audit + quyền `SYS:PARAM_UPDATE` (sensitive).

### 4.5 `tblNumberSequence` — cấp số chứng từ (AC-NONE)

> **Mục đích:** Bảng này giữ bộ đếm hiện tại để sinh ra các số chứng từ mà con người đọc được, ví dụ số đơn hàng (`OrderNo`) hay số phiên bù trừ (`RunNo`), theo từng nhóm/tháng (qua `SequenceKey`). Mục đích chính là cấp số tuần tự, không trùng, không nhảy cóc một cách an toàn ngay cả khi nhiều giao dịch xảy ra đồng thời — tránh tình trạng hai đơn hàng bị cấp cùng một mã. Service tạo chứng từ (đặt vé, chạy phiên bù trừ…) là nơi gọi cập nhật bảng này trong cùng transaction với việc ghi chứng từ, đảm bảo số chỉ được cấp khi chứng từ thực sự được tạo thành công.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SequenceKey | varchar(40) | NN | PK | `TO:202610`, `CLR:202610`, `DS:202610` |
| Prefix | varchar(20) | NN | | `TO-202610-` |
| NextValue | bigint | NN | | |
| Width | smallint | NN | | Số chữ số zero-pad |
| UpdatedAt | timestamptz | NN | | |

Cấp số:

```sql
UPDATE tblNumberSequence
   SET NextValue = NextValue + 1, UpdatedAt = now()
 WHERE SequenceKey = :key
RETURNING NextValue - 1, Prefix, Width;
-- OrderNo = Prefix || lpad(value, Width, '0')
```

Chạy trong cùng TX với insert chứng từ. Không dùng sequence PostgreSQL thuần nếu cần prefix theo tháng (reset logic rõ hơn ở đây).

### 4.6 `tblJobDefinition` & `tblJobRun` (AC-FULL / AC-MIN)

**`tblJobDefinition`**

> **Mục đích:** Bảng này là danh mục các công việc chạy nền định kỳ của hệ thống — ví dụ ghép lượt đi (tap-in/tap-out) thành một chuyến, suy luận điểm xuống xe, khóa ngày kinh doanh, phân bổ vé tháng, hay chạy bù trừ doanh thu hằng ngày — cùng lịch chạy (cron) và trạng thái bật/tắt của từng job. Mục đích là cho đội vận hành biết hệ thống có những tiến trình tự động nào, cấu hình được lịch chạy và bật/tắt khi cần (ví dụ tạm dừng một job lỗi) mà không phải sửa code. Dữ liệu này do đội kỹ thuật/vận hành cấu hình khi triển khai job mới, và được bộ lập lịch (scheduler) đọc để biết job nào cần khởi chạy và khi nào.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| JobDefinitionId | int | NN | PK | |
| JobCode | varchar(50) | NN | UX | `MATCH_RIDES`, `INFER_EXITS`, `LOCK_BUSINESS_DATE`, `ALLOC_EXPIRED_PASSES`, `FREE_TICKET_MONTHLY`, `SETTLEMENT_DAILY`, `PURGE_IDEMPOTENCY` |
| CronExpression | varchar(40) | NULL | | |
| HandlerKey | varchar(80) | NN | | |
| IsEnabled | bool | NN | | |
| TimeoutSeconds | int | NN | | |

**`tblJobRun`**

> **Mục đích:** Bảng này ghi lại lịch sử từng lần chạy thực tế của một job (job ở bảng `tblJobDefinition` chạy khi nào, kéo dài bao lâu, thành công hay thất bại, xử lý được bao nhiêu bản ghi, lỗi gì nếu có). Mục đích là giúp vận hành giám sát sức khỏe các tiến trình nền quan trọng (ví dụ job khóa ngày hay job bù trừ chạy thiếu/lỗi sẽ ảnh hưởng tới toàn bộ nghiệp vụ phía sau), hỗ trợ truy vết khi có sự cố, và tránh chạy trùng một job trong cùng một khung giờ. Chính bộ lập lịch/worker thực thi job là nơi tạo và cập nhật các dòng này trong suốt vòng đời một lần chạy, còn đội vận hành/kỹ thuật là người theo dõi và xử lý khi job thất bại.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| JobRunId | bigint | NN | PK | |
| JobDefinitionId | int | NN | FK, IX | |
| ScheduledFor | timestamptz | NN | | |
| StartedAt / FinishedAt | timestamptz | NULL | | |
| Status | varchar(12) | NN | | `QUEUED`, `RUNNING`, `SUCCEEDED`, `FAILED`, `SKIPPED` |
| Params | jsonb | NULL | | vd `{ "businessDate": "2026-10-03" }` |
| ResultSummary | jsonb | NULL | | Số bản ghi xử lý |
| ErrorMessage | text | NULL | | |
| HostName | varchar(80) | NULL | | |

`UX (JobDefinitionId, ScheduledFor)` tránh chạy trùng slot. Job phân tán lấy khóa qua `SKIP LOCKED` hoặc hàng đợi ngoài.

### 4.7 `tblIntegrationDeadLetter` (AC-MIN) — tùy chọn

> **Mục đích:** Bảng này là "nơi chứa" các sự kiện tích hợp (từ outbox) đã thử gửi đi nhiều lần nhưng vẫn thất bại — ví dụ hệ thống đối tác không phản hồi, payload sai định dạng, lỗi xác thực kéo dài. Mục đích là tránh làm nghẽn hàng đợi outbox chính và tránh mất sự kiện: thay vì retry vô hạn, sự kiện lỗi được chuyển sang đây để con người can thiệp thủ công (kiểm tra, sửa, gửi lại hoặc đóng case). Worker gửi sự kiện (outbox publisher) là nơi ghi dữ liệu vào đây sau khi vượt quá số lần thử lại cho phép, còn đội vận hành/kỹ thuật tích hợp là người xử lý và đánh dấu `ResolvedAt` khi đã khắc phục xong.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DeadLetterId | bigint | NN | PK | |
| OutboxMessageId | bigint | NULL | | |
| Source | varchar(40) | NN | | |
| Payload | jsonb | NN | | |
| ErrorMessage | text | NN | | |
| CreatedAt | timestamptz | NN | | |
| ResolvedAt | timestamptz | NULL | | |

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblUserAccount | tblAuditLog | 1 – n | ActorUserAccountId | RESTRICT | |
| tblUserAccount | tblIdempotencyKey | 1 – n | UserAccountId | SET NULL khi xóa user (hiếm) | |
| tblJobDefinition | tblJobRun | **1 – n** | JobDefinitionId | RESTRICT | |
| (không n–n) | — | — | — | — | Domain hạ tầng ít quan hệ phức tạp |

Liên kết outbox → aggregate là **logic** (AggregateType + AggregateId), không FK vật lý tới mọi bảng nghiệp vụ.

## 6. Quy tắc vận hành tối ưu

1. **Mọi use-case ghi tiền** (mua vé, nạp, tính cước, hoàn, bù trừ) bắt buộc idempotency key.
2. **Audit PII_VIEW** khi đọc `IdNumberEnc` / số dư chi tiết cho support.
3. Outbox worker scale ngang; `IdempotencyKey` trên outbox + consumer.
4. Partition `tblAuditLog` / `tblOutboxMessage` theo tháng; chính sách lưu trữ theo quy định lưu trữ chứng từ điện tử (tham số `AUDIT_RETENTION_YEARS`).
5. RBAC: `AUDIT:READ` (`AUDITOR`), `SYS:PARAM_UPDATE` (sensitive, `SYS_ADMIN` nhưng **không** có `SETTLEMENT:APPROVE` — tách nhiệm vụ), `SYS:JOB_RUN`.
6. Tài khoản seed `SYSTEM` (`UserAccountId` cố định ở domain 01) dùng cho `CreatedBy` / `ActorUserAccountId` của job.

## 7. Checklist tích hợp khi thêm bảng nghiệp vụ mới

1. Chọn lớp ID (R/E/F/D/J/S/H) theo README mục 4.
2. Gắn AC-FULL hoặc AC-MIN.
3. Nếu ghi tiền / phát hành chứng từ → idempotency + outbox event.
4. Nếu có duyệt → maker ≠ checker + permission `IsSensitive`.
5. Nếu fact lớn → partition `BusinessDate` + chỉ FK logic tới fact khác.
6. Cập nhật ma trận quyền domain 01 và mục lục README.
