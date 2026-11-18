-- Display coordinates of the two published bus terminals. Not fare stops and not tblStop.
-- Source: docs/database/02-organization-network.md §7, 2026-11-11. The seeder fills them from
-- seed/transerco-terminal-places.json (OpenStreetMap, Photon, 2026-11-11).

alter table tblRouteServiceWindow
    add column TerminalALatitude numeric(9, 6),
    add column TerminalALongitude numeric(9, 6),
    add column TerminalBLatitude numeric(9, 6),
    add column TerminalBLongitude numeric(9, 6);

alter table tblRouteServiceWindow
    add constraint CK_tblRouteServiceWindow_TerminalAPlace check (
        (TerminalALatitude is null and TerminalALongitude is null)
        or (TerminalALatitude between -90 and 90 and TerminalALongitude between -180 and 180)
    ),
    add constraint CK_tblRouteServiceWindow_TerminalBPlace check (
        (TerminalBLatitude is null and TerminalBLongitude is null)
        or (TerminalBLatitude between -90 and 90 and TerminalBLongitude between -180 and 180)
    );
