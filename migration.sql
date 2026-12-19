alter table midan.access enable row level security;
alter table midan.queue enable row level security;
alter table midan.releases enable row level security;
revoke all on all tables in schema midan from public,anon,authenticated;
create or replace function public.field_api(ticket text,op text,body jsonb default '{}'::jsonb) returns jsonb language plpgsql security definer set search_path='' as $$
declare emp int; saved jsonb; uid uuid; item text;
begin
select employee into emp from midan.access where digest=encode(sha256(convert_to(ticket,'UTF8')),'hex') and active;
if emp is null then raise exception 'invalid access';end if;
if op='login' then return jsonb_build_object('id',emp,'name','حسين • تجربة','customers','[[1,"عميل تجريبي أول"],[2,"عميل تجريبي ثانٍ"]]'::jsonb);end if;
if op='release' then return coalesce((select jsonb_build_object('code',code,'version',version,'apk',case when code>(body->>'code')::int then apk else '' end) from midan.releases order by code desc limit 1),'{"code":0}'::jsonb);end if;
if op='legacy' then return jsonb_build_object('items',coalesce((select jsonb_agg(payload) from midan.queue where employee=emp),'[]'::jsonb));end if;
if op='list' then return jsonb_build_object('items',coalesce((select jsonb_agg((payload-'photo')||jsonb_build_object('attached',length(payload->>'photo')>0)) from midan.queue where employee=emp),'[]'::jsonb));end if;
raise exception 'read only: update Midan';end $$;
