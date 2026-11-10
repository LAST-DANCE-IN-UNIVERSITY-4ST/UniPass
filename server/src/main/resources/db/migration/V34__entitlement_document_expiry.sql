-- Hạn giấy tờ minh chứng (OCR / nhập tay): khác ValidTo (hạn ưu đãi UniPass).
-- Source: docs/database/03-passenger-identity-entitlement.md §4.5; LOCAL-ENT-01.

alter table tblPassengerEntitlement
    add column if not exists DocumentExpiry varchar(80);
