-- UNI-81: notification. Three tables of docs/database/09-dispute-notification-report.md §4.4-4.6.
-- Differences from the design (recorded in 09 "Nhật ký thay đổi thiết kế", UNI-81 Q4 B, Q12, Q17):
--   tblNotification is a plain table (primary key NotificationId, no partition) with a 90-day purge job, and gains
--   CreatedAt and AttemptCount; tblNotificationTemplate is unique on (TemplateCode, Channel) so one code can have
--   an IN_APP and an EMAIL row.

create table tblNotificationTemplate (
    NotificationTemplateId int generated always as identity primary key,
    TemplateCode varchar(50) not null,
    Channel varchar(10) not null,
    TitleTemplate varchar(200) not null,
    BodyTemplate text not null,
    IsActive boolean not null default true,
    constraint CK_tblNotificationTemplate_Channel check (Channel in ('PUSH', 'EMAIL', 'SMS', 'IN_APP', 'WEBHOOK')),
    constraint UX_tblNotificationTemplate_CodeChannel unique (TemplateCode, Channel)
);

create table tblNotification (
    NotificationId bigint generated always as identity primary key,
    BusinessDate date not null,
    CreatedAt timestamptz not null default now(),
    NotificationTemplateId int not null references tblNotificationTemplate (NotificationTemplateId),
    Channel varchar(10) not null,
    PassengerId uuid references tblPassenger (PassengerId),
    UserAccountId uuid references tblUserAccount (UserAccountId),
    Title varchar(200) not null,
    Body text not null,
    Payload jsonb,
    Status varchar(12) not null,
    ScheduledAt timestamptz,
    SentAt timestamptz,
    ReadAt timestamptz,
    ProviderMsgId varchar(80),
    ErrorMessage varchar(300),
    AttemptCount smallint not null default 0,
    constraint CK_tblNotification_Channel check (Channel in ('PUSH', 'EMAIL', 'SMS', 'IN_APP', 'WEBHOOK')),
    constraint CK_tblNotification_Status check (Status in ('PENDING', 'SENT', 'FAILED', 'READ')),
    constraint CK_tblNotification_OneRecipient check (num_nonnulls(PassengerId, UserAccountId) = 1)
);

create index IX_tblNotification_Passenger on tblNotification (PassengerId, CreatedAt desc);
create index IX_tblNotification_UserUnread on tblNotification (UserAccountId, Status) where Status <> 'READ';
create index IX_tblNotification_Due on tblNotification (Status, ScheduledAt) where Status = 'PENDING';
create index IX_tblNotification_BusinessDate on tblNotification (BusinessDate);
create index IX_tblNotification_Template on tblNotification (NotificationTemplateId);

create table tblNotificationPreference (
    PassengerId uuid not null references tblPassenger (PassengerId) on delete cascade,
    Channel varchar(10) not null,
    IsEnabled boolean not null,
    QuietHoursStart time,
    QuietHoursEnd time,
    primary key (PassengerId, Channel),
    constraint CK_tblNotificationPreference_Channel check (Channel in ('PUSH', 'EMAIL', 'SMS', 'IN_APP', 'WEBHOOK'))
);

