-- UNI-75 Q8: a wallet PIN, 1-1 with tblTransitAccount, checked before a top-up (MoMo-style). New table, nothing
-- dropped, renamed or moved. Source: .vibe/UNI-75/SPECS.md Q8; docs/database/05-account-wallet.md (no prior PIN table).

create table tblWalletPin (
    TransitAccountId uuid primary key references tblTransitAccount (TransitAccountId),
    PinHash varchar(100) not null,
    PinSetAt timestamptz not null,
    FailedAttempts smallint not null default 0,
    LockedUntil timestamptz null,
    UpdatedAt timestamptz not null default now(),
    RowVersion int not null default 0,
    constraint CK_tblWalletPin_FailedAttempts check (FailedAttempts >= 0)
);
