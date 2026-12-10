-- The passenger notice for a refused scan stays one short line. The amount and the top-up button live on the toast.
update tblNotificationTemplate
set TitleTemplate = 'Ví không đủ số dư',
    BodyTemplate = 'Cần nạp thêm.'
where TemplateCode = 'TAP_DENIED_INSUFFICIENT_BALANCE'
  and Channel = 'IN_APP';
