alter table mentors add column profile_id bigint unique references mentors(id),
 add check(profile_id is null or (not sample and source is null and profile_id<>id));
update thesis_drafts set step=3 where step>3;
alter table thesis_drafts add check(step between 1 and 3);
alter table requests add unique(id,student_id);
alter table thesis_drafts add foreign key(request_id,student_id) references requests(id,student_id);
update topics set published=now() where published is null and status in ('AVAILABLE','ASSIGNED','OFFICIAL','IDEA');
alter table topics add check(status in ('DRAFT','ARCHIVED') or published is not null);
-- Keep V1 composite owner FK and both ACTIVE partial unique indexes.
do $$
declare rule record;
begin
 for rule in select conname from pg_constraint where conrelid='requests'::regclass
 and contype='c' and pg_get_constraintdef(oid) like '%submitted_at IS NULL%proposal IS NOT NULL%'
 loop execute format('alter table requests drop constraint %I',rule.conname); end loop;
end $$;
insert into proposal_events(request_id,actor_id,status,message,snapshot)
 select id,student_id,status,'Миграција V19 · претходна состојба '||coalesce(agreement,status),proposal
 from requests where submitted_at is null;
update requests r set title=t.title,area_id=t.area_id,
 proposal=concat_ws(E'\n',t.title,t.description,'Мотивација',r.motivation,'Предзнаења',r.experience,r.note)
 from topics t where r.topic_id=t.id and r.kind='TOPIC_APPLICATION' and r.submitted_at is null;
update requests set submitted_at=created,proposal=coalesce(proposal,concat_ws(E'\n',title,description,objective,tech,outcome,note)),
 status=case when status='PENDING' then 'SUBMITTED' else status end
 where submitted_at is null;
alter table requests add check(status<>'PENDING'),
 add check(submitted_at is not null and proposal is not null);
create unique index application_once on requests(student_id,topic_id)
 where kind='TOPIC_APPLICATION' and status in ('SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED');
-- Existing custom requests need an editable copy if returned for correction.
insert into thesis_drafts(id,student_id,answers,step,request_id)
select gen_random_uuid(),student_id,jsonb_strip_nulls(jsonb_build_object(
 'title',title,'mentor',mentor_id::text,'area',area_id::text,'idea',description,
 'kind',coalesce(proposal_kind,'MIXED'),'time',proposal_months::text,'tech',tech,
 'objective',objective,'outcome',outcome,'notes',note,'sourceTopic',source_topic_id::text)),
 3,id from requests r where kind='CUSTOM_PROPOSAL' and status in ('SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED')
 and not exists(select 1 from thesis_drafts d where d.request_id=r.id);
