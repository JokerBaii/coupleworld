begin;

alter table public.sharing_settings add column location_consent_token uuid;

create table coupleworld_private.location_snapshots (
    couple_id uuid not null,
    owner_id uuid not null,
    latitude_hundredths integer not null check (latitude_hundredths between -9000 and 9000),
    longitude_hundredths integer not null check (longitude_hundredths between -18000 and 18000),
    captured_at timestamptz not null,
    primary key (couple_id, owner_id),
    foreign key (couple_id, owner_id) references public.couple_members(couple_id, user_id) on delete cascade
);

alter table coupleworld_private.location_snapshots enable row level security;
revoke all on coupleworld_private.location_snapshots from public, anon, authenticated;

create function coupleworld_private.set_location_sharing(p_couple_id uuid, p_enabled boolean)
returns uuid language plpgsql security definer set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
    consent uuid;
begin
    if p_enabled is null then raise exception 'A sharing setting is required' using errcode = '22023'; end if;

    insert into public.sharing_settings as settings (couple_id, owner_id, location_consent_token)
    values (p_couple_id, caller, case when p_enabled then gen_random_uuid() end)
    on conflict (couple_id, owner_id) do update set
        location_consent_token = case when p_enabled
            then coalesce(settings.location_consent_token, excluded.location_consent_token) end
    returning location_consent_token into consent;

    if not p_enabled then
        delete from coupleworld_private.location_snapshots where couple_id = p_couple_id and owner_id = caller;
    end if;
    return consent;
end
$$;

create function coupleworld_private.publish_location_snapshot(
    p_couple_id uuid, p_consent_token uuid, p_latitude_hundredths integer,
    p_longitude_hundredths integer, p_captured_at_epoch_ms bigint
)
returns boolean language plpgsql security definer set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
    now_ms bigint;
begin
    perform 1 from public.sharing_settings
    where couple_id = p_couple_id and owner_id = caller and location_consent_token = p_consent_token
    for update;
    if not found then return false; end if;

    now_ms := (extract(epoch from clock_timestamp()) * 1000)::bigint;
    if p_captured_at_epoch_ms is null
        or p_captured_at_epoch_ms not between now_ms - 120000 and now_ms + 30000 then
        return false;
    end if;

    insert into coupleworld_private.location_snapshots as snapshot (
        couple_id, owner_id, latitude_hundredths, longitude_hundredths, captured_at
    ) values (
        p_couple_id, caller, p_latitude_hundredths, p_longitude_hundredths,
        to_timestamp(p_captured_at_epoch_ms / 1000.0)
    )
    on conflict (couple_id, owner_id) do update set
        latitude_hundredths = excluded.latitude_hundredths,
        longitude_hundredths = excluded.longitude_hundredths,
        captured_at = excluded.captured_at
    where excluded.captured_at > snapshot.captured_at;
    return found;
end
$$;

create function coupleworld_private.get_partner_location_snapshot(p_couple_id uuid)
returns jsonb language plpgsql stable security definer set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
    snapshot coupleworld_private.location_snapshots%rowtype;
begin
    if not coupleworld_private.is_active_couple_member(p_couple_id) then
        raise exception 'No active relationship' using errcode = '42501';
    end if;

    select location.* into snapshot
    from coupleworld_private.location_snapshots location
    join public.sharing_settings sharing on sharing.couple_id = location.couple_id
        and sharing.owner_id = location.owner_id and sharing.location_consent_token is not null
    join public.couple_members member on member.couple_id = location.couple_id
        and member.user_id = location.owner_id and member.ended_at is null
    where location.couple_id = p_couple_id and location.owner_id <> caller;
    if not found then return jsonb_build_object('state', 'unavailable'); end if;
    if snapshot.captured_at <= statement_timestamp() - interval '24 hours' then
        return jsonb_build_object('state', 'stale');
    end if;

    return jsonb_build_object(
        'state', 'available',
        'latitude_hundredths', snapshot.latitude_hundredths,
        'longitude_hundredths', snapshot.longitude_hundredths,
        'captured_at_epoch_ms', (extract(epoch from snapshot.captured_at) * 1000)::bigint
    );
end
$$;

create function coupleworld_private.clear_locations_on_unlink()
returns trigger language plpgsql security definer set search_path = ''
as $$
begin
    delete from coupleworld_private.location_snapshots where couple_id = new.id;
    update public.sharing_settings set location_consent_token = null
    where couple_id = new.id and location_consent_token is not null;
    return new;
end
$$;

create trigger clear_locations_on_unlink
after update of ended_at on public.couples for each row
when (old.ended_at is null and new.ended_at is not null)
execute function coupleworld_private.clear_locations_on_unlink();

create function public.set_location_sharing(p_couple_id uuid, p_enabled boolean)
returns uuid language sql security invoker set search_path = ''
as $$ select coupleworld_private.set_location_sharing(p_couple_id, p_enabled) $$;

create function public.publish_location_snapshot(
    p_couple_id uuid, p_consent_token uuid, p_latitude_hundredths integer,
    p_longitude_hundredths integer, p_captured_at_epoch_ms bigint
)
returns boolean language sql security invoker set search_path = ''
as $$
    select coupleworld_private.publish_location_snapshot(p_couple_id, p_consent_token,
        p_latitude_hundredths, p_longitude_hundredths, p_captured_at_epoch_ms)
$$;

create function public.get_partner_location_snapshot(p_couple_id uuid)
returns jsonb language sql stable security invoker set search_path = ''
as $$ select coupleworld_private.get_partner_location_snapshot(p_couple_id) $$;

revoke all on function coupleworld_private.clear_locations_on_unlink() from public, anon, authenticated;
revoke all on function coupleworld_private.set_location_sharing(uuid, boolean),
    coupleworld_private.publish_location_snapshot(uuid, uuid, integer, integer, bigint),
    coupleworld_private.get_partner_location_snapshot(uuid), public.set_location_sharing(uuid, boolean),
    public.publish_location_snapshot(uuid, uuid, integer, integer, bigint),
    public.get_partner_location_snapshot(uuid) from public, anon, authenticated;
grant execute on function coupleworld_private.set_location_sharing(uuid, boolean),
    coupleworld_private.publish_location_snapshot(uuid, uuid, integer, integer, bigint),
    coupleworld_private.get_partner_location_snapshot(uuid), public.set_location_sharing(uuid, boolean),
    public.publish_location_snapshot(uuid, uuid, integer, integer, bigint),
    public.get_partner_location_snapshot(uuid) to authenticated;

notify pgrst, 'reload schema';
commit;
