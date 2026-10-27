-- UNI-23: legal documents, transport modes, and the seed for the three multimodal tickets.
-- Source: docs/database/04-fare-product-catalog.md §4.1, §4.2, §4.4, §4.5, §5; docs/database/02-organization-network.md §4.3;
-- docs/database/can-cu-qd-3316.md; .vibe/UNI-23/SPECS.md Q1, Q2, Q3, Q5, Q6, Q7, Q8, Q9.
-- V03 and V06 say tblTransportMode and tblLegalDocument are not P0. UNI-23 Q1 and Q3 add both. Those files stay as applied.
-- Only tblFareRule gets a ModeId foreign key (Q8). The ModeId columns of V03, V10 and V11 stay without one.

-- Legal basis of every fare and price row. Source: 04 §4.1.
create table tblLegalDocument (
    LegalDocumentId integer generated always as identity primary key,
    DocumentCode varchar(40) not null,
    DocumentNo varchar(60),
    Title varchar(300) not null,
    IssuingBody varchar(150) not null,
    SignedDate date,
    EffectiveDate date,
    DocumentStatus varchar(12) not null,
    FileKey varchar(300),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblLegalDocument_Status check (DocumentStatus in ('DRAFT', 'OFFICIAL', 'SUPERSEDED')),
    constraint UX_tblLegalDocument_Code unique (DocumentCode)
);

-- Top-level transport mode; the mode picks the fare formula. Source: 02 §4.3. Ids are fixed by hand (Q3).
create table tblTransportMode (
    ModeId smallint primary key,
    ModeCode varchar(10) not null,
    ModeName varchar(50) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblTransportMode_Code unique (ModeCode)
);

-- Foreign keys from the fare tables of V06. ON DELETE RESTRICT, source: 04 §5. Each foreign key gets an index.
alter table tblFareRule
    add constraint FK_tblFareRule_Mode foreign key (ModeId) references tblTransportMode (ModeId) on delete restrict,
    add constraint FK_tblFareRule_LegalDocument foreign key (LegalDocumentId) references tblLegalDocument (LegalDocumentId) on delete restrict;
alter table tblTicketPrice
    add constraint FK_tblTicketPrice_LegalDocument foreign key (LegalDocumentId) references tblLegalDocument (LegalDocumentId) on delete restrict;

create index IX_tblFareRule_Mode on tblFareRule (ModeId);
create index IX_tblFareRule_LegalDocument on tblFareRule (LegalDocumentId);
create index IX_tblTicketPrice_LegalDocument on tblTicketPrice (LegalDocumentId);

-- Two legal documents (Q7 = a). Source: can-cu-qd-3316.md §1; 04 §4.1. Both OFFICIAL, effective from the signing date.
insert into tblLegalDocument (DocumentCode, DocumentNo, Title, IssuingBody, SignedDate, EffectiveDate, DocumentStatus,
                              CreatedBy, UpdatedBy)
select v.DocumentCode, v.DocumentNo, v.Title, 'UBND Thành phố Hà Nội', v.SignedDate, v.SignedDate, 'OFFICIAL',
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    ('QD_VE_LIEN_THONG_2025', '3316/QĐ-UBND',
     'Về việc ban hành phương án vé liên thông đa phương thức cho hệ thống vận tải hành khách công cộng',
     date '2025-06-27'),
    ('QD_DINH_CHINH_3316_2025', '3553/QĐ-UBND',
     'Về việc đính chính nội dung tại Quyết định số 3316/QĐ-UBND ngày 27/6/2025 của UBND Thành phố',
     date '2025-06-30')
) as v (DocumentCode, DocumentNo, Title, SignedDate);

-- BUS = 1 and METRO = 2 (Q3). Names: Q8. Source: 02 §4.3.
insert into tblTransportMode (ModeId, ModeCode, ModeName, CreatedBy, UpdatedBy)
select v.ModeId, v.ModeCode, v.ModeName,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    (1, 'BUS', 'Xe buýt'),
    (2, 'METRO', 'Đường sắt đô thị')
) as v (ModeId, ModeCode, ModeName);

