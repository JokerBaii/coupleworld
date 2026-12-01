begin;
select '1..1';

create function pg_temp.require_refresh(condition boolean, detail text)
returns void language plpgsql as $$
begin
    if condition is distinct from true then raise exception '%', detail; end if;
end
$$;

create function pg_temp.test_device_snapshot_refresh()
returns text language plpgsql as $$
declare
    alice uuid := gen_random_uuid();
    bob uuid := gen_random_uuid();
    outsider uuid := gen_random_uuid();
    request_id uuid := gen_random_uuid();
    revoked_id uuid := gen_random_uuid();
    couple uuid;
    code text;
    completed jsonb;
begin
    insert into auth.users (id) values (alice), (bob), (outsider);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    code := public.create_pair_invite() ->> 'code';
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    couple := (public.redeem_pair_invite(code) ->> 'couple_id')::uuid;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_refresh(public.request_device_snapshot_refresh(couple, request_id)->>'state' = 'not_shared',
        'No request should be queued without recipient consent');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.set_device_sharing(couple, 'battery', true);
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_refresh(public.request_device_snapshot_refresh(couple, request_id)->>'state' = 'pending',
        'Consenting recipient can be asked to refresh');
    perform pg_temp.require_refresh((public.request_device_snapshot_refresh(couple, gen_random_uuid())->>'request_id')::uuid = request_id,
        'Rapid requests reuse the existing request ID');
    perform pg_temp.require_refresh(public.get_pending_device_snapshot_refresh(couple) is null,
        'Sender must not receive their own request');
    perform pg_temp.require_refresh(not public.complete_device_snapshot_refresh(couple, request_id, 5, true),
        'Sender must not publish on behalf of recipient');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', outsider)::text, true);
    begin
        perform public.get_device_snapshot_refresh(couple, request_id);
        raise exception 'Outsider can read a refresh';
    exception when insufficient_privilege then null;
    end;

    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform pg_temp.require_refresh((public.get_pending_device_snapshot_refresh(couple)->>'request_id')::uuid = request_id,
        'Recipient can discover the request ID');
    perform pg_temp.require_refresh(public.get_device_snapshot_refresh(couple, request_id) is null,
        'Only the requester can read outgoing status');
    perform pg_temp.require_refresh(public.complete_device_snapshot_refresh(couple, request_id, 79, true),
        'Consent permits publishing the battery reading');
    perform pg_temp.require_refresh(public.complete_device_snapshot_refresh(couple, request_id, 5, false),
        'Duplicate completion should acknowledge the original refresh');
    perform pg_temp.require_refresh(public.get_pending_device_snapshot_refresh(couple) is null,
        'Completed request should disappear from pending work');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    completed := public.get_device_snapshot_refresh(couple, request_id);
    perform pg_temp.require_refresh(completed->>'state' = 'completed'
        and completed->>'collected_at_epoch_ms' = public.get_partner_device_snapshot(couple)->>'collected_at_epoch_ms',
        'Completed request should contain the matching collectedAt');
    perform pg_temp.require_refresh(public.get_partner_device_snapshot(couple) @> '{"battery_percent":79,"charging":null}',
        'Duplicate completion must not overwrite battery and disabled charging must stay private');

    reset role;
    update coupleworld_private.device_snapshot_refreshes set expires_at = clock_timestamp() - interval '1 minute'
    where id = request_id;
    set local role authenticated;
    perform public.request_device_snapshot_refresh(couple, revoked_id);
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform public.set_device_sharing(couple, 'battery', false);
    perform public.set_device_sharing(couple, 'battery', true);
    perform pg_temp.require_refresh(not public.complete_device_snapshot_refresh(couple, revoked_id, 5, null),
        'Revoked work should stay canceled after re-enabling sharing');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.require_refresh(public.get_device_snapshot_refresh(couple, revoked_id)->>'state' = 'not_shared',
        'Sender must see consent cancellation');
    request_id := gen_random_uuid();
    perform public.request_device_snapshot_refresh(couple, request_id);
    reset role;
    update coupleworld_private.device_snapshot_refreshes set expires_at = clock_timestamp() - interval '1 minute' where id = request_id;
    set local role authenticated;
    perform pg_temp.require_refresh(public.get_device_snapshot_refresh(couple, request_id)->>'state' = 'stale',
        'Expired requests should read as stale');
    perform pg_temp.require_refresh(public.request_device_snapshot_refresh(couple, request_id)->>'state' = 'stale',
        'Retrying an old request ID must not revive it');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    perform pg_temp.require_refresh(not public.complete_device_snapshot_refresh(couple, request_id, 5, null),
        'Late response should not publish a snapshot');
    perform public.unlink_couple(couple);
    begin
        perform public.get_pending_device_snapshot_refresh(couple);
        raise exception 'Unlinked recipient can read pending requests';
    exception when insufficient_privilege then null;
    end;
    return 'ok 1 - snapshot refresh consent, expiry, idempotency, status, and access isolation';
end
$$;

select pg_temp.test_device_snapshot_refresh();
rollback;
