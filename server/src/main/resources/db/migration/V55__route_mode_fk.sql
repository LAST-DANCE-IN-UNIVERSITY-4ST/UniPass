-- UNI-97 Q92 to Q96: tblRoute.ModeId references tblTransportMode(ModeId).
-- Source: docs/database/02-organization-network.md section 5 (line 246) already defines the
-- relation; V03 left it out. ON DELETE RESTRICT matches V18 FK_tblFareRule_Mode.
-- Only tblRoute: tblRide, tblVehicle and tblPassAllocationLine are open questions (G-FK2).
alter table tblRoute
    add constraint FK_tblRoute_Mode foreign key (ModeId) references tblTransportMode (ModeId) on delete restrict;

create index IX_tblRoute_Mode on tblRoute (ModeId);
