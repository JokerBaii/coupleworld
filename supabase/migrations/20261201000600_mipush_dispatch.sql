begin;

alter table coupleworld_private.interaction_push_jobs
    drop constraint interaction_push_jobs_provider_check;
alter table coupleworld_private.interaction_push_jobs
    add constraint interaction_push_jobs_provider_check check (provider in ('vivo', 'xiaomi'));

create or replace function coupleworld_private.enqueue_interaction_push()
returns trigger
language plpgsql security definer
set search_path = ''
as $$
begin
    insert into coupleworld_private.interaction_push_jobs(event_id, recipient_id, installation_id, provider)
    select new.id, member.user_id, device.installation_id, device.provider
    from public.couple_members member
    join coupleworld_private.push_devices device on device.owner_id = member.user_id and device.provider in ('vivo', 'xiaomi')
    left join public.notification_preferences preference on preference.owner_id = member.user_id
        and preference.category = case when new.kind = 'mood' then 'mood' else 'interaction' end
    where member.couple_id = new.couple_id and member.user_id <> new.author_id
      and member.ended_at is null and coalesce(preference.enabled, true);
    return new;
end
$$;

create function public.claim_interaction_push_jobs(p_providers text[])
returns table(id uuid, event_id uuid, lease_token uuid, registration_token text, kind text, ttl_seconds integer, provider text)
language sql security definer
set search_path = ''
as $$
    with due as (
        select job.id, route.registration_token, route.kind
        from coupleworld_private.interaction_push_jobs job
        cross join lateral coupleworld_private.interaction_push_route(job.id) route
        where job.status = 'pending' and job.available_at <= now()
          and job.provider = any(p_providers)
          and job.expires_at > now() + interval '60 seconds' and job.attempts < 6
        order by job.available_at, job.id
        limit 12
        for update of job skip locked
    )
    update coupleworld_private.interaction_push_jobs job
    set attempts = job.attempts + 1, available_at = now() + interval '90 seconds',
        lease_token = gen_random_uuid()
    from due
    where job.id = due.id
    returning job.id, job.event_id, job.lease_token, due.registration_token, due.kind,
        floor(extract(epoch from job.expires_at - now()))::integer, job.provider
$$;

-- Older deploys keep receiving only the provider they support during a rolling deploy.
create or replace function public.claim_interaction_push_jobs()
returns table(id uuid, event_id uuid, lease_token uuid, registration_token text, kind text, ttl_seconds integer)
language sql security definer
set search_path = ''
as $$
    select job.id, job.event_id, job.lease_token, job.registration_token, job.kind, job.ttl_seconds
    from public.claim_interaction_push_jobs(array['vivo']::text[]) job
$$;

revoke all on function public.claim_interaction_push_jobs(text[]) from public, anon, authenticated;
grant execute on function public.claim_interaction_push_jobs(text[]) to service_role;

notify pgrst, 'reload schema';
commit;
