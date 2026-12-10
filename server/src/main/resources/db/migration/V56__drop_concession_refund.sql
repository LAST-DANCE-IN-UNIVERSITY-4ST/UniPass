-- UNI-90 (reopened 08/12/2026): the retroactive concession refund has no official source, so the whole flow is removed.
-- A rider with a pending concession application cannot buy a month pass instead (409 ENTITLEMENT_REVIEW_PENDING), so no difference is refunded later.
-- Drops what V49 added: the two refund tables, their counter, the two columns of tblPassengerTicket, and the notice template.
-- Kept: payments and ledger rows already written (history), cancelTicket refund, the DTi split.

-- Notices that use the template come first: tblNotification.NotificationTemplateId references the template (V39).
delete from tblNotification
where NotificationTemplateId in (select NotificationTemplateId from tblNotificationTemplate where TemplateCode = 'TICKET_CONCESSION_REFUND');

delete from tblNotificationTemplate where TemplateCode = 'TICKET_CONCESSION_REFUND';

-- The line table references the receipt, so it goes first; its indexes go with it.
drop table if exists tblConcessionRefundLine;
drop table if exists tblConcessionRefundReceipt;
drop sequence if exists SEQ_ConcessionRefundReceiptNo;

alter table tblPassengerTicket drop constraint if exists CK_tblPassengerTicket_Refunded;
alter table tblPassengerTicket drop column if exists RefundedVnd;
alter table tblPassengerTicket drop column if exists RefundEffectiveFrom;
