-- Names are unquoted, so PostgreSQL stores them in lowercase.
-- Source: docs/database/README.md §2 and §3.
-- Partitioning is designed and not built. Source: docs/database/00-danh-gia-va-pham-vi.md §3.

create extension if not exists citext;
create extension if not exists btree_gist;
