-- UNI-100 Q9 Answer (a): tourist buses are RouteKind = BUS_TOURIST (exclude from Ring-1 waiver).
-- Source: docs/database/00-danh-gia-va-pham-vi.md §1; UP-RIDE-07; SPECS.md Q9 Answer a; docs/database/02 §4.4 / §7.

alter table tblRoute drop constraint CK_tblRoute_Kind;

alter table tblRoute
    add constraint CK_tblRoute_Kind
    check (RouteKind in ('BUS_CITY', 'BUS_BRT', 'BUS_TOURIST', 'METRO_LINE'));
