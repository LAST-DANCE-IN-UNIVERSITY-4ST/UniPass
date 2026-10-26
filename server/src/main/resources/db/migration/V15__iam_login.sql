-- UNI-13 login tables. Source: docs/database/01-iam-rbac.md §4.5; docs/database/03-passenger-identity-entitlement.md §4.1.
-- UX_tblUserAccount_LoginIdentifier of V02 stays: one email, one account across the system (01 §4.1, srs-01 UP-IAM-26, Q80).

-- One EMAIL_OTP factor per account holds the pending code. Source: 01 §4.5, srs-01 UP-IAM-22.
create table tblMfaFactor (
    MfaFactorId uuid primary key,
    UserAccountId uuid not null references tblUserAccount (UserAccountId) on delete cascade,
    FactorType varchar(15) not null,
    SecretEnc bytea,
    Destination varchar(150),
    IsVerified boolean not null default false,
    OtpPurpose varchar(20),
    OtpHash varchar(255),
    OtpExpiresAt timestamptz,
    OtpFailedCount smallint not null default 0,
    OtpSentAt timestamptz,
    OtpSendCount smallint not null default 0,
    OtpSendWindowStartAt timestamptz,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblMfaFactor_FactorType check (FactorType in ('TOTP', 'SMS_OTP', 'EMAIL_OTP')),
    constraint CK_tblMfaFactor_OtpExpiry check ((OtpHash is null) = (OtpExpiresAt is null)),
    constraint CK_tblMfaFactor_OtpPurposeSet check ((OtpHash is null) = (OtpPurpose is null)),
    constraint CK_tblMfaFactor_OtpPurpose check (OtpPurpose in ('REGISTER', 'LOGIN', 'RESET_PASSWORD')),
    constraint UX_tblMfaFactor_UserFactor unique (UserAccountId, FactorType)
);

create index IX_tblMfaFactor_UserAccount on tblMfaFactor (UserAccountId);

-- A passenger who verified the email at sign-up. Source: 03 §4.1, UNI-11 Q41.
alter table tblPassenger drop constraint CK_tblPassenger_Verification;
alter table tblPassenger add constraint CK_tblPassenger_Verification
    check (VerificationLevel in ('NONE', 'EMAIL_OTP', 'PHONE_OTP', 'EKYC_ID', 'COUNTER_VERIFIED'));

grant select, insert, update, delete on tblMfaFactor to unipass_app;
