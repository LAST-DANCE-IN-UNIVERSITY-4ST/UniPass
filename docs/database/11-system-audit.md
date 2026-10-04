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

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| JobDefinitionId | int | NN | PK | |
| JobCode | varchar(50) | NN | UX | `MATCH_RIDES`, `INFER_EXITS`, `LOCK_BUSINESS_DATE`, `ALLOC_EXPIRED_PASSES`, `FREE_TICKET_MONTHLY`, `SETTLEMENT_DAILY`, `PURGE_IDEMPOTENCY` |
| CronExpression | varchar(40) | NULL | | |
| HandlerKey | varchar(80) | NN | | |
| IsEnabled | bool | NN | | |
| TimeoutSeconds | int | NN | | |

**`tblJobRun`**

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
