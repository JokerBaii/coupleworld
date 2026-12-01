begin;

-- Match the worker's 12-job claim limit and cap each retry sweep at four wakes.
create function coupleworld_private.interaction_push_retry_batches()
returns integer
language sql stable
set search_path = ''
as $$
    select ((count(*) + 11) / 12)::integer
    from (
        select 1
        from coupleworld_private.interaction_push_jobs job
        cross join lateral coupleworld_private.interaction_push_route(job.id) route
        where job.status = 'pending' and job.available_at <= now()
          and job.expires_at > now() + interval '60 seconds' and job.attempts < 6
        limit 48
    ) due
$$;

revoke all on function coupleworld_private.interaction_push_retry_batches()
    from public, anon, authenticated;

commit;
