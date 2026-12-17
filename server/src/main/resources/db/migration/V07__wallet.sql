-- Wallet accounts and fare media. The ledger is created after sales.
-- Source: docs/database/05-account-wallet.md §4.1–§4.3.

create table tblTransitAccount (
    TransitAccountId uuid primary key,
    PassengerId uuid references tblPassenger (PassengerId),
    AccountType varchar(15) not null,
    Status varchar(10) not null,
    OpenedAt timestamptz not null,
    ClosedAt timestamptz,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblTransitAccount_Type check (AccountType in ('STORED_VALUE', 'OPEN_LOOP_CARD')),
    constraint CK_tblTransitAccount_Status check (Status in ('ACTIVE', 'SUSPENDED', 'CLOSED'))
);

create index IX_tblTransitAccount_Passenger on tblTransitAccount (PassengerId);
create unique index UX_tblTransitAccount_Open
    on tblTransitAccount (PassengerId, AccountType)
    where Status <> 'CLOSED' and PassengerId is not null;

create table tblAccountBalance (
    TransitAccountId uuid primary key references tblTransitAccount (TransitAccountId),
    BalanceVnd bigint not null,
    OverdraftLimitVnd bigint not null,
    LastLedgerEntryId bigint,
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    constraint CK_tblAccountBalance_Floor check (BalanceVnd >= -OverdraftLimitVnd)
);

create table tblFareMedium (
    FareMediumId uuid primary key,
    TransitAccountId uuid references tblTransitAccount (TransitAccountId),
    MediumType varchar(15) not null,
    TokenHash bytea not null,
    TokenLast4 varchar(4),
    KeyRef varchar(80),
    Status varchar(10) not null,
    IssuedAt timestamptz not null,
    ExpiresAt timestamptz,
    IssuedByOrganizationId integer references tblOrganization (OrganizationId),
    BlockedAt timestamptz,
    BlockReason varchar(200),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblFareMedium_Type check (MediumType in (
        'APP_QR', 'NFC_CARD', 'CCCD_CHIP', 'BANK_CARD_EMV', 'PAPER_QR_TICKET', 'STAMP_QR'
    )),
    constraint CK_tblFareMedium_Status check (Status in ('ACTIVE', 'BLOCKED', 'LOST', 'EXPIRED')),
    constraint UX_tblFareMedium_Token unique (MediumType, TokenHash)
);

create index IX_tblFareMedium_Account on tblFareMedium (TransitAccountId);

-- One active virtual or physical card per identified account.
-- Source: docs/database/05-account-wallet.md §4.3 and docs/database/00-danh-gia-va-pham-vi.md §1.
create unique index UX_tblFareMedium_One_Active_Card
    on tblFareMedium (TransitAccountId)
    where Status = 'ACTIVE' and MediumType in ('APP_QR', 'NFC_CARD') and TransitAccountId is not null;
