-- catet: skema awal Supabase.
-- Setiap tabel milik satu pengguna (user_id = auth.uid()) dan dilindungi RLS: pengguna hanya bisa
-- membaca dan menulis barisnya sendiri. Kolom mengikuti tabel Room di app/src/main/java/id/catet/app/data/Model.kt
-- (camelCase -> snake_case); id lokal (Long) diganti uuid yang dibuat di perangkat.
--
-- Sinkron:
--   * rev    : nomor urut global yang naik setiap baris ditulis. Perangkat menarik perubahan dengan rev > rev terakhir.
--   * deleted: hapus lunak supaya perangkat lain ikut menghapus. Baris tidak pernah dihapus keras oleh aplikasi.
-- Tidak ada foreign key antartabel: urutan unggah dari perangkat bebas, dan referensi ke baris yang
-- sudah dihapus lunak tetap sah (sama seperti di Room).

create sequence if not exists public.catet_rev;
grant usage, select on sequence public.catet_rev to authenticated;

create or replace function public.catet_touch() returns trigger
language plpgsql set search_path = '' as $$
begin
  new.rev := nextval('public.catet_rev');
  new.updated_at := now();
  return new;
end $$;

-- Baris yang sudah dihapus tetap terhapus: perubahan terlambat dari perangkat yang luring tidak menghidupkannya lagi.
create or replace function public.catet_keep_deleted() returns trigger
language plpgsql set search_path = '' as $$
begin
  if old.deleted then
    new.deleted := true;
  end if;
  return new;
end $$;

-- Kolom bersama di setiap tabel data: id uuid, user_id, rev, updated_at, deleted, dan lid (ditambahkan di bawah).

create table if not exists public.ledgers (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null,
  icon text not null default '',
  tone text not null default '',
  archived boolean not null default false,
  sort_order integer not null default 0,
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.accounts (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null,
  type text not null,                       -- bank | ewallet | cash | ...
  opening_balance bigint not null default 0, -- negatif = kewajiban (kartu kredit, pinjaman)
  tone text not null default 'SKY',
  icon text not null default '',
  remark text not null default '',
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.categories (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null,
  icon text not null default '',
  tone text not null default '',
  kind text not null,                        -- out | in
  budget bigint not null default 0,          -- lama (v1), anggaran sekarang di tabel budgets
  sort_order integer not null default 0,
  parent_id uuid,                            -- null = kategori utama
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.transactions (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  amount bigint not null,
  kind text not null,                        -- out | in | transfer
  category_id uuid,
  account_id uuid,                           -- null = tanpa akun (mis. jual investasi masuk)
  to_account_id uuid,
  merchant text not null default '',
  note text not null default '',
  time bigint not null,                      -- milidetik epoch, sama dengan Room
  ledger_id uuid,
  reimburse integer not null default 0,      -- 0 tidak, 1 menunggu, 2 sudah diganti
  starred boolean not null default false,
  fee bigint not null default 0,
  photo text not null default '',            -- tidak dipakai (fitur struk ditunda)
  items text not null default '',            -- tidak dipakai
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.budgets (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null,
  period text not null,                      -- day | week | month | year | custom
  category_ids uuid[] not null default '{}',
  amount bigint not null,
  start_at bigint not null default 0,        -- khusus periode custom
  end_at bigint not null default 0,
  rollover integer not null default 0,
  rollover_over integer not null default 0,
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.goals (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null,
  icon text not null default '',
  tone text not null default '',
  target bigint not null,
  saved bigint not null default 0,
  deadline bigint,
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.bills (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null,
  amount bigint not null,
  due_day integer not null,
  category_id uuid,
  icon text not null default '',
  tone text not null default '',
  paid_month_key integer not null default 0, -- yyyyMM bulan terakhir dibayar
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.holdings (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  kind text not null,                        -- stock | gold | bond | fund
  code text not null default '',
  name text not null default '',
  last_price bigint not null default 0,
  prev_close bigint not null default 0,
  price_time bigint not null default 0,
  target_price bigint not null default 0,
  account_id uuid,
  coupon double precision not null default 0,
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.inv_txns (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  holding_id uuid not null,
  type text not null,                        -- buy | sell | dividend
  qty double precision not null default 0,
  price bigint not null default 0,
  fee bigint not null default 0,
  time bigint not null,
  txn_id uuid,
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.debts (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  person text not null,
  direction text not null,                   -- lend | borrow
  amount bigint not null,
  time bigint not null,
  due_date bigint not null default 0,
  note text not null default '',
  installments integer not null default 0,
  first_due bigint not null default 0,
  settled integer not null default 0,
  txn_id uuid,
  source_txn_id uuid,
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists public.debt_pays (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  debt_id uuid not null,
  amount bigint not null,
  time bigint not null,
  txn_id uuid,
  rev bigint not null default 0,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

-- Pengaturan yang ikut pindah antarperangkat (tanggal gajian, zakat, broker, ...). Satu baris per pengguna.
create table if not exists public.settings (
  user_id uuid primary key default auth.uid() references auth.users (id) on delete cascade,
  prefs jsonb not null default '{}'::jsonb,
  rev bigint not null default 0,
  updated_at timestamptz not null default now()
);

-- Pemicu rev/updated_at, indeks tarik-perubahan, dan RLS untuk setiap tabel.
do $$
declare t text;
begin
  foreach t in array array['ledgers','accounts','categories','transactions','budgets','goals','bills',
                           'holdings','inv_txns','debts','debt_pays','settings'] loop
    if t <> 'settings' then
      -- id lokal di perangkat yang terakhir mengirim; perangkat baru memakainya bila masih kosong (mis. buku kas 1)
      execute format('alter table public.%I add column if not exists lid bigint not null default 0', t);
      execute format('drop trigger if exists catet_keep_deleted on public.%I', t);
      execute format('create trigger catet_keep_deleted before update on public.%I
                      for each row execute function public.catet_keep_deleted()', t);
    end if;
    execute format('drop trigger if exists catet_touch on public.%I', t);
    execute format('create trigger catet_touch before insert or update on public.%I
                    for each row execute function public.catet_touch()', t);
    execute format('create index if not exists %I on public.%I (user_id, rev)', t || '_user_rev', t);
    execute format('grant select, insert, update, delete on public.%I to authenticated', t);
    execute format('alter table public.%I enable row level security', t);
    execute format('drop policy if exists "pemilik" on public.%I', t);
    execute format('create policy "pemilik" on public.%I for all to authenticated
                    using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()))', t);
  end loop;
end $$;

-- Hapus lunak beberapa baris sekaligus (HttpURLConnection di Android tidak bisa PATCH).
-- security invoker: RLS tetap berlaku, jadi hanya baris milik pemanggil yang berubah.
create or replace function public.catet_mark_deleted(tbl text, ids uuid[]) returns void
language plpgsql security invoker set search_path = '' as $$
begin
  if tbl not in ('ledgers','accounts','categories','transactions','budgets','goals','bills',
                 'holdings','inv_txns','debts','debt_pays') then
    raise exception 'tabel tidak dikenal: %', tbl;
  end if;
  execute format('update public.%I set deleted = true where id = any($1) and user_id = auth.uid()', tbl) using ids;
end $$;

revoke all on function public.catet_mark_deleted(text, uuid[]) from public, anon;
grant execute on function public.catet_mark_deleted(text, uuid[]) to authenticated;
