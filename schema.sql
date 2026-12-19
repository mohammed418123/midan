create schema midan;
create table midan.access (employee int primary key,digest text unique,active boolean default true);
insert into midan.access(employee,digest) values(10,'REPLACE_WITH_ACTIVATION_SHA256');
create table midan.queue (employee int,id uuid,payload jsonb,received timestamptz default now(),primary key(employee,id));
create unique index receipt_once on midan.queue(employee,(payload->>'currency'),(payload->>'ref')) where payload->>'kind'='receipt';
create table midan.releases (code int primary key,version text not null,apk text not null);
revoke all on schema midan from public,anon,authenticated;
create function public.field_api(ticket text,op text,body jsonb default '{}'::jsonb) returns jsonb language plpgsql security definer set search_path='' as $$
declare emp int; saved jsonb; uid uuid; item text;
begin
select employee into emp from midan.access where digest=encode(sha256(convert_to(ticket,'UTF8')),'hex') and active;
if emp is null then raise exception 'invalid access';end if;
if op='login' then return jsonb_build_object('id',emp,'name','حسين • تجربة','customers','[[1,"عميل تجريبي أول"],[2,"عميل تجريبي ثانٍ"]]'::jsonb);end if;
if op='release' then return coalesce((select jsonb_build_object('code',code,'version',version,'apk',case when code>(body->>'code')::int then apk else '' end) from midan.releases order by code desc limit 1),'{"code":0}'::jsonb);end if;
if op='list' then return jsonb_build_object('items',coalesce((select jsonb_agg((payload-'photo')||jsonb_build_object('attached',length(payload->>'photo')>0) order by received desc) from midan.queue where employee=emp),'[]'::jsonb));end if;
if op<>'draft' or octet_length(body::text)>4100000 or not (body ?& array['uuid','kind','date','partner','amount','currency','ref','note','photo','result','customer']) then raise exception 'invalid';end if;
uid:=(body->>'uuid')::uuid; item:=body->>'kind';
if item is null or item not in ('receipt','visit','deposit','clearance','expense') or (item in ('receipt','visit') and coalesce(body->>'partner','') not in ('1','2')) then raise exception 'invalid kind';end if;
if item<>'visit' and (coalesce(body->>'currency','') not in ('YER','USD','SAR') or coalesce(body->>'amount','') !~ '^[0-9]{1,12}([.][0-9]{1,2})?$' or (body->>'amount')::numeric<=0) then raise exception 'amount';end if;
if item in ('receipt','expense','deposit') and coalesce(trim(body->>'ref'),'')='' then raise exception 'ref';end if;
if item in ('expense','deposit','clearance') and coalesce(body->>'photo','') not like '/9j/%' then raise exception 'photo';end if;
insert into midan.queue(employee,id,payload) values(emp,uid,body) on conflict(employee,id) do nothing;
select payload into saved from midan.queue where employee=emp and id=uid;
if saved is distinct from body then raise exception 'conflict'; end if;
return jsonb_build_object('stored',true,'uuid',uid);
end $$;
revoke all on function public.field_api(text,text,jsonb) from public;
grant execute on function public.field_api(text,text,jsonb) to anon;
