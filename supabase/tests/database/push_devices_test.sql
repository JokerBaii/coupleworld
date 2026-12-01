begin;
select '1..1';

create function pg_temp.test_push_devices()
returns text language plpgsql
as $$
declare
    alice constant uuid := 'd2720000-b7f2-4d5d-a080-274bde329701';
    bob constant uuid := 'd2720000-b7f2-4d5d-a080-274bde329702';
    phone constant uuid := 'd2720000-b7f2-4d5d-a080-274bde329711';
    replacement constant uuid := 'd2720000-b7f2-4d5d-a080-274bde329712';
begin
    insert into auth.users (id) values (alice), (bob);

    set local role anon;
    begin
        perform public.register_push_device('vivo', phone, 'test-token-for-vivo');
        raise exception 'Anonymous push registration unexpectedly allowed';
    exception when insufficient_privilege then
        null;
    end;

    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform public.register_push_device('vivo', phone, 'test-token-for-vivo');
    if not public.is_push_device_registered('vivo', phone) then
        raise exception 'Device not registered for authenticated owner';
    end if;
    begin
        perform registration_token from coupleworld_private.push_devices;
        raise exception 'Push token exposed to client';
    exception when insufficient_privilege then
        null;
    end;

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    if public.is_push_device_registered('vivo', phone) then
        raise exception 'Another account can read device status';
    end if;
    perform public.unregister_push_device('vivo', phone);
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    if not public.is_push_device_registered('vivo', phone) then
        raise exception 'Another account removed a device';
    end if;
    perform public.register_push_device('vivo', phone, 'rotated-token-for-vivo');
    perform public.register_push_device('vivo', replacement, 'rotated-token-for-vivo');
    if public.is_push_device_registered('vivo', phone)
       or not public.is_push_device_registered('vivo', replacement) then
        raise exception 'Reinstalled device with the same vendor token did not supersede old registration';
    end if;
    perform public.unregister_push_device('vivo', replacement);
    if public.is_push_device_registered('vivo', replacement) then
        raise exception 'Device remains registered after removal';
    end if;

    return 'ok 1 - vendor registration, token rotation, reinstall, owner isolation and removal';
end
$$;

select pg_temp.test_push_devices();
rollback;
