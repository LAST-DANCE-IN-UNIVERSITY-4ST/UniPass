-- Application login is not the schema owner.
-- Source: docs/database/05-account-wallet.md §4.5.
-- Cumulative distance must not fall anywhere along the variant.
-- Source: docs/database/02-organization-network.md §4.8.

do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'unipass_app') then
        begin
            create role unipass_app login nosuperuser nocreatedb nocreaterole;
        exception when duplicate_object or insufficient_privilege then
            null;
        end;
    end if;

    begin
        alter role unipass_app nosuperuser nocreatedb nocreaterole;
    exception when insufficient_privilege then
        null;
    end;
end
$$;

grant usage on schema public to unipass_app;
grant select, insert, update, delete on all tables in schema public to unipass_app;
grant usage, select on all sequences in schema public to unipass_app;

revoke update, delete, truncate on table tblLedgerEntry from unipass_app;
revoke all on table flyway_schema_history from unipass_app;

alter default privileges in schema public
    grant select, insert, update, delete on tables to unipass_app;
alter default privileges in schema public
    grant usage, select on sequences to unipass_app;

create or replace function unipass_route_variant_stop_distance()
returns trigger
language plpgsql
as $$
declare
    previous_metres integer;
    next_metres integer;
begin
    select CumulativeDistanceM
      into previous_metres
      from tblRouteVariantStop
     where RouteVariantId = new.RouteVariantId
       and SeqNo < new.SeqNo
     order by SeqNo desc
     limit 1;

    if previous_metres is not null and new.CumulativeDistanceM < previous_metres then
        raise exception 'cumulative distance must not decrease along the variant';
    end if;

    select CumulativeDistanceM
      into next_metres
      from tblRouteVariantStop
     where RouteVariantId = new.RouteVariantId
       and SeqNo > new.SeqNo
     order by SeqNo
     limit 1;

    if next_metres is not null and new.CumulativeDistanceM > next_metres then
        raise exception 'cumulative distance must not decrease along the variant';
    end if;

    return new;
end;
$$;
