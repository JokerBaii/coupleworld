begin;

create table coupleworld_private.push_devices (
    provider text not null check (provider in ('vivo', 'xiaomi')),
    installation_id uuid not null,
    owner_id uuid not null references auth.users(id) on delete cascade,
    registration_token text not null check (length(registration_token) between 8 and 512),
    last_registered_at timestamptz not null default now(),
    primary key (provider, installation_id),
    unique (provider, registration_token)
);

create index push_devices_owner on coupleworld_private.push_devices (owner_id);
alter table coupleworld_private.push_devices enable row level security;
revoke all on coupleworld_private.push_devices from public, anon, authenticated;

create function coupleworld_private.register_push_device(
    p_provider text, p_installation_id uuid, p_token text
)
returns void
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.pairing_user();
begin
    if p_provider is null or p_provider not in ('vivo', 'xiaomi') or p_installation_id is null
       or p_token is null or length(p_token) not between 8 and 512
       or p_token !~ '^[[:graph:]]+$' then
        raise exception 'Invalid push device' using errcode = '22023';
    end if;

    -- One vendor token can only route notifications to one current account.
    -- A reinstall can supply a new installation ID for the same vendor token.
    perform pg_advisory_xact_lock(81647, 2);
    delete from coupleworld_private.push_devices
    where provider = p_provider and (installation_id = p_installation_id or registration_token = p_token);
    insert into coupleworld_private.push_devices (provider, installation_id, owner_id, registration_token)
    values (p_provider, p_installation_id, caller, p_token);
end
$$;

create function coupleworld_private.is_push_device_registered(p_provider text, p_installation_id uuid)
returns boolean
language sql stable security definer
set search_path = ''
as $$
    select exists (
        select 1 from coupleworld_private.push_devices
        where provider = p_provider and installation_id = p_installation_id
          and owner_id = coupleworld_private.pairing_user()
    )
$$;

create function coupleworld_private.unregister_push_device(p_provider text, p_installation_id uuid)
returns void
language sql security definer
set search_path = ''
as $$
    delete from coupleworld_private.push_devices
    where provider = p_provider and installation_id = p_installation_id
      and owner_id = coupleworld_private.pairing_user()
$$;

create function public.register_push_device(p_provider text, p_installation_id uuid, p_token text)
returns void language sql security invoker set search_path = ''
as $$ select coupleworld_private.register_push_device(p_provider, p_installation_id, p_token) $$;
create function public.is_push_device_registered(p_provider text, p_installation_id uuid)
returns boolean language sql stable security invoker set search_path = ''
as $$ select coupleworld_private.is_push_device_registered(p_provider, p_installation_id) $$;
create function public.unregister_push_device(p_provider text, p_installation_id uuid)
returns void language sql security invoker set search_path = ''
as $$ select coupleworld_private.unregister_push_device(p_provider, p_installation_id) $$;

revoke all on function coupleworld_private.register_push_device(text, uuid, text),
    coupleworld_private.is_push_device_registered(text, uuid),
    coupleworld_private.unregister_push_device(text, uuid),
    public.register_push_device(text, uuid, text), public.is_push_device_registered(text, uuid),
    public.unregister_push_device(text, uuid) from public, anon, authenticated;
grant execute on function coupleworld_private.register_push_device(text, uuid, text),
    coupleworld_private.is_push_device_registered(text, uuid),
    coupleworld_private.unregister_push_device(text, uuid),
    public.register_push_device(text, uuid, text), public.is_push_device_registered(text, uuid),
    public.unregister_push_device(text, uuid) to authenticated;

notify pgrst, 'reload schema';
commit;
