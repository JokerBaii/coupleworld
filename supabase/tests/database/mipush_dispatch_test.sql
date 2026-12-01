begin;
select '1..1';

create function pg_temp.test_mipush_dispatch()
returns text
language plpgsql
as $$
declare
    alice constant uuid := '617d0000-33a1-4566-8c79-a9d596003001';
    bob constant uuid := '617d0000-33a1-4566-8c79-a9d596003002';
    xiaomi_phone constant uuid := '617d0000-33a1-4566-8c79-a9d596003003';
    test_event constant uuid := '617d0000-33a1-4566-8c79-a9d596003010';
    couple uuid;
    code text;
    picked record;
begin
    insert into auth.users (id) values (alice), (bob);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    code := public.create_pair_invite() ->> 'code';
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    couple := (public.redeem_pair_invite(code) ->> 'couple_id')::uuid;
    perform public.register_push_device('vivo', gen_random_uuid(), 'vivo-test-route');
    perform public.register_push_device('xiaomi', xiaomi_phone, 'mipush-test-route');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform public.send_interaction(couple, alice, test_event, 'hug', null, '');
    begin
        perform public.claim_interaction_push_jobs(array['xiaomi']);
        raise exception 'Client unexpectedly received vendor tokens';
    exception when insufficient_privilege then
        null;
    end;

    set local role service_role;
    select * into strict picked from public.claim_interaction_push_jobs() where event_id = test_event;
    if picked.registration_token <> 'vivo-test-route' then
        raise exception 'Legacy worker must only claim vivo jobs';
    end if;
    perform public.finish_interaction_push_job(picked.id, picked.lease_token, 'sent');

    select * into strict picked from public.claim_interaction_push_jobs(array['xiaomi']) where event_id = test_event;
    if picked.provider <> 'xiaomi' or picked.registration_token <> 'mipush-test-route' then
        raise exception 'MiPush worker did not receive the correct route';
    end if;

    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.register_push_device('xiaomi', xiaomi_phone, 'mipush-test-rotated');
    set local role service_role;
    if public.confirm_interaction_push_job(picked.id, picked.lease_token, picked.registration_token) is not null then
        raise exception 'Token rotation did not revoke the claimed MiPush route';
    end if;
    perform public.finish_interaction_push_job(picked.id, picked.lease_token, 'invalid_registration', picked.registration_token);
    set local role authenticated;
    if not public.is_push_device_registered('xiaomi', xiaomi_phone) then
        raise exception 'Old failed push deleted the newer registration';
    end if;

    return 'ok 1 - isolated MiPush dispatch, legacy compatibility and token rotation';
end
$$;

select pg_temp.test_mipush_dispatch();
rollback;
