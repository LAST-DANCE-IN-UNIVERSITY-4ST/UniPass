-- UNI-90: the notices say "miễn giảm" like NQ 07/2019 and QĐ 3316 ("miễn tiền vé", "hỗ trợ giá vé tháng", "miễn, giảm giá vé"), not "ưu đãi".
-- Only the wording of the stored templates changes.
update tblNotificationTemplate
set TitleTemplate = replace(replace(TitleTemplate, 'ưu đãi', 'miễn giảm'), 'Ưu đãi', 'Miễn giảm'),
    BodyTemplate = replace(replace(BodyTemplate, 'ưu đãi', 'miễn giảm'), 'Ưu đãi', 'Miễn giảm')
where TitleTemplate ilike '%ưu đãi%' or BodyTemplate ilike '%ưu đãi%';
