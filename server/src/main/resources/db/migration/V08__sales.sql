-- Sales. Source: docs/database/06-ticket-sales.md §4.2–§4.6.
-- SalesShiftId stays a column. tblSalesShift is not P0, so it has no foreign key.
-- SupplementOfTicketId is added after tblPassengerTicket exists.

create table tblTicketOrder (
    TicketOrderId uuid primary key,
    OrderNo varchar(30) not null,
    Channel varchar(15) not null,
    BuyerTransitAccountId uuid references tblTransitAccount (TransitAccountId),
    HolderPassengerId uuid references tblPassenger (PassengerId),
    SalesShiftId uuid,
    SoldByStaffId uuid references tblStaff (StaffId),
    Status varchar(20) not null, -- AWAITING_PAYMENT is longer than the varchar(15) in the column Note
    CurrencyCode char(3) not null,
    SubtotalVnd bigint not null,
    DiscountVnd bigint not null,
    TotalAmountVnd bigint not null,
    PaidAmountVnd bigint not null,
    PlacedAt timestamptz not null,
    PaidAt timestamptz,
    IssuedAt timestamptz,
    CancelledAt timestamptz,
    IdempotencyKey varchar(80) not null,
    Note varchar(300),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblTicketOrder_Channel check (Channel in ('APP', 'COUNTER', 'TVM', 'WEB')),
    constraint CK_tblTicketOrder_Status check (Status in (
        'DRAFT', 'AWAITING_PAYMENT', 'PAID', 'ISSUING', 'ISSUED', 'CANCELLED', 'REFUNDED', 'PARTIAL_REFUND'
    )),
    constraint CK_tblTicketOrder_Currency check (CurrencyCode = 'VND'),
    constraint CK_tblTicketOrder_Total check (TotalAmountVnd = SubtotalVnd - DiscountVnd),
    constraint CK_tblTicketOrder_Paid check (PaidAmountVnd <= TotalAmountVnd),
    constraint UX_tblTicketOrder_No unique (OrderNo),
    constraint UX_tblTicketOrder_Idempotency unique (IdempotencyKey)
);

create index IX_tblTicketOrder_Buyer on tblTicketOrder (BuyerTransitAccountId);
create index IX_tblTicketOrder_Holder on tblTicketOrder (HolderPassengerId);

create table tblTicketOrderLine (
    TicketOrderLineId bigint generated always as identity primary key,
    TicketOrderId uuid not null references tblTicketOrder (TicketOrderId),
    LineNo smallint not null,
    TicketProductId integer not null references tblTicketProduct (TicketProductId),
    TicketPriceId integer references tblTicketPrice (TicketPriceId),
    RiderClassApplied varchar(10) not null,
    Quantity smallint not null,
    UnitPriceVnd bigint not null,
    LineAmountVnd bigint not null,
    ScopeRouteId integer references tblRoute (RouteId),
    OriginStopId integer references tblStop (StopId),
    DestinationStopId integer references tblStop (StopId),
    PassengerEntitlementId uuid references tblPassengerEntitlement (PassengerEntitlementId),
    SupplementOfTicketId uuid,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblTicketOrderLine_Class check (RiderClassApplied in ('STANDARD', 'PRIORITY', 'FREE')),
    constraint CK_tblTicketOrderLine_Quantity check (Quantity > 0),
    constraint CK_tblTicketOrderLine_Amount check (LineAmountVnd = Quantity * UnitPriceVnd),
    constraint UX_tblTicketOrderLine_No unique (TicketOrderId, LineNo)
);

create index IX_tblTicketOrderLine_Order on tblTicketOrderLine (TicketOrderId);
create index IX_tblTicketOrderLine_Product on tblTicketOrderLine (TicketProductId);

create table tblPassengerTicket (
    PassengerTicketId uuid primary key,
    TicketNo varchar(30) not null,
    TicketOrderLineId bigint references tblTicketOrderLine (TicketOrderLineId),
    TicketProductId integer not null references tblTicketProduct (TicketProductId),
    TransitAccountId uuid references tblTransitAccount (TransitAccountId),
    PassengerId uuid references tblPassenger (PassengerId),
    FareMediumId uuid references tblFareMedium (FareMediumId),
    RiderClassApplied varchar(10) not null,
    PricePaidVnd bigint not null,
    ScopeRouteId integer references tblRoute (RouteId),
    OriginStopId integer references tblStop (StopId),
    DestinationStopId integer references tblStop (StopId),
    SupplementOfTicketId uuid references tblPassengerTicket (PassengerTicketId),
    Status varchar(15) not null,
    PurchasedAt timestamptz not null,
    ActivatedAt timestamptz,
    ValidFrom timestamptz,
    ValidTo timestamptz,
    AllocationStatus varchar(20) not null,
    AllocationWindowStart date,
    AllocationWindowEnd date,
    LegalDocumentId integer,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblPassengerTicket_Class check (RiderClassApplied in ('STANDARD', 'PRIORITY', 'FREE')),
    constraint CK_tblPassengerTicket_Status check (Status in (
        'ISSUED', 'ACTIVE', 'EXHAUSTED', 'EXPIRED', 'CANCELLED', 'REFUNDED'
    )),
    constraint CK_tblPassengerTicket_Allocation check (AllocationStatus in (
        'NOT_REQUIRED', 'PENDING', 'PROVISIONAL', 'FINALIZED', 'UNALLOCATED'
    )),
    constraint UX_tblPassengerTicket_No unique (TicketNo)
);

