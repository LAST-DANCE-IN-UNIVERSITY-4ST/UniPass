-- UNI-90: on-vehicle bus validators, the driver shift (one trip) and the trip key of a ride. Only adds: no table, column or
-- constraint of an earlier migration is dropped or renamed.
-- Sources: docs/database/02-organization-network.md §4.9 tblVehicle and §4.10 tblVehicleAssignment (designed there, outside P0
-- until now); .vibe/UNI-90/SPECS.md U1 to U5, Q1 to Q8.

-- A bus (by a demo label, not a real plate) or a metro train. PlateNo is a display label: "Xe 01-01".
create table tblVehicle (
    VehicleId integer generated always as identity primary key,
    PlateNo varchar(15) not null,
    OrganizationId integer not null references tblOrganization (OrganizationId),
    ModeId smallint not null,
    Status varchar(10) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblVehicle_Plate unique (PlateNo),
    constraint CK_tblVehicle_Status check (Status in ('ACTIVE', 'RETIRED'))
);

create index IX_tblVehicle_Organization on tblVehicle (OrganizationId);

-- One shift = one departure (trip) of one vehicle on one route variant. VehicleAssignmentId is the TripKey of a bus ride (U1).
-- DepartTime is the published terminal departure the driver chose (tblTerminalDeparture). EndReason: LOGOUT, AUTO_ENDED (a new
-- login closed it), TERMINAL (the vehicle reached the end of the route).
create table tblVehicleAssignment (
    VehicleAssignmentId bigint generated always as identity primary key,
    VehicleId integer not null references tblVehicle (VehicleId),
    RouteVariantId integer not null references tblRouteVariant (RouteVariantId),
    DriverStaffId uuid references tblStaff (StaffId),
    DepartTime time not null,
    StartAt timestamptz not null,
    EndAt timestamptz,
    EndReason varchar(12),
    Source varchar(15) not null,
    CreatedAt timestamptz not null default now(),
    constraint CK_tblVehicleAssignment_Source check (Source in ('SCHEDULE', 'DRIVER_LOGIN', 'MANUAL')),
    constraint CK_tblVehicleAssignment_EndReason check (EndReason is null or EndReason in ('LOGOUT', 'AUTO_ENDED', 'TERMINAL')),
    constraint CK_tblVehicleAssignment_End check ((EndAt is null) = (EndReason is null))
);

-- At most one active shift per vehicle (U1): a vehicle does not run two trips at once.
create unique index UX_tblVehicleAssignment_OneActive on tblVehicleAssignment (VehicleId) where EndAt is null;
create index IX_tblVehicleAssignment_Variant on tblVehicleAssignment (RouteVariantId);
create index IX_tblVehicleAssignment_Driver on tblVehicleAssignment (DriverStaffId);

-- A bus has two readers, one at each door (U3). Gate devices at a metro or BRT stop keep DoorRole null.
alter table tblAfcDevice add column DoorRole varchar(10);
alter table tblAfcDevice add constraint CK_tblAfcDevice_DoorRole check (DoorRole is null or DoorRole in ('BOARDING', 'ALIGHTING'));
alter table tblAfcDevice add constraint FK_tblAfcDevice_Vehicle foreign key (VehicleId) references tblVehicle (VehicleId);
create index IX_tblAfcDevice_Vehicle on tblAfcDevice (VehicleId);

-- The trip a ride belongs to (Q1, Q3). Bus: the VehicleAssignmentId. Metro: line, direction and the scheduled departure at the
-- boarding station. Null when no schedule applies (the minutes window decides, T3).
alter table tblRide add column TripKey varchar(60);
alter table tblTapEvent add column TripKey varchar(60);
-- A repeated tap-in of the same trip is recorded but never held or charged again (Q4).
alter table tblTapEvent add column IsRepeat boolean not null default false;
