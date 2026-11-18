-- UNI-90: every table gets DeletedAt (timestamptz, null = not deleted), and CreatedBy, UpdatedBy move to the end of the table,
-- after DeletedAt. PostgreSQL cannot reorder columns, so each audit column is added again at the end, the values are copied, the old
-- column is dropped and the new one takes its name, NOT NULL and default. Foreign keys, checks and indexes that used the column are
-- recreated with their old names. User triggers (the ledger and tap-event immutability triggers) are switched off on the table only
-- while the values are copied, then switched on again. Rows and values are unchanged; no entity maps DeletedAt yet, so nothing
-- is soft-deleted by this migration.
-- Source: the human's request of 16/11/2026 (UNI-90); docs/database/README.md (audit columns).

do $$
declare
    tbl record;
    col text;
    attnums smallint[];
    col_type text;
    col_notnull boolean;
    col_default text;
    saved text[];
    stmt text;
begin
    for tbl in
        select c.oid as relid, c.relname
        from pg_class c
        join pg_namespace n on n.oid = c.relnamespace
        where n.nspname = 'public' and c.relkind = 'r' and c.relname <> 'flyway_schema_history'
        order by c.relname
    loop
        execute format('alter table %I add column if not exists deletedat timestamptz', tbl.relname);

        select array_agg(a.attnum) into attnums
        from pg_attribute a
        where a.attrelid = tbl.relid and a.attname in ('createdby', 'updatedby') and not a.attisdropped;
        if attnums is null then
            continue;
        end if;

        -- What dropping the two columns would remove: constraints and indexes that name them, kept as ready statements.
        saved := '{}';
        for stmt in
            select 'alter table ' || quote_ident(tbl.relname) || ' add constraint ' || quote_ident(k.conname) || ' '
                   || pg_get_constraintdef(k.oid)
            from pg_constraint k
            where k.conrelid = tbl.relid and k.conkey && attnums
        loop
            saved := saved || stmt;
        end loop;
        for stmt in
            select pg_get_indexdef(i.indexrelid)
            from pg_index i
            where i.indrelid = tbl.relid and i.indkey::int2[] && attnums
              and not exists (select 1 from pg_constraint k where k.conindid = i.indexrelid)
        loop
            saved := saved || stmt;
        end loop;

        execute format('alter table %I disable trigger user', tbl.relname);
        foreach col in array array['createdby', 'updatedby']
        loop
            select format_type(a.atttypid, a.atttypmod), a.attnotnull, pg_get_expr(d.adbin, d.adrelid)
              into col_type, col_notnull, col_default
            from pg_attribute a
            left join pg_attrdef d on d.adrelid = a.attrelid and d.adnum = a.attnum
            where a.attrelid = tbl.relid and a.attname = col and not a.attisdropped;
            if col_type is null then
                continue;
            end if;
            execute format('alter table %I add column %I %s', tbl.relname, col || '_moved', col_type);
            execute format('update %I set %I = %I', tbl.relname, col || '_moved', col);
            -- The copy queues deferred foreign-key events (tblUserAccount points at itself); they must run before the next ALTER.
            set constraints all immediate;
            execute format('alter table %I drop column %I', tbl.relname, col);
            execute format('alter table %I rename column %I to %I', tbl.relname, col || '_moved', col);
            if col_notnull then
                execute format('alter table %I alter column %I set not null', tbl.relname, col);
            end if;
            if col_default is not null then
                execute format('alter table %I alter column %I set default %s', tbl.relname, col, col_default);
            end if;
        end loop;
        execute format('alter table %I enable trigger user', tbl.relname);

        foreach stmt in array saved
        loop
            execute stmt;
        end loop;
    end loop;
end
$$;
