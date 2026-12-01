begin;

create table coupleworld_private.device_snapshot_refreshes (
    couple_id uuid not null,
    requester_id uuid not null,
    recipient_id uuid not null,
    id uuid not null,
    expires_at timestamptz not null,
    collected_at timestamptz,
    canceled boolean not null default false,
    primary key (couple_id, requester_id, id),
    foreign key (couple_id, requester_id) references public.couple_members(couple_id, user_id) on delete cascade,
    foreign key (couple_id, recipient_id) references public.couple_members(couple_id, user_id) on delete cascade,
    check (requester_id <> recipient_id)
);

create index device_snapshot_refresh_recipient
    on coupleworld_private.device_snapshot_refreshes (couple_id, recipient_id, expires_at desc);
alter table coupleworld_private.device_snapshot_refreshes enable row level security;
revoke all on coupleworld_private.device_snapshot_refreshes from public, anon, authenticated;

create function coupleworld_private.device_snapshot_refresh_status(
    request coupleworld_private.device_snapshot_refreshes
)
returns jsonb language sql stable set search_path = ''
as $$
    select jsonb_build_object(
        'request_id', request.id,
        'state', case
            when request.canceled then 'not_shared'
            when request.collected_at is not null then 'completed'
            when request.expires_at <= statement_timestamp() then 'stale'
            else 'pending'
        end,
        'expires_at_epoch_ms', floor(extract(epoch from request.expires_at) * 1000)::bigint,
        'collected_at_epoch_ms', case when not request.canceled
            then (extract(epoch from request.collected_at) * 1000)::bigint end
    )
$$;

create function coupleworld_private.request_device_snapshot_refresh(p_couple_id uuid, p_request_id uuid)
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
    if found and (request.canceled or coalesce(sharing.share_battery or sharing.share_charging, false)) then
        return coupleworld_private.device_snapshot_refresh_status(request);
    end if;

    if not coalesce(sharing.share_battery or sharing.share_charging, false) then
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

create function coupleworld_private.get_device_snapshot_refresh(p_couple_id uuid, p_request_id uuid)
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
            and (request.canceled or sharing.share_battery or sharing.share_charging)
    );
end
$$;

create function coupleworld_private.get_pending_device_snapshot_refresh(p_couple_id uuid)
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
        where request.couple_id = p_couple_id and request.recipient_id = caller
            and not request.canceled and request.collected_at is null
            and request.expires_at > statement_timestamp()
        order by request.expires_at desc
        limit 1
    );
end
$$;

create function coupleworld_private.complete_device_snapshot_refresh(
    p_couple_id uuid, p_request_id uuid, p_battery_percent integer, p_charging boolean
)
returns boolean language plpgsql security definer set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
    request coupleworld_private.device_snapshot_refreshes%rowtype;
    snapshot_time timestamptz;
begin
    perform 1 from public.sharing_settings
    where couple_id = p_couple_id and owner_id = caller and (share_battery or share_charging)
    for update;
    if not found then return false; end if;

    select * into request from coupleworld_private.device_snapshot_refreshes
    where couple_id = p_couple_id and recipient_id = caller and id = p_request_id
    for update;
    if not found or request.canceled then return false; end if;
    if request.collected_at is not null then return true; end if;
    if request.expires_at <= clock_timestamp() then return false; end if;
    if not coupleworld_private.publish_device_snapshot(p_couple_id, p_battery_percent, p_charging) then
        return false;
    end if;

    select collected_at into strict snapshot_time
    from public.device_snapshots where couple_id = p_couple_id and owner_id = caller;
    update coupleworld_private.device_snapshot_refreshes set collected_at = snapshot_time
    where couple_id = p_couple_id and requester_id = request.requester_id and id = request.id;
    return true;
end
$$;

create function coupleworld_private.cancel_device_snapshot_refreshes()
returns trigger language plpgsql security definer set search_path = ''
as $$
begin
    update coupleworld_private.device_snapshot_refreshes set canceled = true
    where couple_id = new.couple_id and recipient_id = new.owner_id
        and not canceled and expires_at > statement_timestamp();
    return new;
end
$$;

create trigger cancel_device_snapshot_refreshes
after update on public.sharing_settings for each row
when ((old.share_battery or old.share_charging) and not new.share_battery and not new.share_charging)
execute function coupleworld_private.cancel_device_snapshot_refreshes();

create function public.request_device_snapshot_refresh(p_couple_id uuid, p_request_id uuid)
returns jsonb language sql security invoker set search_path = ''
as $$ select coupleworld_private.request_device_snapshot_refresh(p_couple_id, p_request_id) $$;
create function public.get_device_snapshot_refresh(p_couple_id uuid, p_request_id uuid)
returns jsonb language sql stable security invoker set search_path = ''
as $$ select coupleworld_private.get_device_snapshot_refresh(p_couple_id, p_request_id) $$;
create function public.get_pending_device_snapshot_refresh(p_couple_id uuid)
returns jsonb language sql stable security invoker set search_path = ''
as $$ select coupleworld_private.get_pending_device_snapshot_refresh(p_couple_id) $$;
create function public.complete_device_snapshot_refresh(
    p_couple_id uuid, p_request_id uuid, p_battery_percent integer, p_charging boolean
)
returns boolean language sql security invoker set search_path = ''
as $$ select coupleworld_private.complete_device_snapshot_refresh(p_couple_id, p_request_id, p_battery_percent, p_charging) $$;

revoke all on function coupleworld_private.device_snapshot_refresh_status(coupleworld_private.device_snapshot_refreshes),
    coupleworld_private.cancel_device_snapshot_refreshes() from public, anon, authenticated;

revoke all on function
    coupleworld_private.request_device_snapshot_refresh(uuid, uuid),
    coupleworld_private.get_device_snapshot_refresh(uuid, uuid),
    coupleworld_private.get_pending_device_snapshot_refresh(uuid),
    coupleworld_private.complete_device_snapshot_refresh(uuid, uuid, integer, boolean),
    public.request_device_snapshot_refresh(uuid, uuid),
    public.get_device_snapshot_refresh(uuid, uuid),
    public.get_pending_device_snapshot_refresh(uuid),
    public.complete_device_snapshot_refresh(uuid, uuid, integer, boolean) from public, anon, authenticated;

grant execute on function
    coupleworld_private.request_device_snapshot_refresh(uuid, uuid),
    coupleworld_private.get_device_snapshot_refresh(uuid, uuid),
    coupleworld_private.get_pending_device_snapshot_refresh(uuid),
    coupleworld_private.complete_device_snapshot_refresh(uuid, uuid, integer, boolean),
    public.request_device_snapshot_refresh(uuid, uuid),
    public.get_device_snapshot_refresh(uuid, uuid),
    public.get_pending_device_snapshot_refresh(uuid),
    public.complete_device_snapshot_refresh(uuid, uuid, integer, boolean) to authenticated;

notify pgrst, 'reload schema';
commit;
