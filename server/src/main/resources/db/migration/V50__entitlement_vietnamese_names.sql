-- UNI-90: tblEntitlementType.EntitlementName held the code (PRIORITY_STUDENT), so notices, mails and the refund bill printed the code.
-- It now holds the Vietnamese name of the group as NQ 07/2019/NQ-HĐND Điều 2 khoản 3 (điểm b, c) words it. Only rows whose name
-- still equals the code are changed; notice rows already stored get the same replacement. No column or row is dropped.
update tblEntitlementType set EntitlementName = case EntitlementCode
        when 'FREE_ELDERLY' then 'Người cao tuổi'
        when 'FREE_CHILD_UNDER6' then 'Trẻ em dưới 6 tuổi'
        when 'FREE_POOR' then 'Nhân khẩu thuộc hộ nghèo'
        when 'FREE_DISABLED' then 'Người khuyết tật'
        when 'FREE_MERIT' then 'Người có công'
        when 'PRIORITY_STUDENT' then 'Học sinh, sinh viên'
        when 'PRIORITY_IZ_WORKER' then 'Công nhân khu công nghiệp'
        else EntitlementName end
where EntitlementName = EntitlementCode
  and EntitlementCode in ('FREE_ELDERLY', 'FREE_CHILD_UNDER6', 'FREE_POOR', 'FREE_DISABLED', 'FREE_MERIT', 'PRIORITY_STUDENT', 'PRIORITY_IZ_WORKER');

update tblNotification set
    Title = replace(replace(replace(replace(replace(replace(replace(Title,
        'FREE_ELDERLY', 'Người cao tuổi'), 'FREE_CHILD_UNDER6', 'Trẻ em dưới 6 tuổi'), 'FREE_POOR', 'Nhân khẩu thuộc hộ nghèo'),
        'FREE_DISABLED', 'Người khuyết tật'), 'FREE_MERIT', 'Người có công'), 'PRIORITY_STUDENT', 'Học sinh, sinh viên'),
        'PRIORITY_IZ_WORKER', 'Công nhân khu công nghiệp'),
    Body = replace(replace(replace(replace(replace(replace(replace(Body,
        'FREE_ELDERLY', 'Người cao tuổi'), 'FREE_CHILD_UNDER6', 'Trẻ em dưới 6 tuổi'), 'FREE_POOR', 'Nhân khẩu thuộc hộ nghèo'),
        'FREE_DISABLED', 'Người khuyết tật'), 'FREE_MERIT', 'Người có công'), 'PRIORITY_STUDENT', 'Học sinh, sinh viên'),
        'PRIORITY_IZ_WORKER', 'Công nhân khu công nghiệp')
where Title ~ '(FREE_|PRIORITY_)' or Body ~ '(FREE_|PRIORITY_)';
