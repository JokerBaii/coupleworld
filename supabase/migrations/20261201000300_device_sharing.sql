begin;

create table public.sharing_settings (
    couple_id uuid not null,
    owner_id uuid not null,
    share_battery boolean not null default false,
    share_charging boolean not null default false,
    primary key (couple_id, owner_id),
    foreign key (couple_id, owner_id) references public.couple_members(couple_id, user_id) on delete cascade
);

create table public.device_snapshots (
    couple_id uuid not null,
    owner_id uuid not null,
    battery_percent integer check (battery_percent between 0 and 100),
    charging boolean,
    collected_at timestamptz not null,
    primary key (couple_id, owner_id),
    foreign key (couple_id, owner_id) references public.couple_members(couple_id, user_id) on delete cascade
);

alter table public.sharing_settings enable row level security;
alter table public.device_snapshots enable row level security;
revoke all on public.sharing_settings, public.device_snapshots from public, anon, authenticated;
grant select on public.sharing_settings, public.device_snapshots to authenticated;

create policy sharing_settings_owner_read on public.sharing_settings for select to authenticated
    using (owner_id = (select auth.uid()) and coupleworld_private.is_active_couple_member(couple_id));
create policy device_snapshot_owner_read on public.device_snapshots for select to authenticated
    using (owner_id = (select auth.uid()) and coupleworld_private.is_active_couple_member(couple_id));

create function coupleworld_private.lock_active_couple(p_couple_id uuid)
returns uuid
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
begin
    -- Serialize writes against unlinking the relationship.
    perform c.id from public.couples c
    where c.id = p_couple_id and c.ended_at is null
      and exists (
        select 1 from public.couple_members m
        where m.couple_id = c.id and m.user_id = caller and m.ended_at is null
      )
    for share;
    if not found then
        raise exception 'No active relationship' using errcode = '42501';
    end if;
    return caller;
end
$$;

create function coupleworld_private.set_device_sharing(
    p_couple_id uuid, p_field text, p_enabled boolean
)
returns void
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
begin
    if p_field is null or p_field not in ('battery', 'charging') or p_enabled is null then
        raise exception 'Invalid sharing setting' using errcode = '22023';
    end if;
    insert into public.sharing_settings as settings (couple_id, owner_id, share_battery, share_charging)
    values (p_couple_id, caller, p_field = 'battery' and p_enabled, p_field = 'charging' and p_enabled)
    on conflict (couple_id, owner_id) do update set
        share_battery = case when p_field = 'battery' then p_enabled else settings.share_battery end,
        share_charging = case when p_field = 'charging' then p_enabled else settings.share_charging end;

    if not p_enabled then
        update public.device_snapshots set
            battery_percent = case when p_field = 'battery' then null else battery_percent end,
            charging = case when p_field = 'charging' then null else charging end
        where couple_id = p_couple_id and owner_id = caller;
    end if;
end
$$;

create function coupleworld_private.publish_device_snapshot(
    p_couple_id uuid, p_battery_percent integer, p_charging boolean
)
returns boolean
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
    allowed public.sharing_settings%rowtype;
begin
    select * into allowed from public.sharing_settings
    where couple_id = p_couple_id and owner_id = caller for update;
    if not found or not (
        (allowed.share_battery and p_battery_percent is not null)
        or (allowed.share_charging and p_charging is not null)
    ) then
        return false;
    end if;

    insert into public.device_snapshots (couple_id, owner_id, battery_percent, charging, collected_at)
    values (
        p_couple_id, caller,
        case when allowed.share_battery then p_battery_percent end,
        case when allowed.share_charging then p_charging end,
        clock_timestamp()
    )
    on conflict (couple_id, owner_id) do update set
        battery_percent = excluded.battery_percent, charging = excluded.charging,
        collected_at = excluded.collected_at;
    return true;
end
$$;

create function coupleworld_private.get_partner_device_snapshot(p_couple_id uuid)
returns jsonb
language plpgsql stable security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
    result jsonb;
begin
    if not coupleworld_private.is_active_couple_member(p_couple_id) then
        raise exception 'No active relationship' using errcode = '42501';
    end if;
    select jsonb_build_object(
        'battery_percent', case when s.share_battery then d.battery_percent end,
        'charging', case when s.share_charging then d.charging end,
        'collected_at_epoch_ms', (extract(epoch from d.collected_at) * 1000)::bigint
    ) into result
    from public.couple_members m
    join public.sharing_settings s on s.couple_id = m.couple_id and s.owner_id = m.user_id
    join public.device_snapshots d on d.couple_id = m.couple_id and d.owner_id = m.user_id
    where m.couple_id = p_couple_id and m.ended_at is null and m.user_id <> caller
      and ((s.share_battery and d.battery_percent is not null) or (s.share_charging and d.charging is not null));
    return coalesce(result, '{}'::jsonb);
end
$$;

create function public.set_device_sharing(p_couple_id uuid, p_field text, p_enabled boolean)
returns void language sql security invoker set search_path = ''
as $$ select coupleworld_private.set_device_sharing(p_couple_id, p_field, p_enabled) $$;
create function public.publish_device_snapshot(p_couple_id uuid, p_battery_percent integer, p_charging boolean)
returns boolean language sql security invoker set search_path = ''
as $$ select coupleworld_private.publish_device_snapshot(p_couple_id, p_battery_percent, p_charging) $$;
create function public.get_partner_device_snapshot(p_couple_id uuid)
returns jsonb language sql stable security invoker set search_path = ''
as $$ select coupleworld_private.get_partner_device_snapshot(p_couple_id) $$;

revoke all on function coupleworld_private.lock_active_couple(uuid),
    coupleworld_private.set_device_sharing(uuid, text, boolean),
    coupleworld_private.publish_device_snapshot(uuid, integer, boolean),
    coupleworld_private.get_partner_device_snapshot(uuid),
    public.set_device_sharing(uuid, text, boolean), public.publish_device_snapshot(uuid, integer, boolean),
    public.get_partner_device_snapshot(uuid) from public, anon, authenticated;
grant execute on function coupleworld_private.set_device_sharing(uuid, text, boolean),
    coupleworld_private.publish_device_snapshot(uuid, integer, boolean),
    coupleworld_private.get_partner_device_snapshot(uuid),
    public.set_device_sharing(uuid, text, boolean), public.publish_device_snapshot(uuid, integer, boolean),
    public.get_partner_device_snapshot(uuid) to authenticated;

notify pgrst, 'reload schema';
commit;
