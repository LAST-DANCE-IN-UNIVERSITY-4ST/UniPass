-- UNI-75 Q1: tblPayment.Direction was char(2) since V08, but CK_tblPayment_Direction has always allowed 'OUT' (3
-- characters) for a refund — a value that column width could never actually store. No feature wrote Direction='OUT'
-- before the ticket-cancel refund (UNI-75), so the bug was never hit. Column widened only; name, constraint and
-- every existing 'IN' row are unchanged. Source: .vibe/UNI-75/SPECS.md (schema-bug question); docs/database/06-ticket-sales.md
-- §9 (Nhật ký thay đổi thiết kế).
--
-- varchar(3), not char(3): a fixed-length char column pads a 2-character value with a trailing space ('IN' becomes
-- 'IN '), which then fails PaymentDirection.valueOf() when the row is read back through JPA. Found while testing
-- this migration; the human's approved choice was "widen the column", this is only the correct SQL type for it.

alter table tblPayment alter column Direction type varchar(3);
