begin;

alter table public.sharing_settings add column share_usage boolean not null default false;
alter table public.device_snapshots add column today_usage_seconds integer check (today_usage_seconds between 0 and 172800);

create or replace function coupleworld_private.set_device_sharing(
    p_couple_id uuid, p_field text, p_enabled boolean
)
returns void
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
begin
    if p_field is null or p_field not in ('battery', 'charging', 'usage') or p_enabled is null then
        raise exception 'Invalid sharing setting' using errcode = '22023';
    end if;
    insert into public.sharing_settings as settings (couple_id, owner_id, share_battery, share_charging, share_usage)
    values (p_couple_id, caller, p_field = 'battery' and p_enabled, p_field = 'charging' and p_enabled, p_field = 'usage' and p_enabled)
    on conflict (couple_id, owner_id) do update set
        share_battery = case when p_field = 'battery' then p_enabled else settings.share_battery end,
        share_charging = case when p_field = 'charging' then p_enabled else settings.share_charging end,
        share_usage = case when p_field = 'usage' then p_enabled else settings.share_usage end;

    if not p_enabled then
        update public.device_snapshots set
            battery_percent = case when p_field = 'battery' then null else battery_percent end,
            charging = case when p_field = 'charging' then null else charging end,
            today_usage_seconds = case when p_field = 'usage' then null else today_usage_seconds end
        where couple_id = p_couple_id and owner_id = caller;
    end if;
end
$$;

create function coupleworld_private.publish_device_snapshot(
    p_couple_id uuid, p_battery_percent integer, p_charging boolean, p_today_usage_seconds integer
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
    if not found then return false; end if;
    if not (
        (allowed.share_usage and p_today_usage_seconds is not null)
        or (allowed.share_battery and p_battery_percent is not null)
        or (allowed.share_charging and p_charging is not null)
    ) then
        if allowed.share_usage then
            update public.device_snapshots set today_usage_seconds = null
            where couple_id = p_couple_id and owner_id = caller;
        end if;
        return false;
    end if;

    insert into public.device_snapshots (couple_id, owner_id, battery_percent, charging, today_usage_seconds, collected_at)
    values (
        p_couple_id, caller,
        case when allowed.share_battery then p_battery_percent end,
        case when allowed.share_charging then p_charging end,
        case when allowed.share_usage then p_today_usage_seconds end,
        clock_timestamp()
    )
    on conflict (couple_id, owner_id) do update set
        battery_percent = excluded.battery_percent, charging = excluded.charging,
        today_usage_seconds = excluded.today_usage_seconds,
        collected_at = excluded.collected_at;
    return true;
end
$$;

create or replace function coupleworld_private.get_partner_device_snapshot(p_couple_id uuid)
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
        'today_usage_seconds', case when s.share_usage then d.today_usage_seconds end,
        'collected_at_epoch_ms', (extract(epoch from d.collected_at) * 1000)::bigint
    ) into result
    from public.couple_members m
    join public.sharing_settings s on s.couple_id = m.couple_id and s.owner_id = m.user_id
    join public.device_snapshots d on d.couple_id = m.couple_id and d.owner_id = m.user_id
    where m.couple_id = p_couple_id and m.ended_at is null and m.user_id <> caller
      and ((s.share_battery and d.battery_percent is not null) or (s.share_charging and d.charging is not null)
        or (s.share_usage and d.today_usage_seconds is not null));
    return coalesce(result, '{}'::jsonb);
end
$$;

create or replace function coupleworld_private.request_device_snapshot_refresh(p_couple_id uuid, p_request_id uuid)
returns jsonb language plpgsql security definer set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
    sharing public.sharing_settings%rowtype;
    request coupleworld_private.device_snapshot_refreshes%rowtype;
begin
    if p_request_id is null then
        raise exception 'A request ID is required' using errcode = '22023';
    end if;

    -- Serialize requests and completions against changes to the recipient's consent.
    select settings.* into sharing
    from public.couple_members member
    join public.sharing_settings settings on settings.couple_id = member.couple_id
        and settings.owner_id = member.user_id
    where member.couple_id = p_couple_id and member.user_id <> caller and member.ended_at is null
    for update of settings;

    select * into request from coupleworld_private.device_snapshot_refreshes
    where couple_id = p_couple_id and requester_id = caller and id = p_request_id;
    if found and (request.canceled or coalesce(sharing.share_battery or sharing.share_charging or sharing.share_usage, false)) then
        return coupleworld_private.device_snapshot_refresh_status(request);
    end if;

    if not coalesce(sharing.share_battery or sharing.share_charging or sharing.share_usage, false) then
        return jsonb_build_object('state', 'not_shared');
    end if;

    select * into request from coupleworld_private.device_snapshot_refreshes
    where couple_id = p_couple_id and recipient_id = sharing.owner_id
        and not canceled and expires_at > clock_timestamp()
    order by expires_at desc
    limit 1;
    if found then
        return coupleworld_private.device_snapshot_refresh_status(request);
    end if;

    delete from coupleworld_private.device_snapshot_refreshes
    where couple_id = p_couple_id and recipient_id = sharing.owner_id
        and expires_at < clock_timestamp() - interval '1 day';

    insert into coupleworld_private.device_snapshot_refreshes (couple_id, requester_id, recipient_id, id, expires_at)
    values (p_couple_id, caller, sharing.owner_id, p_request_id, clock_timestamp() + interval '12 seconds')
    returning * into request;
    return coupleworld_private.device_snapshot_refresh_status(request);
