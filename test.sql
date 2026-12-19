begin;
do $test$
declare testkey text:=gen_random_uuid()::text; d jsonb; k text; response jsonb;
begin
insert into midan.access(employee,digest) values(-99,encode(sha256(convert_to(testkey,'UTF8')),'hex'));
if (public.field_api(testkey,'login')->>'id')::integer <> -99 then raise exception 'login'; end if;
foreach k in array array['receipt','visit','deposit','expense','clearance'] loop
d:=jsonb_build_object('uuid',gen_random_uuid(),'kind',k,'partner',1,'customer','TEST','amount','50','currency','YER','ref','TEST-1','note','تجربة','photo','/9j/','date',current_date,'result','no_answer');
perform public.field_api(testkey,'draft',d);
perform public.field_api(testkey,'draft',d);
if k='receipt' then
begin
perform public.field_api(testkey,'draft',d||jsonb_build_object('uuid',gen_random_uuid()));raise exception 'duplicate accepted';
exception when unique_violation then null;end;
end if;
end loop;
if jsonb_array_length(public.field_api(testkey,'list')->'items')<>5 then raise exception 'list';end if;
response:=public.field_api(testkey,'release','{"code":99}');
if length(response->>'apk')<100 or (response->>'code')::int<>100 then raise exception 'update';end if;
if public.field_api(testkey,'release','{"code":100}')->>'apk'<>'' then raise exception 'redundant';end if;
end $test$;
select 'passed' result;
rollback;
