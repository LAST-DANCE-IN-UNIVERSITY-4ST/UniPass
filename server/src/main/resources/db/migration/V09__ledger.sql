-- Append-only ledger. Partitioning is designed and not built, so the primary key
-- stays composite without PARTITION BY.
-- Source: docs/database/05-account-wallet.md §4.5 and docs/database/README.md §4 class F.
-- RideId and RideAdjustmentId have no foreign key: fact-to-fact, and tblRideAdjustment is not P0.

create table tblLedgerEntry (
    LedgerEntryId bigint generated always as identity,
    BusinessDate date not null,
    PostedAt timestamptz not null,
    TransitAccountId uuid not null references tblTransitAccount (TransitAccountId),
    EntryType varchar(24) not null,
    Direction char(2) not null,
    AmountVnd bigint not null,
    BalanceAfterVnd bigint not null,
    RideId bigint,
    RideBusinessDate date,
    TicketOrderId uuid references tblTicketOrder (TicketOrderId),
    PaymentId uuid references tblPayment (PaymentId),
    RideAdjustmentId uuid,
    ReversalOfLedgerEntryId bigint,
    ReversalOfBusinessDate date,
    CreatedAt timestamptz not null default now(),
    primary key (LedgerEntryId, BusinessDate),
    constraint CK_tblLedgerEntry_Type check (EntryType in (
        'TOPUP', 'TICKET_PURCHASE', 'FARE_HOLD', 'FARE_RELEASE', 'FARE_CHARGE',
        'SUPPLEMENT_CHARGE', 'REFUND', 'ADJUSTMENT', 'REVERSAL'
    )),
    constraint CK_tblLedgerEntry_Direction check (Direction in ('CR', 'DR')),
    constraint CK_tblLedgerEntry_Amount check (AmountVnd > 0),
    constraint CK_tblLedgerEntry_Source check (
        num_nonnulls(RideId, TicketOrderId, PaymentId, RideAdjustmentId) = 1
    )
);

create index IX_tblLedgerEntry_Account_Posted on tblLedgerEntry (TransitAccountId, PostedAt desc);
create index IX_tblLedgerEntry_Posted on tblLedgerEntry using brin (PostedAt);
create index IX_tblLedgerEntry_Order on tblLedgerEntry (TicketOrderId);
create index IX_tblLedgerEntry_Payment on tblLedgerEntry (PaymentId);

create function unipass_reject_ledger_mutation()
returns trigger
language plpgsql
as $$
begin
    raise exception 'tblledgerentry is append-only';
end;
$$;

create trigger TRG_tblLedgerEntry_Append_Only
before update or delete on tblLedgerEntry
for each row
execute function unipass_reject_ledger_mutation();
