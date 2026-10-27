-- Passenger P0. Source: docs/database/03-passenger-identity-entitlement.md §4.1, §4.2, §4.4, §4.5.
-- Columns Gender/Phone/Email/PreferredLanguage kept for UNI-13 Passenger entity (HEAD).
-- EMAIL_OTP in VerificationLevel from UNI-13 V15 / UNI-11 Q41.

create table tblPassenger (
    PassengerId uuid primary key,
    UserAccountId uuid references tblUserAccount (UserAccountId),
    FullName varchar(150) not null,
    DateOfBirth date,
    Gender varchar(10),
    PhoneNumberEnc bytea,
    PhoneHash bytea,
    Email varchar(150),
    VerificationLevel varchar(20) not null,
    Status varchar(10) not null,
    PreferredLanguage varchar(5) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblPassenger_Verification check (VerificationLevel in (
        'NONE', 'EMAIL_OTP', 'PHONE_OTP', 'EKYC_ID', 'COUNTER_VERIFIED'
    )),
    constraint CK_tblPassenger_Status check (Status in ('ACTIVE', 'SUSPENDED', 'CLOSED'))
);

create unique index UX_tblPassenger_UserAccount on tblPassenger (UserAccountId) where UserAccountId is not null;
create index IX_tblPassenger_PhoneHash on tblPassenger (PhoneHash);

create table tblPassengerIdentity (
    PassengerIdentityId bigint generated always as identity primary key,
    PassengerId uuid not null references tblPassenger (PassengerId),
    IdentityType varchar(12) not null,
    IdNumberHash bytea not null,
    IdNumberLast4 char(4) not null,
    IsPrimary boolean not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblPassengerIdentity_Type check (IdentityType in (
        'CCCD', 'CMND', 'PASSPORT', 'BIRTH_CERT', 'OTHER'
    )),
    constraint UX_tblPassengerIdentity_Hash unique (IdentityType, IdNumberHash)
);

create index IX_tblPassengerIdentity_Passenger on tblPassengerIdentity (PassengerId);
create unique index UX_tblPassengerIdentity_Primary on tblPassengerIdentity (PassengerId) where IsPrimary;

create table tblEntitlementType (
    EntitlementTypeId smallint generated always as identity primary key,
    EntitlementCode varchar(30) not null,
    EntitlementName varchar(150) not null,
    EntitlementClass varchar(10) not null,
    AutoDerivedFromDob boolean not null,
    MinAgeYears smallint,
    MaxAgeYears smallint,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblEntitlementType_Class check (EntitlementClass in ('FREE', 'PRIORITY')),
    constraint UX_tblEntitlementType_Code unique (EntitlementCode)
);

create table tblPassengerEntitlement (
    PassengerEntitlementId uuid primary key,
    PassengerId uuid not null references tblPassenger (PassengerId),
    EntitlementTypeId smallint not null references tblEntitlementType (EntitlementTypeId),
    ApprovalStatus varchar(10) not null,
    ValidFrom date not null,
    ValidTo date,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblPassengerEntitlement_Status check (ApprovalStatus in (
        'PENDING', 'APPROVED', 'REJECTED', 'REVOKED', 'EXPIRED'
    )),
    constraint EX_tblPassengerEntitlement_Overlap exclude using gist (
        PassengerId with =,
        EntitlementTypeId with =,
        daterange(ValidFrom, ValidTo, '[)') with &&
    ) where (ApprovalStatus = 'APPROVED')
);

create index IX_tblPassengerEntitlement_Passenger on tblPassengerEntitlement (PassengerId);
create index IX_tblPassengerEntitlement_Type on tblPassengerEntitlement (EntitlementTypeId);
