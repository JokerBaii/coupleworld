begin;
select '1..1';

create function pg_temp.check_result(condition boolean, description text)
returns void
language plpgsql
as $$
begin
    if condition is distinct from true then
        raise exception 'Pairing test failed: %', description;
    end if;
end
$$;

create function pg_temp.set_user(user_id uuid, is_anonymous boolean default false)
returns void
language sql
as $$
    select set_config('request.jwt.claims', jsonb_build_object(
        'sub', user_id, 'role', 'authenticated', 'is_anonymous', is_anonymous
    )::text, true);
$$;

create function pg_temp.test_pairing()
returns text
language plpgsql
as $$
declare
    alice constant uuid := 'bc833000-1239-4cb3-89f0-989f15265e01';
    bob constant uuid := 'bc833000-1239-4cb3-89f0-989f15265e02';
    third_user constant uuid := 'bc833000-1239-4cb3-89f0-989f15265e03';
    result jsonb;
    first_code text;
    current_code text;
    couple uuid;
begin
    insert into auth.users (id) values (alice), (bob), (third_user);

    set local role anon;
    begin
        perform public.create_pair_invite();
        raise exception 'Anonymous request unexpectedly allowed';
    exception when insufficient_privilege then
        null;
    end;
    begin
        perform id from public.couples;
        raise exception 'Anonymous relationship read unexpectedly allowed';
    exception when insufficient_privilege then
        null;
    end;

    set local role authenticated;
    perform pg_temp.set_user(alice, true);
    begin
        perform public.create_pair_invite();
        raise exception 'Anonymous Auth user unexpectedly allowed';
    exception when insufficient_privilege then
        null;
    end;

    perform pg_temp.set_user(alice);
    result := public.create_pair_invite();
    first_code := result ->> 'code';
    perform pg_temp.check_result(result ->> 'status' = 'created' and first_code ~ '^[0-9]{6}$'
        and (result ->> 'expires_at_epoch_ms')::bigint >
            extract(epoch from clock_timestamp() + interval '29 minutes') * 1000,
        'server issues a six-digit invite with expiry');
    perform pg_temp.check_result(public.create_pair_invite() ->> 'status' = 'rate_limited',
        'invite regeneration is rate limited');
    perform pg_temp.check_result(public.redeem_pair_invite(first_code) ->> 'status' = 'invalid_invite',
        'creator cannot redeem their own invitation');
    begin
        perform code_hash from coupleworld_private.pair_invites;
        raise exception 'Invitation secrets unexpectedly readable';
    exception when insufficient_privilege then
        null;
    end;
    begin
        insert into public.couples default values;
        raise exception 'Direct relationship creation unexpectedly allowed';
    exception when insufficient_privilege then
        null;
    end;

    reset role;
    update coupleworld_private.pair_invites set created_at = now() - interval '1 hour',
        expires_at = now() - interval '30 minutes' where creator_id = alice;
    set local role authenticated;
    perform pg_temp.set_user(bob);
    perform pg_temp.check_result(public.redeem_pair_invite(first_code) ->> 'status' = 'invalid_invite',
        'expired code is rejected');

    perform pg_temp.set_user(alice);
    current_code := public.create_pair_invite() ->> 'code';
    perform pg_temp.check_result(current_code <> first_code, 'regeneration supersedes the previous code');
    perform pg_temp.set_user(bob);
    result := public.redeem_pair_invite(current_code);
    couple := (result ->> 'couple_id')::uuid;
    perform pg_temp.check_result(result ->> 'status' = 'paired' and couple is not null, 'redeem creates a couple');
    perform pg_temp.check_result((select count(*) from public.couple_members where couple_id = couple) = 2,
        'partner can see both active memberships');

    perform pg_temp.set_user(alice);
    perform pg_temp.check_result((select count(*) from public.couples where id = couple) = 1,
        'creator can read the active relationship');
    perform pg_temp.check_result(public.create_pair_invite() ->> 'status' = 'already_paired',
        'paired creator cannot create another invitation');

    perform pg_temp.set_user(third_user);
    perform pg_temp.check_result((select count(*) from public.couple_members) = 0,
        'third user cannot read another relationship');
    perform pg_temp.check_result(not public.unlink_couple(couple), 'third user cannot unlink a couple');
    perform pg_temp.check_result(public.redeem_pair_invite(current_code) ->> 'status' = 'invalid_invite',
        'used code is rejected');
    current_code := public.create_pair_invite() ->> 'code';

    perform pg_temp.set_user(bob);
    perform pg_temp.check_result(public.redeem_pair_invite(current_code) ->> 'status' = 'already_paired',
        'paired account cannot redeem another invitation');
    perform pg_temp.check_result(public.unlink_couple(couple), 'partner can unlink the couple');
    perform pg_temp.check_result(not public.unlink_couple(couple), 'second unlink is a harmless no-op');
    perform pg_temp.set_user(alice);
    perform pg_temp.check_result((select count(*) from public.couple_members where couple_id = couple) = 0
        and (select count(*) from public.couples where id = couple) = 0,
        'after unlink the creator immediately loses relationship access');

    result := public.redeem_pair_invite(current_code);
    perform pg_temp.check_result(result ->> 'status' = 'paired', 'unlinked account can pair again');
    reset role;
    delete from auth.users where id = third_user;
    set local role authenticated;
    perform pg_temp.set_user(alice);
    perform pg_temp.check_result((select count(*) from public.couple_members) = 0,
        'deleting a partner account releases the surviving partner');

    for n in 1..6 loop
        perform pg_temp.check_result(public.redeem_pair_invite('bad') ->> 'status' = 'invalid_invite',
            'invalid attempt is accounted for');
    end loop;
    perform pg_temp.check_result(public.redeem_pair_invite('bad') ->> 'status' = 'rate_limited',
        'invitation guessing is rate limited');

    return 'ok 1 - authenticated pairing, expiry, one-time use, account deletion and RLS revocation';
end
$$;

select pg_temp.test_pairing();
rollback;