end
$$;

create or replace function coupleworld_private.get_device_snapshot_refresh(p_couple_id uuid, p_request_id uuid)
returns jsonb language plpgsql stable security definer set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
begin
    if not coupleworld_private.is_active_couple_member(p_couple_id) then
        raise exception 'No active relationship' using errcode = '42501';
    end if;

    return (
        select coupleworld_private.device_snapshot_refresh_status(request)
        from coupleworld_private.device_snapshot_refreshes request
        join public.sharing_settings sharing on sharing.couple_id = request.couple_id
            and sharing.owner_id = request.recipient_id
        where request.couple_id = p_couple_id and request.requester_id = caller and request.id = p_request_id
            and (request.canceled or sharing.share_battery or sharing.share_charging or sharing.share_usage)
    );
end
$$;

create function coupleworld_private.complete_device_snapshot_refresh(
    p_couple_id uuid, p_request_id uuid, p_battery_percent integer, p_charging boolean, p_today_usage_seconds integer
)
returns boolean language plpgsql security definer set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
    request coupleworld_private.device_snapshot_refreshes%rowtype;
    snapshot_time timestamptz;
begin
    perform 1 from public.sharing_settings
    where couple_id = p_couple_id and owner_id = caller and (share_battery or share_charging or share_usage)
    for update;
    if not found then return false; end if;

    select * into request from coupleworld_private.device_snapshot_refreshes
    where couple_id = p_couple_id and recipient_id = caller and id = p_request_id
    for update;
    if not found or request.canceled then return false; end if;
    if request.collected_at is not null then return true; end if;
    if request.expires_at <= clock_timestamp() then return false; end if;
    if not coupleworld_private.publish_device_snapshot(p_couple_id, p_battery_percent, p_charging, p_today_usage_seconds) then
        return false;
    end if;

    select collected_at into strict snapshot_time
    from public.device_snapshots where couple_id = p_couple_id and owner_id = caller;
    update coupleworld_private.device_snapshot_refreshes set collected_at = snapshot_time
    where couple_id = p_couple_id and requester_id = request.requester_id and id = request.id;
    return true;
end
$$;

-- Existing mobile versions continue to use the same function signatures.
create or replace function coupleworld_private.publish_device_snapshot(
    p_couple_id uuid, p_battery_percent integer, p_charging boolean
)
returns boolean language sql security definer set search_path = ''
as $$ select coupleworld_private.publish_device_snapshot(p_couple_id, p_battery_percent, p_charging, null) $$;

create or replace function coupleworld_private.complete_device_snapshot_refresh(
    p_couple_id uuid, p_request_id uuid, p_battery_percent integer, p_charging boolean
)
returns boolean language sql security definer set search_path = ''
as $$ select coupleworld_private.complete_device_snapshot_refresh(p_couple_id, p_request_id, p_battery_percent, p_charging, null) $$;

create function public.publish_device_snapshot(
    p_couple_id uuid, p_battery_percent integer, p_charging boolean, p_today_usage_seconds integer
)
returns boolean language sql security invoker set search_path = ''
as $$ select coupleworld_private.publish_device_snapshot(p_couple_id, p_battery_percent, p_charging, p_today_usage_seconds) $$;

create function public.complete_device_snapshot_refresh(
    p_couple_id uuid, p_request_id uuid, p_battery_percent integer, p_charging boolean, p_today_usage_seconds integer
)
returns boolean language sql security invoker set search_path = ''
as $$ select coupleworld_private.complete_device_snapshot_refresh(p_couple_id, p_request_id, p_battery_percent, p_charging, p_today_usage_seconds) $$;

drop trigger cancel_device_snapshot_refreshes on public.sharing_settings;
create trigger cancel_device_snapshot_refreshes
after update on public.sharing_settings for each row
when (
    (old.share_battery or old.share_charging or old.share_usage)
    and not (new.share_battery or new.share_charging or new.share_usage)
)
execute function coupleworld_private.cancel_device_snapshot_refreshes();

revoke all on function coupleworld_private.publish_device_snapshot(uuid, integer, boolean, integer),
    coupleworld_private.complete_device_snapshot_refresh(uuid, uuid, integer, boolean, integer),
    public.publish_device_snapshot(uuid, integer, boolean, integer),
    public.complete_device_snapshot_refresh(uuid, uuid, integer, boolean, integer) from public, anon, authenticated;
grant execute on function coupleworld_private.publish_device_snapshot(uuid, integer, boolean, integer),
    coupleworld_private.complete_device_snapshot_refresh(uuid, uuid, integer, boolean, integer),
    public.publish_device_snapshot(uuid, integer, boolean, integer),
    public.complete_device_snapshot_refresh(uuid, uuid, integer, boolean, integer) to authenticated;

notify pgrst, 'reload schema';
commit;
