begin;

create schema if not exists extensions;
create extension if not exists pgcrypto with schema extensions;
create schema if not exists coupleworld_private;
revoke all on schema coupleworld_private from public, anon, authenticated;
grant usage on schema coupleworld_private to authenticated;

create table public.couples (
    id uuid primary key default gen_random_uuid(),
    created_at timestamptz not null default now(),
    ended_at timestamptz
);

create table public.couple_members (
    couple_id uuid not null references public.couples(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    ended_at timestamptz,
    primary key (couple_id, user_id)
);
create unique index one_active_couple_per_user
    on public.couple_members (user_id) where ended_at is null;

create table coupleworld_private.pair_invites (
    creator_id uuid primary key references auth.users(id) on delete cascade,
    code_hash bytea unique not null,
    created_at timestamptz not null,
    expires_at timestamptz not null
);
create index pair_invites_expiration on coupleworld_private.pair_invites (expires_at);

create table coupleworld_private.pair_attempts (
    user_id uuid primary key references auth.users(id) on delete cascade,
    window_start timestamptz not null,
    attempts integer not null
);

alter table public.couples enable row level security;
alter table public.couple_members enable row level security;
alter table coupleworld_private.pair_invites enable row level security;
alter table coupleworld_private.pair_attempts enable row level security;

revoke all on public.couples, public.couple_members from public, anon, authenticated;
grant select on public.couples, public.couple_members to authenticated;

create function coupleworld_private.is_active_couple_member(p_couple_id uuid)
returns boolean
language sql stable security definer
set search_path = ''
as $$
    select exists (
        select 1
        from public.couple_members m
        join public.couples c on c.id = m.couple_id
        where m.couple_id = p_couple_id and m.user_id = auth.uid()
          and m.ended_at is null and c.ended_at is null
    )
$$;

create policy active_couple_read on public.couples
    for select to authenticated using (coupleworld_private.is_active_couple_member(id));
create policy active_couple_members_read on public.couple_members
    for select to authenticated
    using (ended_at is null and coupleworld_private.is_active_couple_member(couple_id));

create function coupleworld_private.pairing_user()
returns uuid
language plpgsql stable
set search_path = ''
as $$
begin
    if auth.uid() is null or coalesce(auth.jwt() ->> 'is_anonymous', 'false') = 'true' then
        raise exception 'A signed-in account is required' using errcode = '42501';
    end if;
    return auth.uid();
end
$$;

create function coupleworld_private.create_pair_invite()
returns jsonb
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
    generated_at timestamptz;
    deadline timestamptz;
    code text;
    proposed_hash bytea;
    previous_hash bytea;
    entropy bytea;
    number integer;
begin
    perform pg_advisory_xact_lock(hashtextextended(caller::text, 81647));
    generated_at := clock_timestamp();
    deadline := generated_at + interval '30 minutes';

    if exists (select 1 from public.couple_members where user_id = caller and ended_at is null) then
        return jsonb_build_object('status', 'already_paired');
    end if;
    select code_hash into previous_hash from coupleworld_private.pair_invites where creator_id = caller;
    if exists (
        select 1 from coupleworld_private.pair_invites
        where creator_id = caller and created_at > generated_at - interval '5 seconds'
    ) then
        return jsonb_build_object('status', 'rate_limited');
    end if;

    -- Release expired codes before generating a new one.
    delete from coupleworld_private.pair_invites where expires_at <= generated_at;
    for attempt in 1..12 loop
        entropy := extensions.gen_random_bytes(3);
        number := get_byte(entropy, 0) * 65536 + get_byte(entropy, 1) * 256 + get_byte(entropy, 2);
        continue when number >= 16000000;
        code := lpad((number % 1000000)::text, 6, '0');
        proposed_hash := extensions.digest(code, 'sha256');
        continue when proposed_hash = previous_hash;

        begin
            insert into coupleworld_private.pair_invites (creator_id, code_hash, created_at, expires_at)
            values (caller, proposed_hash, generated_at, deadline)
            on conflict (creator_id) do update
            set code_hash = excluded.code_hash, created_at = excluded.created_at, expires_at = excluded.expires_at;
            return jsonb_build_object('status', 'created', 'code', code,
                'expires_at_epoch_ms', (extract(epoch from deadline) * 1000)::bigint);
        exception when unique_violation then
            -- Another current invitation has this code.
        end;
    end loop;
    return jsonb_build_object('status', 'temporarily_unavailable');
end
$$;

create function coupleworld_private.redeem_pair_invite(p_code text)
returns jsonb
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
    creator uuid;
    code_digest bytea;
    recorded_at timestamptz := clock_timestamp();
    attempt_count integer;
    new_couple uuid;
    lock_caller bigint;
    lock_creator bigint;
begin
    insert into coupleworld_private.pair_attempts as attempts (user_id, window_start, attempts)
    values (caller, recorded_at, 1)
    on conflict (user_id) do update set
        window_start = case when attempts.window_start <= recorded_at - interval '10 minutes'
            then recorded_at else attempts.window_start end,
        attempts = case when attempts.window_start <= recorded_at - interval '10 minutes'
            then 1 else least(attempts.attempts + 1, 9) end
    returning attempts.attempts into attempt_count;

    if attempt_count > 8 then
        return jsonb_build_object('status', 'rate_limited');
    end if;
    if p_code is null or p_code !~ '^[0-9]{6}$' then
        return jsonb_build_object('status', 'invalid_invite');
    end if;

    code_digest := extensions.digest(p_code, 'sha256');
    select creator_id into creator from coupleworld_private.pair_invites
    where code_hash = code_digest and expires_at > clock_timestamp();
    if creator is null or creator = caller then
        return jsonb_build_object('status', 'invalid_invite');
    end if;

    lock_caller := hashtextextended(caller::text, 81647);
    lock_creator := hashtextextended(creator::text, 81647);
    perform pg_advisory_xact_lock(least(lock_caller, lock_creator));
    perform pg_advisory_xact_lock(greatest(lock_caller, lock_creator));

    if exists (select 1 from public.couple_members where user_id = caller and ended_at is null) then
        return jsonb_build_object('status', 'already_paired');
    end if;
    if exists (select 1 from public.couple_members where user_id = creator and ended_at is null) then
        return jsonb_build_object('status', 'invalid_invite');
    end if;

    delete from coupleworld_private.pair_invites
    where creator_id = creator and code_hash = code_digest and expires_at > clock_timestamp();
    if not found then
        return jsonb_build_object('status', 'invalid_invite');
    end if;

    delete from coupleworld_private.pair_invites where creator_id = caller;
    insert into public.couples default values returning id into new_couple;
    insert into public.couple_members (couple_id, user_id) values (new_couple, creator), (new_couple, caller);
    return jsonb_build_object('status', 'paired', 'couple_id', new_couple);
end
$$;

create function coupleworld_private.unlink_couple(p_couple_id uuid)
returns boolean
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
    ended timestamptz := clock_timestamp();
begin
    update public.couples c set ended_at = ended
    where c.id = p_couple_id and c.ended_at is null and exists (
        select 1 from public.couple_members m
        where m.couple_id = c.id and m.user_id = caller and m.ended_at is null
    );
    if not found then
        return false;
    end if;

    update public.couple_members set ended_at = ended where couple_id = p_couple_id;
    return true;
end
$$;

-- Account deletion cascades to membership and releases the surviving partner.
create function coupleworld_private.end_couple_on_member_deletion()
returns trigger
language plpgsql security definer
set search_path = ''
as $$
declare
    ended timestamptz := clock_timestamp();
begin
    update public.couples set ended_at = ended where id = old.couple_id and ended_at is null;
    if found then
        update public.couple_members set ended_at = ended
        where couple_id = old.couple_id and user_id <> old.user_id and ended_at is null;
    end if;
    return old;
end
$$;

create trigger end_couple_on_member_deletion
after delete on public.couple_members
for each row when (old.ended_at is null)
execute function coupleworld_private.end_couple_on_member_deletion();

create function public.create_pair_invite()
returns jsonb language sql security invoker set search_path = ''
as $$ select coupleworld_private.create_pair_invite() $$;
create function public.redeem_pair_invite(p_code text)
returns jsonb language sql security invoker set search_path = ''
as $$ select coupleworld_private.redeem_pair_invite(p_code) $$;
create function public.unlink_couple(p_couple_id uuid)
returns boolean language sql security invoker set search_path = ''
as $$ select coupleworld_private.unlink_couple(p_couple_id) $$;

revoke all on function coupleworld_private.is_active_couple_member(uuid), coupleworld_private.pairing_user(),
    coupleworld_private.create_pair_invite(), coupleworld_private.redeem_pair_invite(text), coupleworld_private.unlink_couple(uuid),
    coupleworld_private.end_couple_on_member_deletion() from public, anon, authenticated;
grant execute on function coupleworld_private.is_active_couple_member(uuid), coupleworld_private.create_pair_invite(),
    coupleworld_private.redeem_pair_invite(text), coupleworld_private.unlink_couple(uuid) to authenticated;
revoke all on function public.create_pair_invite(), public.redeem_pair_invite(text),
    public.unlink_couple(uuid) from public, anon, authenticated;
grant execute on function public.create_pair_invite(), public.redeem_pair_invite(text),
    public.unlink_couple(uuid) to authenticated;

commit;
