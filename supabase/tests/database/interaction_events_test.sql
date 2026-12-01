begin;
select '1..1';

create function pg_temp.check_interaction(condition boolean, description text)
returns void language plpgsql
as $$
begin
    if condition is distinct from true then
        raise exception 'Interaction test failed: %', description;
    end if;
end
$$;

create function pg_temp.test_interaction_events()
returns text language plpgsql
as $$
declare
    alice constant uuid := 'd7810000-72ed-417b-8f8d-4f0334c41001';
    bob constant uuid := 'd7810000-72ed-417b-8f8d-4f0334c41002';
    stranger constant uuid := 'd7810000-72ed-417b-8f8d-4f0334c41003';
    event_id constant uuid := 'd7810000-72ed-417b-8f8d-4f0334c42001';
    next_id constant uuid := 'd7810000-72ed-417b-8f8d-4f0334c42002';
    couple uuid;
    code text;
begin
    insert into auth.users (id) values (alice), (bob), (stranger);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    code := public.create_pair_invite() ->> 'code';
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    couple := (public.redeem_pair_invite(code) ->> 'couple_id')::uuid;
    perform pg_temp.check_interaction(couple is not null, 'test accounts paired');

    perform pg_temp.check_interaction(
        public.send_interaction(couple, bob, event_id, 'mood', 'calm', ' 一切都好 ') = 'sent',
        'partner can share a mood');
    perform pg_temp.check_interaction(
        public.send_interaction(couple, bob, event_id, 'mood', 'calm', '一切都好') = 'sent'
            and (select count(*) from public.interaction_events where id = event_id) = 1,
        'retries with the original ID are idempotent');
    perform pg_temp.check_interaction(
        public.send_interaction(couple, bob, next_id, 'hug', null, '') = 'rate_limited',
        'new actions are rate limited separately from exact retries');
    begin
        perform public.send_interaction(couple, bob, event_id, 'mood', 'happy', 'changed');
        raise exception 'Reuse with a different payload unexpectedly allowed';
    exception when invalid_parameter_value then
        null;
    end;

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.check_interaction(
        (select author_id = bob and mood = 'calm' and note = '一切都好'
         from public.interaction_events where id = event_id),
        'current partner can read the author and message');
    begin
        perform public.send_interaction(couple, bob, next_id, 'hug', null, '');
        raise exception 'Sending as the other account unexpectedly allowed';
    exception when insufficient_privilege then
        null;
    end;
    begin
        perform public.send_interaction(couple, alice, next_id, 'mood', null, '');
        raise exception 'Mood submission without a mood unexpectedly allowed';
    exception when check_violation then
        null;
    end;
    insert into public.notification_preferences (owner_id, category, enabled) values (alice, 'mood', false);
    insert into public.notification_preferences (owner_id, category, enabled) values (alice, 'interaction', true);
    perform pg_temp.check_interaction(
        (select not enabled from public.notification_preferences where category = 'mood')
            and (select enabled from public.notification_preferences where category = 'interaction'),
        'notification categories are independent');

    perform set_config('request.jwt.claims', jsonb_build_object('sub', stranger)::text, true);
    perform pg_temp.check_interaction(
        not exists (select 1 from public.interaction_events where id = event_id)
            and not exists (select 1 from public.notification_preferences where owner_id = alice),
        'third account cannot read interaction or notification preferences');
    begin
        perform public.send_interaction(couple, stranger, next_id, 'goodnight', null, '');
        raise exception 'Unmatched user unexpectedly sent an interaction';
    exception when insufficient_privilege then
        null;
    end;
    begin
        insert into public.notification_preferences (owner_id, category, enabled) values (alice, 'reminder', false);
        raise exception 'Third account unexpectedly changed another account preference';
    exception when insufficient_privilege then
        null;
    end;

    perform set_config('request.jwt.claims', jsonb_build_object('sub', alice)::text, true);
    perform pg_temp.check_interaction(public.unlink_couple(couple), 'test accounts unlinked');
    perform pg_temp.check_interaction(
        not exists (select 1 from public.interaction_events where id = event_id),
        'former partner no longer has access');
    perform set_config('request.jwt.claims', jsonb_build_object('sub', bob)::text, true);
    begin
        perform public.send_interaction(couple, bob, event_id, 'mood', 'calm', '一切都好');
        raise exception 'Queued retry for an ended relationship unexpectedly succeeded';
    exception when insufficient_privilege then
        null;
    end;

    return 'ok 1 - interaction idempotency, rate limit, sender identity, preferences and unlink';
end
$$;

select pg_temp.test_interaction_events();
rollback;
