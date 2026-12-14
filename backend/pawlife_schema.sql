-- Apply ONLY to a dedicated PawLife Supabase project; no other project is required.
begin;
create table if not exists public.paw_entitlements (
  user_id uuid primary key references auth.users(id) on delete cascade,
  expires_at timestamptz not null
);
create table if not exists public.paw_purchase_tokens (
  token_hash text primary key,
  user_id uuid not null references auth.users(id) on delete cascade
);
create table if not exists public.paw_snapshots (
  owner_id uuid not null references auth.users(id) on delete cascade,
  pet_id text not null check(length(pet_id) between 1 and 128),
  ciphertext text not null check(length(ciphertext) between 50 and 11200000),
  revision bigint not null default 1 check(revision>0),
  updated_at timestamptz not null default now(),
  primary key(owner_id,pet_id)
);
create table if not exists public.paw_members (
  owner_id uuid not null,
  pet_id text not null,
  member_id uuid not null references auth.users(id) on delete cascade,
  role text not null check(role in ('viewer','editor')),
  primary key(owner_id,pet_id,member_id),
  foreign key(owner_id,pet_id) references public.paw_snapshots(owner_id,pet_id) on delete cascade,
  check(owner_id<>member_id)
);
create index if not exists paw_members_member_idx on public.paw_members(member_id);
alter table public.paw_entitlements enable row level security;
alter table public.paw_purchase_tokens enable row level security;
alter table public.paw_snapshots enable row level security;
alter table public.paw_members enable row level security;
revoke all on public.paw_entitlements,public.paw_purchase_tokens,public.paw_snapshots,public.paw_members from anon,authenticated;
grant select on public.paw_entitlements to authenticated;
grant select,insert,delete on public.paw_snapshots to authenticated;
grant update(ciphertext,revision) on public.paw_snapshots to authenticated;
grant select,insert,delete on public.paw_members to authenticated;
grant update(role) on public.paw_members to authenticated;
grant all on public.paw_entitlements,public.paw_purchase_tokens,public.paw_snapshots,public.paw_members to service_role;

create policy paw_entitlement_self on public.paw_entitlements for select to authenticated using(user_id=(select auth.uid()));
create policy paw_member_read on public.paw_members for select to authenticated using(owner_id=(select auth.uid()) or member_id=(select auth.uid()));
create policy paw_member_add on public.paw_members for insert to authenticated with check(owner_id=(select auth.uid()) and exists(select 1 from public.paw_entitlements e where e.user_id=(select auth.uid()) and e.expires_at>now()));
create policy paw_member_change on public.paw_members for update to authenticated using(owner_id=(select auth.uid())) with check(owner_id=(select auth.uid()));
create policy paw_member_remove on public.paw_members for delete to authenticated using(owner_id=(select auth.uid()) or member_id=(select auth.uid()));
create policy paw_snapshot_read on public.paw_snapshots for select to authenticated using(owner_id=(select auth.uid()) or exists(select 1 from public.paw_members m where m.owner_id=paw_snapshots.owner_id and m.pet_id=paw_snapshots.pet_id and m.member_id=(select auth.uid())));
create policy paw_snapshot_add on public.paw_snapshots for insert to authenticated with check(owner_id=(select auth.uid()) and revision=1 and exists(select 1 from public.paw_entitlements e where e.user_id=(select auth.uid()) and e.expires_at>now()));
-- Each publisher needs a valid Pro entitlement; viewers may always fetch an already shared snapshot.
create policy paw_snapshot_change on public.paw_snapshots for update to authenticated
 using((owner_id=(select auth.uid()) or exists(select 1 from public.paw_members m where m.owner_id=paw_snapshots.owner_id and m.pet_id=paw_snapshots.pet_id and m.member_id=(select auth.uid()) and m.role='editor')) and exists(select 1 from public.paw_entitlements e where e.user_id=(select auth.uid()) and e.expires_at>now()))
 with check((owner_id=(select auth.uid()) or exists(select 1 from public.paw_members m where m.owner_id=paw_snapshots.owner_id and m.pet_id=paw_snapshots.pet_id and m.member_id=(select auth.uid()) and m.role='editor')) and exists(select 1 from public.paw_entitlements e where e.user_id=(select auth.uid()) and e.expires_at>now()));
create policy paw_snapshot_remove on public.paw_snapshots for delete to authenticated using(owner_id=(select auth.uid()));
create or replace function public.paw_check_revision() returns trigger language plpgsql security invoker set search_path='' as $$
begin
  if new.revision<>old.revision+1 or new.owner_id<>old.owner_id or new.pet_id<>old.pet_id then raise exception 'Invalid snapshot revision'; end if;
  new.updated_at=now();
  return new;
end;
$$;
revoke execute on function public.paw_check_revision() from public,anon,authenticated;
create trigger paw_revision before update on public.paw_snapshots for each row execute function public.paw_check_revision();
commit;
