begin;
select '1..1';

create function pg_temp.check_push_job(condition boolean, description text)
returns void language plpgsql
as $$
begin
    if condition is distinct from true then
        raise exception 'Interaction push test failed: %', description;
    end if;
end
$$;

create function pg_temp.test_interaction_push()
returns text language plpgsql
as $$
declare
    alice constant uuid := '287a2000-33a1-4566-8c79-a9d596003001';
    bob constant uuid := '287a2000-33a1-4566-8c79-a9d596003002';
    phone constant uuid := '287a2000-33a1-4566-8c79-a9d596003003';
    first_event constant uuid := '287a2000-33a1-4566-8c79-a9d596003011';
    muted_event constant uuid := '287a2000-33a1-4566-8c79-a9d596003012';
    revoked_event constant uuid := '287a2000-33a1-4566-8c79-a9d596003013';
    unlink_event constant uuid := '287a2000-33a1-4566-8c79-a9d596003014';
    couple uuid;
    code text;
    job record;
begin
    insert into auth.users (id) values (alice), (bob);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    code := public.create_pair_invite() ->> 'code';
    perform public.register_push_device('vivo', gen_random_uuid(), 'sender-route-example');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    couple := (public.redeem_pair_invite(code) ->> 'couple_id')::uuid;
    perform public.register_push_device('vivo', phone, 'target-route-example');
    insert into public.notification_preferences (category, enabled) values ('mood', false);

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.check_push_job(public.send_interaction(couple, alice, first_event, 'goodnight', null, 'private note') = 'sent',
        'active member can send an event');
    perform public.send_interaction(couple, alice, first_event, 'goodnight', null, 'private note');
    begin
        perform public.claim_interaction_push_jobs();
        raise exception 'Client unexpectedly received push routing tokens';
    exception when insufficient_privilege then
        null;
    end;

    set local role service_role;
    select * into job from public.claim_interaction_push_jobs() where claim_interaction_push_jobs.event_id = first_event;
    perform pg_temp.check_push_job(job.registration_token = 'target-route-example' and job.kind = 'goodnight',
        'only the recipient token and generic event kind are selected');
    perform pg_temp.check_push_job(public.confirm_interaction_push_job(job.id, job.lease_token, job.registration_token)
        between 60 and 3600, 'active route returns a bounded delivery lifetime');
    perform pg_temp.check_push_job(public.confirm_interaction_push_job(job.id, gen_random_uuid(), job.registration_token)
        is null, 'unmatched lease cannot authorize a vendor request');
    reset role;
    update coupleworld_private.interaction_push_jobs set available_at = statement_timestamp() where id = job.id;
    set local role service_role;
    perform pg_temp.check_push_job(public.confirm_interaction_push_job(job.id, job.lease_token, job.registration_token)
        is null, 'expired lease cannot authorize a vendor request');
    reset role;
    update coupleworld_private.interaction_push_jobs set available_at = now() + interval '90 seconds' where id = job.id;
    set local role service_role;
    perform pg_temp.check_push_job(not exists (
        select 1 from public.claim_interaction_push_jobs() where claim_interaction_push_jobs.event_id = first_event
    ), 'the leased event cannot be claimed twice');
    perform pg_temp.check_push_job(not public.finish_interaction_push_job(job.id, gen_random_uuid(), 'sent'),
        'unmatched lease cannot acknowledge a job');
    perform pg_temp.check_push_job(public.finish_interaction_push_job(job.id, job.lease_token, 'retry'),
        'temporary vendor rejection schedules a retry');

    reset role;
    perform pg_temp.check_push_job((select count(*) from coupleworld_private.interaction_push_jobs j
        where j.event_id = first_event) = 1, 'send retry produced one push job');
    update coupleworld_private.interaction_push_jobs set available_at = now()
    where interaction_push_jobs.event_id = first_event;
    set local role service_role;
    select * into job from public.claim_interaction_push_jobs() where claim_interaction_push_jobs.event_id = first_event;
    perform pg_temp.check_push_job(public.finish_interaction_push_job(job.id, job.lease_token, 'sent'),
        'matching lease successfully marks the vendor request accepted');

    reset role;
    update public.interaction_events set created_at = clock_timestamp() - interval '1 minute'
    where id = first_event;
    set local role authenticated;
    perform pg_temp.check_push_job(public.send_interaction(couple, alice, muted_event, 'mood', 'calm', '') = 'sent',
        'a muted notification still appears in the in-app inbox');
    reset role;
    perform pg_temp.check_push_job(not exists (
        select 1 from coupleworld_private.interaction_push_jobs j where j.event_id = muted_event
    ), 'muted category does not queue an external push');

    update public.interaction_events set created_at = clock_timestamp() - interval '1 minute' where id = muted_event;
    set local role authenticated;
    perform public.send_interaction(couple, alice, revoked_event, 'hug', null, '');
    set local role service_role;
    select * into strict job from public.claim_interaction_push_jobs() where event_id = revoked_event;
    set local role authenticated;
    begin
        perform public.confirm_interaction_push_job(job.id, job.lease_token, job.registration_token);
        raise exception 'Client unexpectedly authorized a vendor request';
    exception when insufficient_privilege then
        null;
    end;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    insert into public.notification_preferences (category, enabled) values ('interaction', false);
    set local role service_role;
    perform pg_temp.check_push_job(public.confirm_interaction_push_job(job.id, job.lease_token, job.registration_token)
        is null, 'muting revokes a claimed job');
    perform pg_temp.check_push_job(not exists (
        select 1 from public.claim_interaction_push_jobs() where claim_interaction_push_jobs.event_id = revoked_event
    ), 'category preference is checked again before dispatch');

    set local role authenticated;
    update public.notification_preferences set enabled = true where category = 'interaction';
    reset role;
    update public.interaction_events set created_at = clock_timestamp() - interval '1 minute' where id = revoked_event;
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform public.send_interaction(couple, alice, unlink_event, 'hug', null, '');
    reset role;
    perform pg_temp.check_push_job((select status from coupleworld_private.interaction_push_jobs
        where event_id = revoked_event) = 'discarded', 'unmuting did not requeue an old notification');
    set local role service_role;
    select * into strict job from public.claim_interaction_push_jobs() where event_id = unlink_event;

    set local role authenticated;
    perform public.unlink_couple(couple);
    set local role service_role;
    perform pg_temp.check_push_job(public.confirm_interaction_push_job(job.id, job.lease_token, job.registration_token)
        is null, 'unlinking revokes a claimed job');
    reset role;
    update coupleworld_private.interaction_push_jobs set available_at = now() where event_id = unlink_event;
    set local role service_role;
    perform pg_temp.check_push_job(not exists (
        select 1 from public.claim_interaction_push_jobs() where claim_interaction_push_jobs.event_id = unlink_event
    ), 'ending the relationship blocks pending notifications');

    return 'ok 1 - restricted routing, leases, retries, preference revocation and unlink';
end
$$;

select pg_temp.test_interaction_push();
rollback;
