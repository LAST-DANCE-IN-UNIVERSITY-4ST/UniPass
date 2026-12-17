-- Staff review each part of a concession application on its own: every evidence file keeps whether it passed and, when it
-- did not, the reviewer's note. A passenger then sends again only the rejected part; the passed files are copied onto the new
-- application. NULL means not reviewed yet. Source: UNI-97 SPECS §4.18 Q125, Q128, Q129.
alter table tblEntitlementEvidence
    add column ReviewStatus varchar(10) null,
    add column RejectReason varchar(300) null,
    add constraint CK_tblEntitlementEvidence_ReviewStatus check (ReviewStatus in ('ACCEPTED', 'REJECTED'));
