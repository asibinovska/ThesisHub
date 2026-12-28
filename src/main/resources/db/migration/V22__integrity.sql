-- Existing V19 snapshots and the original partial indexes stay intact.
alter table topics add column version bigint not null default 0;
alter table thesis_drafts add check (revision >= 0) not valid;
alter table requests add constraint request_revision check (review_revision >= 0) not valid;
-- Record exceptions by identity, without rewriting existing requests or inventing metadata.
create table legacy_publications as
 select id from topics where status in ('AVAILABLE','ASSIGNED')
 and (difficulty is null or estimated_months is null);
create table legacy_requests as
 select id from requests where (kind='CUSTOM_PROPOSAL' and topic_id is not null)
 or area_id is null or nullif(trim(proposal),'') is null;

create function validate_submission() returns trigger language plpgsql as $$
begin
 if tg_op='UPDATE' and exists(select from legacy_requests where id=old.id)
    and (old.kind,old.topic_id,old.student_id,old.mentor_id) is not distinct from
        (new.kind,new.topic_id,new.student_id,new.mentor_id) then return new; end if;
 if new.area_id is null or nullif(trim(new.proposal),'') is null
    or (new.kind='CUSTOM_PROPOSAL' and new.topic_id is not null)
    or (new.kind='TOPIC_APPLICATION' and new.source_topic_id is not null) then
   raise exception 'Invalid submission shape' using errcode='23514';
 end if;
 if new.kind='TOPIC_APPLICATION' and (tg_op='INSERT' or new.status='SUBMITTED')
    and not exists(select from topics t join mentors m on m.id=t.mentor_id join users u on u.id=m.id
      where t.id=new.topic_id and t.status='AVAILABLE' and t.area_id=new.area_id
      and t.difficulty is not null and t.estimated_months is not null
      and u.active and m.source is null and (tg_op='UPDATE' or m.accepting)) then
   raise exception 'Topic unavailable or wrong area' using errcode='23514';
 end if;
 return new;
end $$;
create trigger submission_shape before insert or update on requests
 for each row execute function validate_submission();

create function validate_publication() returns trigger language plpgsql as $$
begin
 if new.status='AVAILABLE' and (new.difficulty is null or new.estimated_months is null
    or nullif(trim(new.tech),'') is null or '' in (trim(new.title),trim(new.description),
       trim(new.summary),trim(new.objective),trim(new.requirements),trim(new.outcome)))
    and not (tg_op='UPDATE' and old.status='ASSIGNED' and exists(select from legacy_publications where id=new.id)) then
   raise exception 'Incomplete publication' using errcode='23514';
 end if;
 return new;
end $$;
create trigger complete_topic before insert or update on topics
 for each row execute function validate_publication();

-- Check final state after Hibernate has flushed both sides in either order.
create function validate_reservation() returns trigger language plpgsql as $$
declare k bigint;
begin
 if tg_table_name='topics' then k:=new.id;
 elsif tg_op='DELETE' then k:=old.topic_id;
 else k:=new.topic_id; end if;
 if exists(select from topics t where t.id=k and
   ((t.status='ASSIGNED') <> exists(select from requests r where r.topic_id=k and r.agreement='ACTIVE')
    or (t.status<>'AVAILABLE' and exists(select from requests r where r.topic_id=k
        and r.status in ('SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED'))))) then
    raise exception 'Inconsistent topic reservation' using errcode='23514';
 end if;
 return null;
end $$;
create constraint trigger topic_reservation after insert or update on topics
 deferrable initially deferred for each row execute function validate_reservation();
create constraint trigger request_reservation after insert or update or delete on requests
 deferrable initially deferred for each row execute function validate_reservation();

create function validate_area_links() returns trigger language plpgsql as $$
begin
 if exists(select from topics t where t.status in ('DRAFT','AVAILABLE','ASSIGNED')
           and not exists(select from mentor_areas ma where ma.area_id=t.area_id and ma.mentor_id=t.mentor_id))
    or exists(select from areas a where not a.active and (
      exists(select from mentor_areas where area_id=a.id)
      or exists(select from topics where area_id=a.id)
      or exists(select from requests where area_id=a.id and
          (agreement='ACTIVE' or status in ('SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED')))
      or exists(select from thesis_drafts where answers->>'area'=a.id::text))) then
   raise exception 'Area still in use' using errcode='23514';
 end if;
 return null;
end $$;
do $$
declare rel text;
begin
 foreach rel in array array['areas','topics','mentor_areas','requests','thesis_drafts'] loop
   execute format('create constraint trigger area_links after insert or update or delete on %I
      deferrable initially deferred for each row execute function validate_area_links()',rel);
 end loop;
end $$;

create table academic_history(id bigserial primary key,mentor_id bigint references mentors,
 previous_source text,previous_academic jsonb,previous_bio text,edited_at timestamp default now());
create function record_academic_edit() returns trigger language plpgsql as $$
begin
 if old.source is not null then
  insert into academic_history(mentor_id,previous_source,previous_academic,previous_bio)
  values(old.id,old.source,old.academic,old.bio);
 end if;
 return new;
end $$;
create trigger academic_edit before update of source,academic,bio on mentors
 for each row execute function record_academic_edit();
