begin;
select '1..1';

create function pg_temp.require_usage(condition boolean, detail text)
returns void language plpgsql as $$
begin
    if condition is distinct from true then raise exception '%', detail; end if;
end
$$;

create function pg_temp.test_device_usage_sharing()
returns text language plpgsql as $$
declare
    alice uuid := gen_random_uuid();
    bob uuid := gen_random_uuid();
    couple uuid;
    code text;
begin
    perform pg_temp.require_usage(
        to_regclass('coupleworld_private.device_snapshot_refreshes') is null
        and to_regprocedure('public.request_device_snapshot_refresh(uuid,uuid)') is null,
        'The retired refresh table and RPC are absent');
    insert into auth.users (id) values (alice), (bob);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    code := public.create_pair_invite()->>'code';
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    couple := (public.redeem_pair_invite(code)->>'couple_id')::uuid;
    perform pg_temp.require_usage(not public.publish_device_snapshot(couple, null, null, 300),
        'Usage-only publication requires independent opt-in');
    perform public.set_device_sharing(couple, 'usage', true);
    perform pg_temp.require_usage(public.publish_device_snapshot(couple, null, null, 300),
        'Usage can be shared without battery or charging consent');
    begin
        perform public.publish_device_snapshot(couple, null, null, -1);
        raise exception 'An invalid duration was accepted';
    exception when check_violation then null;
    end;

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_usage(public.get_partner_device_snapshot(couple) @> '{"today_usage_seconds":300}',
        'Partner reads the authorized duration');
    perform pg_temp.require_usage(not exists (
        select 1 from public.device_snapshots s where s.couple_id = couple and s.owner_id = bob
    ), 'Direct RLS still limits raw usage reads to the owner');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform pg_temp.require_usage(public.publish_device_snapshot(couple, 50, false, 0),
        'Automatic publication accepts an authorized zero duration');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_usage(public.get_partner_device_snapshot(couple) @>
        '{"today_usage_seconds":0,"battery_percent":null,"charging":null}',
        'Automatic publication includes only independently authorized usage');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform pg_temp.require_usage(not public.publish_device_snapshot(couple, null, null, null),
        'Unavailable readings must not count as a new snapshot');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_usage(public.get_partner_device_snapshot(couple) = '{}'::jsonb,
        'Reporting unavailable usage removes the previous usage value');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.set_device_sharing(couple, 'battery', true);
    perform public.publish_device_snapshot(couple, 76, null, 100);
    perform public.set_device_sharing(couple, 'usage', false);
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_usage(public.get_partner_device_snapshot(couple) @> '{"battery_percent":76,"today_usage_seconds":null}',
        'Turning off usage removes it without revoking battery');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.set_device_sharing(couple, 'usage', true);
    perform pg_temp.require_usage(public.publish_device_snapshot(couple, 74, null),
        'Older clients can still publish with their original RPC arguments');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_usage(public.get_partner_device_snapshot(couple) @> '{"battery_percent":74,"today_usage_seconds":null}',
        'Re-enabling usage cannot resurrect the old duration');
    return 'ok 1 - independent usage consent, automatic publication, unavailable readings, and legacy clients';
end
$$;

select pg_temp.test_device_usage_sharing();
rollback;