-- Four fare rules (Q2 = a): bus 3,000 + 450/km, metro 8,000 + 850/km. Status ACTIVE (Q5 = a), basis QĐ 3316 (Q6), open-ended from 2025-06-27 (Q9).
-- Electronic: board to alight, no rounding. Cash: rounded up to 1,000 VND; bus to the end of the route, metro by station pair.
-- Source: 04 §1, §4.2; srs-04 UP-FARE-02, UP-FARE-03, Q6.
insert into tblFareRule (FareRuleCode, ModeId, PaymentClass, BaseFareVnd, PerKmVnd, DistanceBasis, RoundingMode, RoundingUnitVnd,
                         ValidDuring, LegalDocumentId, Status, CreatedBy, UpdatedBy)
select v.FareRuleCode, m.ModeId, v.PaymentClass, v.BaseFareVnd, v.PerKmVnd, v.DistanceBasis, v.RoundingMode, v.RoundingUnitVnd,
       daterange(date '2025-06-27', null), d.LegalDocumentId, 'ACTIVE',
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    ('BUS_ELECTRONIC_2025', 'BUS', 'ELECTRONIC', 3000, 450, 'BOARD_TO_ALIGHT', 'NONE', 1),
    ('BUS_CASH_2025', 'BUS', 'CASH', 3000, 450, 'BOARD_TO_TERMINAL', 'CEIL', 1000),
    ('METRO_ELECTRONIC_2025', 'METRO', 'ELECTRONIC', 8000, 850, 'BOARD_TO_ALIGHT', 'NONE', 1),
    ('METRO_CASH_2025', 'METRO', 'CASH', 8000, 850, 'BOARD_TO_ALIGHT', 'CEIL', 1000)
) as v (FareRuleCode, ModeCode, PaymentClass, BaseFareVnd, PerKmVnd, DistanceBasis, RoundingMode, RoundingUnitVnd)
join tblTransportMode m on m.ModeCode = v.ModeCode
cross join (select LegalDocumentId from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025') as d;

-- Three multimodal time passes. Source: 04 §4.4 ("Seed bài toán chỉ ba sản phẩm"); task: ValidityDays 1, 7, 30.
-- Only the month pass allows the priority price (04 §4.4). All three are split by PRORATA_DTI.
insert into tblTicketProduct (ProductCode, ProductGroup, CoverageScope, DurationUnit, DurationValue, ValidityDays, ActivationPolicy,
                              RequiresScopeRoute, RequiresIdentifiedHolder, AllowsPriorityPrice, AllocationMethod, IsActive,
                              CreatedBy, UpdatedBy)
select v.ProductCode, 'TIME_PASS', 'MULTIMODAL', v.DurationUnit, 1, v.ValidityDays, 'ON_FIRST_USE',
       false, true, v.AllowsPriorityPrice, 'PRORATA_DTI', true,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    ('MULTI_DAY', 'DAY', 1, false),
    ('MULTI_WEEK', 'WEEK', 7, false),
    ('MULTI_MONTH', 'MONTH', 30, true)
) as v (ProductCode, DurationUnit, ValidityDays, AllowsPriorityPrice);

-- Four prices: day 50,000, week 200,000, month 500,000 standard and 250,000 priority. Basis QĐ 3316, open-ended from 2025-06-27 (Q6, Q9).
-- Source: 04 §4.5; can-cu-qd-3316.md (scope of the problem).
insert into tblTicketPrice (TicketProductId, RiderClass, PriceVnd, ValidDuring, LegalDocumentId, CreatedBy, UpdatedBy)
select p.TicketProductId, v.RiderClass, v.PriceVnd, daterange(date '2025-06-27', null), d.LegalDocumentId,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    ('MULTI_DAY', 'STANDARD', 50000),
    ('MULTI_WEEK', 'STANDARD', 200000),
    ('MULTI_MONTH', 'STANDARD', 500000),
    ('MULTI_MONTH', 'PRIORITY', 250000)
) as v (ProductCode, RiderClass, PriceVnd)
join tblTicketProduct p on p.ProductCode = v.ProductCode
cross join (select LegalDocumentId from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025') as d;
