-- Notification when a QR scan is refused because the wallet cannot cover the fare hold (tap-in INSUFFICIENT_BALANCE).
-- IN_APP only. The text names the stop, the route, the time and the balance, and tells the rider to top up (UNI-87).
insert into tblNotificationTemplate (TemplateCode, Channel, TitleTemplate, BodyTemplate) values
    ('TAP_DENIED_INSUFFICIENT_BALANCE', 'IN_APP', 'Không đủ số dư để lên xe',
     'Lượt quét lúc {{tappedAt}} tại {{boardStop}} (tuyến {{routeName}}) bị từ chối vì số dư ví không đủ để giữ cước.{{balanceLine}} Vui lòng nạp thêm tiền vào ví rồi quét lại.');
