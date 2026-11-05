-- UNI-75 Q1: tblPayment.Direction was char(2) since V08, but CK_tblPayment_Direction has always allowed 'OUT' (3
-- characters) for a refund — a value that column width could never actually store. No feature wrote Direction='OUT'
-- before the ticket-cancel refund (UNI-75), so the bug was never hit. Column widened only; name, constraint and
-- every existing 'IN' row are unchanged. Source: .vibe/UNI-75/SPECS.md (schema-bug question); docs/database/06-ticket-sales.md
-- §9 (Nhật ký thay đổi thiết kế).

alter table tblPayment alter column Direction type char(3);
