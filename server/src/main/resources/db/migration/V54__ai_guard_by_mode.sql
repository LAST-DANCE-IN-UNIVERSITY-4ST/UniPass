-- UNI-97: tách cảnh báo gian lận theo phương tiện và nhà vận hành.
-- Source: .vibe/UNI-97/SPECS.md Q53, Q63, Q65, Q68, Q69, Q74; docs/database/10-ai.md §4.1, §4.3.
-- Chỉ THÊM cột, một dòng registry, một dòng gán quyền. Không xóa, đổi tên hay chuyển cột nào, không đổi giá trị dòng cũ ngoài việc điền cột mới.
-- 1. tblFraudAlert thêm ModeId, OrganizationId; tblAiLabel thêm ModeId (đều cho phép NULL, dòng cũ NULL).
-- 2. Đưa DeletedAt, CreatedBy, UpdatedBy về cuối hai bảng (quy tắc V48, cùng cách làm với V52).
-- 3. Điền cột mới cho cảnh báo cũ từ chuyến bằng chứng PRIMARY mới nhất (Q63). Không có chuyến bằng chứng thì giữ NULL.
-- 4. Dòng registry CARD_VELOCITY_RULE (Q69), gán AI:FRAUD_REVIEW cho REGULATOR_APPROVER (Q74).

alter table tblFraudAlert add column ModeId smallint references tblTransportMode (ModeId);
alter table tblFraudAlert add column OrganizationId integer references tblOrganization (OrganizationId);
alter table tblAiLabel add column ModeId smallint references tblTransportMode (ModeId);

do $$
declare
    tbl text;
    relid oid;
    col text;
    attnums smallint[];
    col_type text;
    col_notnull boolean;
    col_default text;
    saved text[];
    stmt text;
begin
    foreach tbl in array array['tblFraudAlert', 'tblAiLabel']
    loop
        relid := lower(tbl)::regclass;
        saved := '{}';

        select array_agg(a.attnum) into attnums
        from pg_attribute a
        where a.attrelid = relid and a.attname in ('deletedat', 'createdby', 'updatedby') and not a.attisdropped;

        for stmt in
            select 'alter table ' || tbl || ' add constraint ' || quote_ident(k.conname) || ' ' || pg_get_constraintdef(k.oid)
            from pg_constraint k
            where k.conrelid = relid and k.conkey && attnums
        loop
            saved := saved || stmt;
        end loop;
        for stmt in
            select pg_get_indexdef(i.indexrelid)
            from pg_index i
            where i.indrelid = relid and i.indkey::int2[] && attnums
              and not exists (select 1 from pg_constraint k where k.conindid = i.indexrelid)
        loop
            saved := saved || stmt;
        end loop;

        execute format('alter table %s disable trigger user', tbl);
        foreach col in array array['deletedat', 'createdby', 'updatedby']
        loop
            select format_type(a.atttypid, a.atttypmod), a.attnotnull, pg_get_expr(d.adbin, d.adrelid)
              into col_type, col_notnull, col_default
            from pg_attribute a
            left join pg_attrdef d on d.adrelid = a.attrelid and d.adnum = a.attnum
            where a.attrelid = relid and a.attname = col and not a.attisdropped;
            execute format('alter table %s add column %I %s', tbl, col || '_moved', col_type);
            execute format('update %s set %I = %I', tbl, col || '_moved', col);
            set constraints all immediate;
            execute format('alter table %s drop column %I', tbl, col);
            execute format('alter table %s rename column %I to %I', tbl, col || '_moved', col);
            if col_notnull then
                execute format('alter table %s alter column %I set not null', tbl, col);
            end if;
            if col_default is not null then
                execute format('alter table %s alter column %I set default %s', tbl, col, col_default);
            end if;
        end loop;
        execute format('alter table %s enable trigger user', tbl);

        foreach stmt in array saved
        loop
            execute stmt;
        end loop;
    end loop;
end
$$;

-- A foreign key has an index (PostgreSQL does not create it).
create index IX_tblFraudAlert_Organization on tblFraudAlert (OrganizationId);
create index IX_tblFraudAlert_Mode on tblFraudAlert (ModeId);
create index IX_tblAiLabel_Mode on tblAiLabel (ModeId);

-- Q63: old alerts take the mode and the operator of their newest PRIMARY evidence ride (tblRide.OrganizationId is the operator of the ride).
update tblFraudAlert a
set ModeId = x.ModeId, OrganizationId = x.OrganizationId
from (
    select distinct on (far.FraudAlertId) far.FraudAlertId, rt.ModeId, r.OrganizationId
    from tblFraudAlertRide far
    join tblRide r on r.RideId = far.RideId and r.BusinessDate = far.RideBusinessDate
    join tblRoute rt on rt.RouteId = r.RouteId
    where far.RoleInAlert = 'PRIMARY'
    order by far.FraudAlertId, r.BoardedAt desc
) x
where x.FraudAlertId = a.FraudAlertId and a.ModeId is null and a.OrganizationId is null;

-- Q69: the rule for repeated refused taps with no route (Q60) needs its own registry row (ModelId is not generated; V52 sequence).
insert into tblAiModelRegistry (ModelId, ModelCode, ModelVersion, ModelPurpose, Algorithm, Status, ActivatedAt, CreatedBy, UpdatedBy)
select nextval('SEQ_AiModelRegistryModelId'), 'CARD_VELOCITY_RULE', '1.0.0', 'FRAUD', 'RULE', 'ACTIVE', now(),
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
where not exists (select 1 from tblAiModelRegistry where ModelCode = 'CARD_VELOCITY_RULE');

-- Q72 (a), Q74: the regulator reviews alerts too. FRAUD:VIEW is already granted to REGULATOR_APPROVER (V23).
insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
join tblPermission p on p.PermissionCode = 'AI:FRAUD_REVIEW'
where r.RoleCode = 'REGULATOR_APPROVER'
  and not exists (select 1 from tblRolePermission rp where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId);
