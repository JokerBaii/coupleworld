begin;

create table public.diary_entries (
    id uuid primary key,
    couple_id uuid not null references public.couples(id) on delete cascade,
    author_id uuid not null references auth.users(id) on delete cascade,
    body text not null check (length(body) <= 10000),
    mood text not null check (mood in ('HAPPY', 'CALM', 'TIRED', 'MISS_YOU', 'GOOD_NIGHT')),
    video_path text,
    created_at timestamptz not null default now(),
    check (btrim(body) <> '' or video_path is not null),
    check (video_path is null or video_path = couple_id || '/' || author_id || '/' || id)
);

create unique index diary_entries_video_path on public.diary_entries (video_path) where video_path is not null;
create index diary_entries_couple_created on public.diary_entries (couple_id, created_at desc, id desc);
alter table public.diary_entries enable row level security;
revoke all on public.diary_entries from public, anon, authenticated;
grant select, insert, delete on public.diary_entries to authenticated;

create policy diary_members_read on public.diary_entries for select to authenticated
    using (coupleworld_private.is_active_couple_member(couple_id));
create policy diary_author_insert on public.diary_entries for insert to authenticated
    with check (auth.uid() = author_id and coupleworld_private.is_active_couple_member(couple_id));
create policy diary_author_delete on public.diary_entries for delete to authenticated
    using (auth.uid() = author_id and coupleworld_private.is_active_couple_member(couple_id));

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('diary-videos', 'diary-videos', false, 20971520, array['video/mp4', 'video/webm']);

create function coupleworld_private.owns_active_diary_video(p_name text)
returns boolean
language sql stable
set search_path = ''
as $$
    select case when p_name ~ '^([0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}/){2}[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$'
        then split_part(p_name, '/', 2) = auth.uid()::text
            and coupleworld_private.is_active_couple_member(split_part(p_name, '/', 1)::uuid)
        else false
    end
$$;
revoke all on function coupleworld_private.owns_active_diary_video(text) from public, anon, authenticated;
grant execute on function coupleworld_private.owns_active_diary_video(text) to authenticated;

create policy diary_video_read on storage.objects for select to authenticated using (
    bucket_id = 'diary-videos' and (
        coupleworld_private.owns_active_diary_video(name)
        or exists (select 1 from public.diary_entries d where d.video_path = storage.objects.name)
    )
);
create policy diary_video_insert on storage.objects for insert to authenticated with check (
    bucket_id = 'diary-videos' and coupleworld_private.owns_active_diary_video(name)
);
create policy diary_video_update on storage.objects for update to authenticated
    using (bucket_id = 'diary-videos' and coupleworld_private.owns_active_diary_video(name)
        and not exists (select 1 from public.diary_entries d where d.video_path = storage.objects.name))
    with check (bucket_id = 'diary-videos' and coupleworld_private.owns_active_diary_video(name)
        and not exists (select 1 from public.diary_entries d where d.video_path = storage.objects.name));
create policy diary_video_delete on storage.objects for delete to authenticated using (
    bucket_id = 'diary-videos' and coupleworld_private.owns_active_diary_video(name)
);

alter publication supabase_realtime add table public.diary_entries;
notify pgrst, 'reload schema';

commit;
