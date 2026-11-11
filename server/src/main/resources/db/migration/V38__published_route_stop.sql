-- Stops of a published bus route, in the order of one direction. Display only.
-- Not tblStop and not used by the fare formula.
-- Source: docs/database/02-organization-network.md §7, 2026-11-11.
-- Filled by seed/transerco-route-stops.json (OpenStreetMap Hanoibus, 2026-10-18).

create table tblPublishedRouteStop (
    PublishedRouteStopId integer generated always as identity primary key,
    RouteServiceWindowId integer not null references tblRouteServiceWindow (RouteServiceWindowId),
    DirectionCode varchar(1) not null,
    SortOrder smallint not null,
    StopName varchar(200) not null,
    Latitude numeric(9, 6) not null,
    Longitude numeric(9, 6) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblPublishedRouteStop_Order unique (RouteServiceWindowId, DirectionCode, SortOrder),
    constraint CK_tblPublishedRouteStop_Direction check (DirectionCode in ('A', 'B')),
    constraint CK_tblPublishedRouteStop_Sort check (SortOrder > 0),
    constraint CK_tblPublishedRouteStop_Place check (
        Latitude between -90 and 90 and Longitude between -180 and 180
    )
);

create index IX_tblPublishedRouteStop_Window
    on tblPublishedRouteStop (RouteServiceWindowId, DirectionCode, SortOrder);
