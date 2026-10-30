-- Counters for the human-readable numbers of orders and tickets: TO-YYYYMM-###### and TK-YYYYMM-#######.
-- The counter only grows and does not restart each month (UNI-30 Q6 a). No table or column is changed.
-- Source: docs/database/06-ticket-sales.md §3; UNI-30 Q6.
-- The application role gets USAGE on these through the default privileges set in V13.

create sequence seqTicketOrderNo start with 1 minvalue 1;

create sequence seqTicketNo start with 1 minvalue 1;
