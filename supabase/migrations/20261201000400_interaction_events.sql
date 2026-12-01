begin;

create table public.interaction_events (
    id uuid primary key,
    couple_id uuid not null,
    author_id uuid not null,
    kind text not null check (kind in ('mood', 'goodnight', 'miss_you', 'hug')),
    mood text check (mood in ('happy', 'calm', 'tired', 'miss_you', 'goodnight')),
    note text not null default '' check (char_length(note) <= 160),
    created_at timestamptz not null default clock_timestamp(),
    foreign key (couple_id, author_id)
        references public.couple_members(couple_id, user_id) on delete cascade,
    check ((kind = 'mood') = (mood is not null)),
    check (kind in ('mood', 'goodnight') or note = '')
);

create index interaction_couple_history on public.interaction_events(couple_id, created_at desc, id desc);
create index interaction_author_rate on public.interaction_events(couple_id, author_id, created_at desc);

alter table public.interaction_events enable row level security;
revoke all on public.interaction_events from public, anon, authenticated;
grant select on public.interaction_events to authenticated;
create policy active_members_read_interactions on public.interaction_events for select to authenticated
    using (coupleworld_private.is_active_couple_member(couple_id));

create table public.notification_preferences (
    owner_id uuid not null references auth.users(id) on delete cascade default auth.uid(),
    category text not null check (category in ('interaction', 'mood', 'memory', 'reminder', 'device')),
    enabled boolean not null,
    primary key (owner_id, category)
);
alter table public.notification_preferences enable row level security;
revoke all on public.notification_preferences from public, anon, authenticated;
grant select, insert, update on public.notification_preferences to authenticated;
create policy owner_notification_preferences on public.notification_preferences for all to authenticated
    using (owner_id = (select auth.uid())) with check (owner_id = (select auth.uid()));

create function coupleworld_private.send_interaction(
    p_couple_id uuid, p_author_id uuid, p_id uuid, p_kind text, p_mood text, p_note text
)
returns text
language plpgsql security definer
set search_path = ''
as $$
declare
    caller uuid := coupleworld_private.lock_active_couple(p_couple_id);
    existing public.interaction_events%rowtype;
    noted text := coalesce(btrim(p_note), '');
begin
    if caller is distinct from p_author_id then
        raise exception 'Interaction requires the original account' using errcode = '42501';
    end if;

    perform pg_advisory_xact_lock(hashtextextended('interaction:' || caller::text, 0));
    select * into existing from public.interaction_events where id = p_id;
    if found then
        if existing.couple_id = p_couple_id and existing.author_id = caller and existing.kind = p_kind
            and existing.mood is not distinct from p_mood and existing.note = noted then
            return 'sent';
        end if;
        raise exception 'Interaction ID already used' using errcode = '22023';
    end if;

    if exists (select 1 from public.interaction_events
        where couple_id = p_couple_id and author_id = caller
          and created_at > clock_timestamp() - interval '3 seconds') then
        return 'rate_limited';
    end if;

    insert into public.interaction_events(id, couple_id, author_id, kind, mood, note)
    values (p_id, p_couple_id, caller, p_kind, p_mood, noted);
    return 'sent';
end
$$;

create function public.send_interaction(
    p_couple_id uuid, p_author_id uuid, p_id uuid, p_kind text, p_mood text, p_note text
)
returns text language sql security invoker set search_path = ''
as $$ select coupleworld_private.send_interaction(p_couple_id, p_author_id, p_id, p_kind, p_mood, p_note) $$;

revoke all on function public.send_interaction(uuid, uuid, uuid, text, text, text),
    coupleworld_private.send_interaction(uuid, uuid, uuid, text, text, text) from public, anon, authenticated;
grant execute on function public.send_interaction(uuid, uuid, uuid, text, text, text),
    coupleworld_private.send_interaction(uuid, uuid, uuid, text, text, text) to authenticated;

notify pgrst, 'reload schema';
commit;
