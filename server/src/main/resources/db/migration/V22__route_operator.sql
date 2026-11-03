-- P0 tblRouteOperator (UNI-58 Q1 a, UNI-59 Q6). Source: docs/database/02-organization-network.md §4.5.
-- New migration only; V03 is not edited.

create table tblRouteOperator (
    RouteId integer not null references tblRoute (RouteId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    ValidFrom date not null,
    ValidTo date,
    ShareRatio numeric(5, 4) not null,
    OperatorRole varchar(15) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    primary key (RouteId, OrganizationId, ValidFrom),
    constraint CK_tblRouteOperator_Share check (ShareRatio > 0 and ShareRatio <= 1),
    constraint CK_tblRouteOperator_Role check (OperatorRole in ('PRIMARY', 'CO_OPERATOR'))
);

create index IX_tblRouteOperator_Org on tblRouteOperator (OrganizationId);
create index IX_tblRouteOperator_Route_Valid on tblRouteOperator (RouteId, ValidFrom, ValidTo);
