begin;
select '1..1';

create function pg_temp.test_interaction_push_retry()
returns text language plpgsql
as $$
declare
    sender constant uuid := 'a77c0000-33a1-4566-8c79-a9d596003001';
    recipient constant uuid := 'a77c0000-33a1-4566-8c79-a9d596003002';
    couple uuid;
    invite_code text;
    first_batch uuid[];
    second_batch uuid[];
begin
    insert into auth.users (id) values (sender), (recipient);
    set local role authenticated;
    perform set_config('request.jwt.claims', jsonb_build_object('sub', sender)::text, true);
    invite_code := public.create_pair_invite() ->> 'code';
    perform set_config('request.jwt.claims', jsonb_build_object('sub', recipient)::text, true);
    couple := (public.redeem_pair_invite(invite_code) ->> 'couple_id')::uuid;
    perform public.register_push_device('xiaomi', gen_random_uuid(), 'xiaomi-retry-test-device');
    reset role;

    if coupleworld_private.interaction_push_retry_batches() <> 0 then
        raise exception 'Empty queue should not trigger a wake';
    end if;

    insert into public.interaction_events (id, couple_id, author_id, kind)
    select gen_random_uuid(), couple, sender, 'hug' from generate_series(1, 13);

    if coupleworld_private.interaction_push_retry_batches() <> 2 then
        raise exception 'Thirteen eligible jobs must trigger two wakes';
    end if;

    set local role service_role;
    select array_agg(id) into first_batch from public.claim_interaction_push_jobs(array['xiaomi']);
    select array_agg(id) into second_batch from public.claim_interaction_push_jobs(array['xiaomi']);
    reset role;
    if cardinality(first_batch) is distinct from 12
        or cardinality(second_batch) is distinct from 1 or first_batch && second_batch then
        raise exception 'Successive wakes must claim disjoint batches of due jobs';
    end if;
    if coupleworld_private.interaction_push_retry_batches() <> 0 then
        raise exception 'Already leased jobs should not trigger another wake';
    end if;

    insert into public.interaction_events (id, couple_id, author_id, kind)
    select gen_random_uuid(), couple, sender, 'hug' from generate_series(1, 49);
    if coupleworld_private.interaction_push_retry_batches() <> 4 then
        raise exception 'Retry sweeps must cap their wake count';
    end if;

    update coupleworld_private.interaction_push_jobs
    set expires_at = now() + interval '59 seconds'
    where recipient_id = recipient and lease_token is null;
    if coupleworld_private.interaction_push_retry_batches() <> 0 then
        raise exception 'Jobs with too little lifetime remaining should not trigger a wake';
    end if;
    update coupleworld_private.interaction_push_jobs
    set expires_at = now() + interval '1 hour', attempts = 6
    where recipient_id = recipient and lease_token is null;
    if coupleworld_private.interaction_push_retry_batches() <> 0 then
        raise exception 'Jobs that exhausted their retries should not trigger a wake';
    end if;

    return 'ok 1 - bounded recovery wakes, disjoint claims, expiry and retry exhaustion';
end
$$;

select pg_temp.test_interaction_push_retry();
rollback;