-- Templates (UNI-81 PLAN §6, Q17, Q21): every text names the concrete data (run, period, amounts, stops, times, reason, next step).
-- IN_APP for all twenty codes, EMAIL for thirteen. Amounts are written by the renderer as 7.000đ.
-- SETTLEMENT_STATEMENT_READY and SETTLEMENT_STATEMENT_DISPUTED follow docs/specs/kien/srs-08-bu-tru.md UP-CLR-13, UP-CLR-14, UP-CLR-22, UP-CLR-30.
insert into tblNotificationTemplate (TemplateCode, Channel, TitleTemplate, BodyTemplate) values
    ('IDENTITY_REVIEWED', 'IN_APP', 'Hồ sơ định danh đã được {{result}}', 'Hồ sơ định danh (CCCD {{idMask}}) của bạn đã được {{result}} lúc {{reviewedAt}}.{{reasonLine}} {{nextStep}}'),
    ('IDENTITY_REVIEWED', 'EMAIL', 'Hồ sơ định danh đã được {{result}}', 'Hồ sơ định danh (CCCD {{idMask}}) của bạn đã được {{result}} lúc {{reviewedAt}}.{{reasonLine}} {{nextStep}}'),
    ('ENTITLEMENT_REVIEWED', 'IN_APP', 'Hồ sơ ưu đãi {{entitlementName}} đã được {{result}}', 'Hồ sơ ưu đãi {{entitlementName}} của bạn đã được {{result}} lúc {{reviewedAt}}.{{reasonLine}}{{detailLine}}'),
    ('ENTITLEMENT_REVIEWED', 'EMAIL', 'Hồ sơ ưu đãi {{entitlementName}} đã được {{result}}', 'Hồ sơ ưu đãi {{entitlementName}} của bạn đã được {{result}} lúc {{reviewedAt}}.{{reasonLine}}{{detailLine}}'),
    ('TICKET_ACTIVATED', 'IN_APP', 'Vé {{productName}} đã được kích hoạt', 'Vé {{productName}} của bạn được kích hoạt lúc {{activatedAt}} ở lần quét đầu tiên và có hiệu lực đến {{validTo}}.'),
    ('TICKET_ACTIVATED', 'EMAIL', 'Vé {{productName}} đã được kích hoạt', 'Vé {{productName}} của bạn được kích hoạt lúc {{activatedAt}} ở lần quét đầu tiên và có hiệu lực đến {{validTo}}.'),
    ('RIDE_CHARGED', 'IN_APP', 'Trừ cước chuyến đi: -{{amount}}', 'Tuyến {{routeName}}: lên {{boardStop}} lúc {{boardedAt}}, xuống {{alightStop}} lúc {{alightedAt}}, quãng đường {{distanceKm}} km. Đã trừ {{amount}} từ ví.{{refundLine}}{{balanceLine}}'),
    ('WALLET_TOPUP', 'IN_APP', 'Nạp ví thành công: +{{amount}}', 'Ví của bạn vừa được nạp {{amount}} qua {{method}} lúc {{paidAt}}. Số dư hiện tại: {{balance}}.'),
    ('SETTLEMENT_PENDING_APPROVAL', 'IN_APP', 'Kỳ {{runNo}} chờ bạn duyệt cấp {{step}}', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) do {{makerName}} lập đang chờ bạn duyệt cấp {{step}}. Tổng doanh thu {{gross}}, thực chi {{netPayable}}{{subsidyLine}}.'),
    ('SETTLEMENT_PENDING_APPROVAL', 'EMAIL', 'Kỳ {{runNo}} chờ bạn duyệt cấp {{step}}', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) do {{makerName}} lập đang chờ bạn duyệt cấp {{step}}. Tổng doanh thu {{gross}}, thực chi {{netPayable}}{{subsidyLine}}.'),
    ('SETTLEMENT_APPROVED', 'IN_APP', 'Kỳ {{runNo}} đã được duyệt đủ hai cấp', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) đã được duyệt đủ hai cấp, bước cuối do {{approverName}} ({{approverOrg}}) duyệt lúc {{decidedAt}}.{{commentLine}} Tổng doanh thu {{gross}}, thực chi {{netPayable}}. Các sao kê của kỳ chuyển sang trạng thái chốt.'),
    ('SETTLEMENT_APPROVED', 'EMAIL', 'Kỳ {{runNo}} đã được duyệt đủ hai cấp', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) đã được duyệt đủ hai cấp, bước cuối do {{approverName}} ({{approverOrg}}) duyệt lúc {{decidedAt}}.{{commentLine}} Tổng doanh thu {{gross}}, thực chi {{netPayable}}. Các sao kê của kỳ chuyển sang trạng thái chốt.'),
    ('SETTLEMENT_REJECTED', 'IN_APP', 'Kỳ {{runNo}} bị từ chối', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) đã bị từ chối {{rejectedBy}} lúc {{decidedAt}}. Lý do: {{reason}}. {{nextLine}}'),
    ('SETTLEMENT_REJECTED', 'EMAIL', 'Kỳ {{runNo}} bị từ chối', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) đã bị từ chối {{rejectedBy}} lúc {{decidedAt}}. Lý do: {{reason}}. {{nextLine}}'),
    ('SETTLEMENT_STATEMENT_READY', 'IN_APP', 'Sao kê {{statementNo}} chờ bạn xác nhận', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) có sao kê {{statementNo}} của {{organizationName}}: doanh thu {{gross}}, thực nhận {{netPayable}}. Vui lòng xác nhận hoặc từ chối trước {{deadline}}, quá hạn hệ thống sẽ tự xác nhận.'),
    ('SETTLEMENT_STATEMENT_READY', 'EMAIL', 'Sao kê {{statementNo}} chờ bạn xác nhận', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) có sao kê {{statementNo}} của {{organizationName}}: doanh thu {{gross}}, thực nhận {{netPayable}}. Vui lòng xác nhận hoặc từ chối trước {{deadline}}, quá hạn hệ thống sẽ tự xác nhận.'),
    ('SETTLEMENT_STATEMENT_DISPUTED', 'IN_APP', 'Sao kê {{statementNo}} bị {{organizationName}} từ chối', 'Kế toán {{organizationName}} đã từ chối sao kê {{statementNo}} của kỳ {{runNo}} ({{period}}, phiên bản {{version}}) lúc {{disputedAt}}, kèm {{evidenceCount}} tệp đính kèm. Lý do: {{reason}}. Kỳ chưa thể trình duyệt cho đến khi sao kê được giải quyết.'),
    ('SETTLEMENT_STATEMENT_CONFIRMED', 'IN_APP', 'Sao kê {{statementNo}} đã được xác nhận ({{confirmedCount}}/{{totalCount}})', '{{actorLine}} sao kê {{statementNo}} của kỳ {{runNo}} ({{period}}, phiên bản {{version}}) lúc {{confirmedAt}}.{{commentLine}} Tiến độ: {{confirmedCount}}/{{totalCount}} sao kê đã được xác nhận.{{readyLine}}'),
    ('SETTLEMENT_STEP_APPROVED', 'IN_APP', 'Kỳ {{runNo}}: {{approverName}} đã duyệt cấp {{step}}', '{{approverName}} ({{approverOrg}}) đã duyệt kỳ {{runNo}} ({{period}}, phiên bản {{version}}) ở cấp {{step}} lúc {{decidedAt}}.{{commentLine}} {{statusLine}}'),
    ('TICKET_PURCHASED', 'IN_APP', 'Mua vé thành công: -{{amount}}', 'Đơn {{orderNo}} đã thanh toán {{amount}} từ ví lúc {{paidAt}}: {{items}}. Đã phát hành {{ticketCount}} vé, vé kỳ hạn được kích hoạt ở lần quét đầu tiên. Số dư còn lại: {{balance}}.'),
    ('TICKET_PURCHASED', 'EMAIL', 'Mua vé thành công: -{{amount}}', 'Đơn {{orderNo}} đã thanh toán {{amount}} từ ví lúc {{paidAt}}: {{items}}. Đã phát hành {{ticketCount}} vé, vé kỳ hạn được kích hoạt ở lần quét đầu tiên. Số dư còn lại: {{balance}}.'),
    ('TICKET_CANCELLED', 'IN_APP', 'Đã hủy vé {{productName}}', 'Vé {{ticketNo}} ({{productName}}, mua lúc {{purchasedAt}}) đã được hủy lúc {{cancelledAt}}.{{refundLine}}'),
    ('TICKET_CANCELLED', 'EMAIL', 'Đã hủy vé {{productName}}', 'Vé {{ticketNo}} ({{productName}}, mua lúc {{purchasedAt}}) đã được hủy lúc {{cancelledAt}}.{{refundLine}}'),
    ('WALLET_TOPUP_FAILED', 'IN_APP', 'Nạp ví không thành công: {{amount}}', 'Yêu cầu nạp {{amount}} lúc {{requestedAt}} không thành công: {{reason}}. Ví của bạn chưa bị trừ hay cộng tiền. Nếu ZaloPay đã thu tiền, hệ thống vẫn cộng vào ví khi nhận được xác nhận.'),
    ('WALLET_TOPUP_FAILED', 'EMAIL', 'Nạp ví không thành công: {{amount}}', 'Yêu cầu nạp {{amount}} lúc {{requestedAt}} không thành công: {{reason}}. Ví của bạn chưa bị trừ hay cộng tiền. Nếu ZaloPay đã thu tiền, hệ thống vẫn cộng vào ví khi nhận được xác nhận.'),
    ('SETTLEMENT_SUBMITTED', 'IN_APP', 'Kỳ {{runNo}} đã được trình duyệt', 'Kỳ {{runNo}} ({{period}}, phiên bản {{version}}) do {{makerName}} lập đã được trình duyệt lúc {{submittedAt}} và đang chờ duyệt cấp 1. Tổng doanh thu {{gross}}, thực chi {{netPayable}}.{{audienceLine}}'),
    ('SETTLEMENT_STATEMENT_DISPUTED', 'EMAIL', 'Sao kê {{statementNo}} bị {{organizationName}} từ chối', 'Kế toán {{organizationName}} đã từ chối sao kê {{statementNo}} của kỳ {{runNo}} ({{period}}, phiên bản {{version}}) lúc {{disputedAt}}, kèm {{evidenceCount}} tệp đính kèm. Lý do: {{reason}}. Kỳ chưa thể trình duyệt cho đến khi sao kê được giải quyết.'),
    ('IDENTITY_SUBMITTED', 'IN_APP', 'Hồ sơ định danh mới chờ duyệt: {{passengerName}}', 'Hành khách {{passengerName}} (CCCD {{idMask}}) đã gửi hồ sơ định danh lúc {{submittedAt}}, đang chờ bạn duyệt ở màn Duyệt danh tính.'),
    ('IDENTITY_SUBMITTED', 'EMAIL', 'Hồ sơ định danh mới chờ duyệt: {{passengerName}}', 'Hành khách {{passengerName}} (CCCD {{idMask}}) đã gửi hồ sơ định danh lúc {{submittedAt}}, đang chờ bạn duyệt ở màn Duyệt danh tính.'),
    ('ENTITLEMENT_SUBMITTED', 'IN_APP', 'Hồ sơ ưu đãi mới chờ duyệt: {{passengerName}}', 'Hành khách {{passengerName}} đã gửi hồ sơ ưu đãi {{entitlementName}} lúc {{submittedAt}}{{evidenceLine}}, đang chờ bạn duyệt ở màn Duyệt miễn giảm.'),
    ('ENTITLEMENT_SUBMITTED', 'EMAIL', 'Hồ sơ ưu đãi mới chờ duyệt: {{passengerName}}', 'Hành khách {{passengerName}} đã gửi hồ sơ ưu đãi {{entitlementName}} lúc {{submittedAt}}{{evidenceLine}}, đang chờ bạn duyệt ở màn Duyệt miễn giảm.'),
    ('IDENTITY_RECEIVED', 'IN_APP', 'Đã nhận hồ sơ định danh của bạn', 'Hệ thống đã nhận hồ sơ định danh (CCCD {{idMask}}) của bạn lúc {{submittedAt}}. Nhân viên sẽ duyệt hồ sơ và bạn sẽ nhận kết quả ngay tại đây.'),
    ('ENTITLEMENT_RECEIVED', 'IN_APP', 'Đã nhận hồ sơ ưu đãi {{entitlementName}} của bạn', 'Hệ thống đã nhận hồ sơ ưu đãi {{entitlementName}} của bạn lúc {{submittedAt}}{{evidenceLine}}. Nhân viên sẽ duyệt hồ sơ và bạn sẽ nhận kết quả ngay tại đây.');
