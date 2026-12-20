-- Use a separate code so ordinary WALLET_TOPUP events, including on older servers, still select only IN_APP.
insert into tblNotificationTemplate (TemplateCode, Channel, TitleTemplate, BodyTemplate)
select 'WALLET_TOPUP_DEMO', 'EMAIL', TitleTemplate, BodyTemplate
from tblNotificationTemplate
where TemplateCode = 'WALLET_TOPUP' and Channel = 'IN_APP' and IsActive and DeletedAt is null
on conflict (TemplateCode, Channel) do nothing;
