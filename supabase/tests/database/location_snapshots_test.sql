begin;
select '1..1';

create function pg_temp.require_location(condition boolean, detail text)
returns void language plpgsql as $$
begin
    if condition is distinct from true then raise exception '%', detail; end if;
end
$$;

create function pg_temp.test_location_snapshots()
returns text language plpgsql as $$
declare
    alice uuid := gen_random_uuid();
    bob uuid := gen_random_uuid();
    outsider uuid := gen_random_uuid();
    couple uuid;
    code text;
    consent uuid;
    newer_consent uuid;
    capture_ms bigint := (extract(epoch from clock_timestamp()) * 1000)::bigint;
    result jsonb;
begin
    insert into auth.users (id) values (alice), (bob), (outsider);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    code := public.create_pair_invite()->>'code';
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    couple := (public.redeem_pair_invite(code)->>'couple_id')::uuid;
    perform pg_temp.require_location(not public.publish_location_snapshot(couple, gen_random_uuid(), 3000, 12000, capture_ms),
        'Publishing requires location opt-in');
    consent := public.set_location_sharing(couple, true);
    perform pg_temp.require_location(public.set_location_sharing(couple, true) = consent,
        'Repeating opt-in keeps the active consent epoch');
    perform pg_temp.require_location(not public.publish_location_snapshot(couple, consent, 3000, 12000, capture_ms - 120001),
        'Stale captures are rejected');
    perform pg_temp.require_location(not public.publish_location_snapshot(couple, consent, 3000, 12000, capture_ms + 31000),
        'Future captures are rejected');
    perform pg_temp.require_location(public.publish_location_snapshot(couple, consent, 3000, 12000, capture_ms),
        'A fresh approximate capture can be published');
    perform pg_temp.require_location(not public.publish_location_snapshot(couple, consent, 3002, 12005, capture_ms - 1),
        'Older captures cannot overwrite the latest location');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', outsider)::text, true);
    begin
        perform public.get_partner_location_snapshot(couple);
        raise exception 'Outsider can read a location';
    exception when insufficient_privilege then null;
    end;

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    result := public.get_partner_location_snapshot(couple);
    perform pg_temp.require_location(result @> '{"state":"available","latitude_hundredths":3000,"longitude_hundredths":12000}'
        and (result->>'captured_at_epoch_ms')::bigint = capture_ms, 'Recipient sees approximate coordinates and capturedAt');
    perform pg_temp.require_location(not public.publish_location_snapshot(couple, consent, 3000, 12000, capture_ms),
        'A partner cannot publish using another owner’s consent token');

    reset role;
    update coupleworld_private.location_snapshots set captured_at = now() - interval '25 hours' where owner_id = bob;
    set local role authenticated;
    perform pg_temp.require_location(public.get_partner_location_snapshot(couple) = '{"state":"stale"}'::jsonb,
        'Expired positions expose neither coordinates nor a timestamp');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.set_location_sharing(couple, false);
    newer_consent := public.set_location_sharing(couple, true);
    perform pg_temp.require_location(newer_consent <> consent
        and not public.publish_location_snapshot(couple, consent, 3000, 12000, capture_ms),
        'Revocation invalidates in-flight captures even when sharing is enabled again');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_location(public.get_partner_location_snapshot(couple) = '{"state":"unavailable"}'::jsonb,
        'Revocation removes the previously shared location');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.publish_location_snapshot(couple, newer_consent, 3100, 12100, capture_ms);
    perform public.unlink_couple(couple);
    begin
        perform public.get_partner_location_snapshot(couple);
        raise exception 'Unlinked user can read a location';
    exception when insufficient_privilege then null;
    end;
    reset role;
    perform pg_temp.require_location(not exists (
        select 1 from coupleworld_private.location_snapshots where couple_id = couple
    ), 'Unlink physically removes both locations');

    return 'ok 1 - location consent, capture freshness, projection, revocation, and unlink';
end
$$;

select pg_temp.test_location_snapshots();
rollback;
