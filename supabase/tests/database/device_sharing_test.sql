begin;
select '1..1';

create function pg_temp.check_sharing(condition boolean, description text)
returns void language plpgsql
as $$
begin
    if condition is distinct from true then
        raise exception 'Device sharing test failed: %', description;
    end if;
end
$$;

create function pg_temp.test_device_sharing()
returns text language plpgsql
as $$
declare
    alice constant uuid := 'a6910000-72ed-417b-8f8d-4f0334c41001';
    bob constant uuid := 'a6910000-72ed-417b-8f8d-4f0334c41002';
    stranger constant uuid := 'a6910000-72ed-417b-8f8d-4f0334c41003';
    couple uuid;
    code text;
    snapshot jsonb;
begin
    insert into auth.users (id) values (alice), (bob), (stranger);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    code := public.create_pair_invite() ->> 'code';
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    couple := (public.redeem_pair_invite(code) ->> 'couple_id')::uuid;
    perform pg_temp.check_sharing(couple is not null, 'test accounts paired');

    perform pg_temp.check_sharing(not public.publish_device_snapshot(couple, 50, false),
        'publish reports no permitted fields when sharing is disabled');
    perform pg_temp.check_sharing((select count(*) from public.device_snapshots) = 0,
        'default settings keep device data local');
    perform public.set_device_sharing(couple, 'battery', true);
    perform pg_temp.check_sharing(public.publish_device_snapshot(couple, 82, true),
        'publish reports success for opted-in battery level');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    snapshot := public.get_partner_device_snapshot(couple);
    perform pg_temp.check_sharing(snapshot ->> 'battery_percent' = '82'
        and snapshot ->> 'charging' is null and snapshot ->> 'collected_at_epoch_ms' is not null,
        'partner sees only the independently opted-in field');
    perform pg_temp.check_sharing((select count(*) from public.device_snapshots) = 0
        and (select count(*) from public.sharing_settings) = 0,
        'partner cannot query raw snapshots or consent settings');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', stranger)::text, true);
    begin
        perform public.get_partner_device_snapshot(couple);
        raise exception 'Unrelated user unexpectedly read snapshot';
    exception when insufficient_privilege then
        null;
    end;
    begin
        perform public.set_device_sharing(couple, 'battery', true);
        raise exception 'Unrelated user unexpectedly wrote sharing settings';
    exception when insufficient_privilege then
        null;
    end;

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.set_device_sharing(couple, 'charging', true);
    perform public.publish_device_snapshot(couple, 81, false);
    perform public.set_device_sharing(couple, 'battery', false);
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    snapshot := public.get_partner_device_snapshot(couple);
    perform pg_temp.check_sharing(snapshot ->> 'battery_percent' is null and snapshot ->> 'charging' = 'false',
        'next read immediately removes revoked field and preserves independent consent');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.set_device_sharing(couple, 'battery', true);
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.check_sharing(public.get_partner_device_snapshot(couple) ->> 'battery_percent' is null,
        'reenabling does not restore an old snapshot');
    perform pg_temp.check_sharing(public.unlink_couple(couple), 'test accounts unlinked');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    begin
        perform public.get_partner_device_snapshot(couple);
        raise exception 'Former partner unexpectedly retained access';
    exception when insufficient_privilege then
        null;
    end;
    begin
        perform public.publish_device_snapshot(couple, 80, true);
        raise exception 'Publish to ended couple unexpectedly allowed';
    exception when insufficient_privilege then
        null;
    end;

    return 'ok 1 - opt-in, field projection, immediate revocation, RLS and unlink';
end
$$;

select pg_temp.test_device_sharing();
rollback;