create index IX_tblPassengerTicket_Line on tblPassengerTicket (TicketOrderLineId);
create index IX_tblPassengerTicket_Account on tblPassengerTicket (TransitAccountId);
create index IX_tblPassengerTicket_Product on tblPassengerTicket (TicketProductId);
create unique index UX_tblPassengerTicket_Supplement
    on tblPassengerTicket (SupplementOfTicketId)
    where SupplementOfTicketId is not null;

alter table tblTicketOrderLine
    add constraint FK_tblTicketOrderLine_Supplement
    foreign key (SupplementOfTicketId) references tblPassengerTicket (PassengerTicketId);

create index IX_tblTicketOrderLine_Supplement on tblTicketOrderLine (SupplementOfTicketId);

-- Source: docs/database/06-ticket-sales.md §4.4. Holder and route follow the product flags.
create function unipass_passenger_ticket_product()
returns trigger
language plpgsql
as $$
declare
    needs_holder boolean;
    needs_route boolean;
begin
    select RequiresIdentifiedHolder, RequiresScopeRoute
      into needs_holder, needs_route
      from tblTicketProduct
     where TicketProductId = new.TicketProductId;

    if needs_holder and new.TransitAccountId is null then
        raise exception 'this product requires an identified holder';
    end if;
    if needs_route and new.ScopeRouteId is null then
        raise exception 'this product requires a scope route';
    end if;
    return new;
end;
$$;

create trigger TRG_tblPassengerTicket_Product
before insert or update on tblPassengerTicket
for each row
execute function unipass_passenger_ticket_product();

create table tblPayment (
    PaymentId uuid primary key,
    TicketOrderId uuid references tblTicketOrder (TicketOrderId),
    TransitAccountId uuid references tblTransitAccount (TransitAccountId),
    Purpose varchar(20) not null,
    Method varchar(20) not null,
    Direction char(2) not null,
    AmountVnd bigint not null,
    Status varchar(15) not null,
    ProviderCode varchar(30),
    ProviderTxnId varchar(80),
    ProviderPayload jsonb,
    CollectedByOrganizationId integer references tblOrganization (OrganizationId),
    SalesShiftId uuid,
    PaidAt timestamptz,
    FailureCode varchar,
    FailureMessage varchar,
    LedgerEntryId bigint,
    LedgerBusinessDate date,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblPayment_Purpose check (Purpose in ('TICKET_PURCHASE', 'WALLET_TOPUP', 'SUPPLEMENT', 'REFUND')),
    constraint CK_tblPayment_Method check (Method in ('WALLET', 'PAYMENT_GATEWAY', 'CASH', 'BANK_CARD_EMV', 'BANK_TRANSFER')),
    constraint CK_tblPayment_Direction check (Direction in ('IN', 'OUT')),
    constraint CK_tblPayment_Amount check (AmountVnd > 0),
    constraint CK_tblPayment_Status check (Status in (
        'PENDING', 'AUTHORIZED', 'SUCCEEDED', 'FAILED', 'CANCELLED', 'REFUNDED'
    )),
    constraint CK_tblPayment_Cash check (
        Method <> 'CASH' or (CollectedByOrganizationId is not null and SalesShiftId is not null)
    )
);

create index IX_tblPayment_Order on tblPayment (TicketOrderId);
create index IX_tblPayment_Account on tblPayment (TransitAccountId);
create unique index UX_tblPayment_Provider
    on tblPayment (ProviderCode, ProviderTxnId)
    where ProviderCode is not null and ProviderTxnId is not null;

create table tblPhysicalCardRequest (
    PhysicalCardRequestId uuid primary key,
    RequestNo varchar(30) not null,
    Channel varchar(10) not null,
    PassengerId uuid references tblPassenger (PassengerId),
    PhoneNumber varchar(20) not null,
    IdNumberHash bytea not null,
    PhotoFrontKey varchar(300) not null,
    PhotoBackKey varchar(300) not null,
    PortraitKey varchar(300) not null,
    RequestedClass varchar(10) not null,
    PassengerEntitlementId uuid references tblPassengerEntitlement (PassengerEntitlementId),
    DeliveryMethod varchar(15) not null, -- PICKUP_KIM_MA is longer than the varchar(12) in the column Note
    DeliveryAddress varchar(300),
    TicketOrderId uuid references tblTicketOrder (TicketOrderId),
    Status varchar(15) not null,
    FareMediumId uuid references tblFareMedium (FareMediumId),
    SubmittedAt timestamptz not null,
    ActivatedAt timestamptz,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblPhysicalCardRequest_Channel check (Channel in ('WEB', 'COUNTER')),
    constraint CK_tblPhysicalCardRequest_Class check (RequestedClass in ('STANDARD', 'PRIORITY', 'FREE')),
    constraint CK_tblPhysicalCardRequest_Delivery check (DeliveryMethod in ('COURIER', 'PICKUP_KIM_MA')),
    constraint CK_tblPhysicalCardRequest_Address check (
        DeliveryMethod <> 'COURIER' or DeliveryAddress is not null
    ),
    constraint CK_tblPhysicalCardRequest_Status check (Status in (
        'SUBMITTED', 'APPROVED', 'REJECTED', 'PRODUCING', 'SHIPPED', 'READY_PICKUP', 'ACTIVATED'
    )),
    constraint UX_tblPhysicalCardRequest_No unique (RequestNo)
);

create index IX_tblPhysicalCardRequest_Passenger on tblPhysicalCardRequest (PassengerId);
create index IX_tblPhysicalCardRequest_Idhash on tblPhysicalCardRequest (IdNumberHash);
