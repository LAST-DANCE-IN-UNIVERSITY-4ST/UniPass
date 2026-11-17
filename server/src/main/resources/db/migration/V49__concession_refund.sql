-- UNI-90: refund of the price difference when a concession is approved after a month pass was bought.
-- Source: .vibe/UNI-90/SPECS.md sections 4b and 4c (approve 1 of 17/11/2026); docs/database/06-ticket-sales.md change log.
-- 1. tblPassengerTicket gets RefundedVnd and RefundEffectiveFrom (columns added only). PostgreSQL appends a new column after
--    CreatedBy and UpdatedBy, so DeletedAt, CreatedBy and UpdatedBy are moved back to the end of the table (rule of V48).
-- 2. tblConcessionRefundReceipt (one per approval) and tblConcessionRefundLine (one per ticket) hold the refund bill.
-- 3. Two notification templates TICKET_CONCESSION_REFUND (IN_APP and EMAIL).

alter table tblPassengerTicket add column RefundedVnd bigint not null default 0;
alter table tblPassengerTicket add column RefundEffectiveFrom date;
alter table tblPassengerTicket add constraint CK_tblPassengerTicket_Refunded check (RefundedVnd >= 0 and RefundedVnd <= PricePaidVnd);

do $$
declare
    relid oid := 'tblpassengerticket'::regclass;
    col text;
    attnums smallint[];
    col_type text;
    col_notnull boolean;
    col_default text;
    saved text[] := '{}';
    stmt text;
begin
    select array_agg(a.attnum) into attnums
    from pg_attribute a
    where a.attrelid = relid and a.attname in ('deletedat', 'createdby', 'updatedby') and not a.attisdropped;

    for stmt in
        select 'alter table tblPassengerTicket add constraint ' || quote_ident(k.conname) || ' ' || pg_get_constraintdef(k.oid)
        from pg_constraint k
        where k.conrelid = relid and k.conkey && attnums
    loop
        saved := saved || stmt;
    end loop;
    for stmt in
        select pg_get_indexdef(i.indexrelid)
        from pg_index i
        where i.indrelid = relid and i.indkey::int2[] && attnums
          and not exists (select 1 from pg_constraint k where k.conindid = i.indexrelid)
    loop
        saved := saved || stmt;
    end loop;

    alter table tblPassengerTicket disable trigger user;
    foreach col in array array['deletedat', 'createdby', 'updatedby']
    loop
        select format_type(a.atttypid, a.atttypmod), a.attnotnull, pg_get_expr(d.adbin, d.adrelid)
          into col_type, col_notnull, col_default
        from pg_attribute a
        left join pg_attrdef d on d.adrelid = a.attrelid and d.adnum = a.attnum
        where a.attrelid = relid and a.attname = col and not a.attisdropped;
        execute format('alter table tblPassengerTicket add column %I %s', col || '_moved', col_type);
        execute format('update tblPassengerTicket set %I = %I', col || '_moved', col);
        set constraints all immediate;
        execute format('alter table tblPassengerTicket drop column %I', col);
        execute format('alter table tblPassengerTicket rename column %I to %I', col || '_moved', col);
        if col_notnull then
            execute format('alter table tblPassengerTicket alter column %I set not null', col);
        end if;
        if col_default is not null then
            execute format('alter table tblPassengerTicket alter column %I set default %s', col, col_default);
        end if;
    end loop;
    alter table tblPassengerTicket enable trigger user;

    foreach stmt in array saved
    loop
        execute stmt;
    end loop;
end
$$;

create sequence SEQ_ConcessionRefundReceiptNo;

create table tblConcessionRefundReceipt (
    ConcessionRefundReceiptId uuid primary key,
    ReceiptNo varchar(30) not null,
    PassengerId uuid not null references tblPassenger (PassengerId),
    TransitAccountId uuid not null references tblTransitAccount (TransitAccountId),
    PassengerEntitlementId uuid not null references tblPassengerEntitlement (PassengerEntitlementId),
    TotalRefundVnd bigint not null,
    BalanceAfterVnd bigint not null,
    ApprovedAt timestamptz not null,
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint UX_tblConcessionRefundReceipt_No unique (ReceiptNo),
    constraint UX_tblConcessionRefundReceipt_Entitlement unique (PassengerEntitlementId),
    constraint CK_tblConcessionRefundReceipt_Total check (TotalRefundVnd > 0)
);

create index IX_tblConcessionRefundReceipt_Passenger on tblConcessionRefundReceipt (PassengerId, ApprovedAt desc);
create index IX_tblConcessionRefundReceipt_Account on tblConcessionRefundReceipt (TransitAccountId);

create table tblConcessionRefundLine (
    ConcessionRefundLineId bigint generated always as identity primary key,
    ConcessionRefundReceiptId uuid not null references tblConcessionRefundReceipt (ConcessionRefundReceiptId),
    PassengerEntitlementId uuid not null references tblPassengerEntitlement (PassengerEntitlementId),
    PassengerTicketId uuid not null references tblPassengerTicket (PassengerTicketId),
    PaymentId uuid references tblPayment (PaymentId),
    LineNo smallint not null,
    StandardPriceVnd bigint not null,
    ConcessionPriceVnd bigint not null,
    DifferenceVnd bigint not null,
    ValidityDays smallint not null,
    RefundDays smallint not null,
    EffectiveFrom date not null,
    RefundVnd bigint not null,
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint UX_tblConcessionRefundLine_Ticket unique (PassengerTicketId, PassengerEntitlementId),
    constraint CK_tblConcessionRefundLine_Amounts check (
        RefundVnd > 0 and DifferenceVnd >= RefundVnd and StandardPriceVnd >= ConcessionPriceVnd and ConcessionPriceVnd >= 0)
);

create index IX_tblConcessionRefundLine_Receipt on tblConcessionRefundLine (ConcessionRefundReceiptId);
create index IX_tblConcessionRefundLine_Entitlement on tblConcessionRefundLine (PassengerEntitlementId);
create index IX_tblConcessionRefundLine_Payment on tblConcessionRefundLine (PaymentId);

insert into tblNotificationTemplate (TemplateCode, Channel, TitleTemplate, BodyTemplate) values
    ('TICKET_CONCESSION_REFUND', 'IN_APP', 'Hoàn tiền chênh lệch vé tháng: +{{amount}}',
     'Hồ sơ miễn giảm {{entitlementName}} của bạn đã được duyệt lúc {{approvedAt}}. UniPass đã hoàn {{amount}} vào ví cho {{ticketCount}} vé tháng bạn mua trước đó (hóa đơn {{receiptNo}}). Số dư hiện tại: {{balance}}. Bấm để xem hóa đơn hoàn tiền.'),
    ('TICKET_CONCESSION_REFUND', 'EMAIL', '[UniPass] Hoàn tiền chênh lệch vé tháng: {{amount}} (hóa đơn {{receiptNo}})',
     'Hồ sơ miễn giảm {{entitlementName}} của bạn đã được duyệt lúc {{approvedAt}}. UniPass đã hoàn {{amount}} vào ví cho {{ticketCount}} vé tháng bạn mua trước đó (hóa đơn {{receiptNo}}). Số dư hiện tại: {{balance}}.');
