alter table requests
  add student_confirmed_at timestamp,
  add mentor_confirmed_at timestamp,
  add constraint readiness_pair check (
    (agreement is not distinct from 'COMPLETED') =
    (student_confirmed_at is not null and mentor_confirmed_at is not null)
    and (agreement is distinct from 'COMPLETED' or closed is not null)
    and (agreement is not null or (student_confirmed_at is null and mentor_confirmed_at is null))
  );
drop index student_active;
drop index topic_active;
create unique index student_active on requests(student_id) where agreement in ('ACTIVE','COMPLETED');
create unique index topic_active on requests(topic_id) where agreement in ('ACTIVE','COMPLETED');

create function protect_completed() returns trigger language plpgsql as $$
begin
 if old.agreement='COMPLETED' then
   raise exception 'Completed agreement is final' using errcode='23514';
 end if;
 if tg_op='DELETE' then return old; end if;
 if old.agreement='CANCELLED' and new.agreement is distinct from old.agreement then
   raise exception 'Cancelled agreement is final' using errcode='23514';
 end if;
 return new;
end $$;
create trigger completed_guard before update or delete on requests
 for each row execute function protect_completed();

create or replace function validate_reservation() returns trigger language plpgsql as $$
declare k bigint;
begin
 if tg_table_name='topics' then k:=new.id;
 elsif tg_op='DELETE' then k:=old.topic_id;
 else k:=new.topic_id; end if;
 if exists(select from topics t where t.id=k and
   ((t.status='ASSIGNED') <> exists(select from requests r where r.topic_id=k and r.agreement in ('ACTIVE','COMPLETED'))
    or (t.status<>'AVAILABLE' and exists(select from requests r where r.topic_id=k
        and r.status in ('SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED'))))) then
    raise exception 'Inconsistent topic reservation' using errcode='23514';
 end if;
 return null;
end $$;
create or replace function validate_area_links() returns trigger language plpgsql as $$
begin
 if exists(select from topics t where t.status in ('DRAFT','AVAILABLE','ASSIGNED')
           and not exists(select from mentor_areas ma where ma.area_id=t.area_id and ma.mentor_id=t.mentor_id))
    or exists(select from areas a where not a.active and (
      exists(select from mentor_areas where area_id=a.id)
      or exists(select from topics where area_id=a.id)
      or exists(select from requests where area_id=a.id and
          (agreement in ('ACTIVE','COMPLETED') or status in ('SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED')))
      or exists(select from thesis_drafts where answers->>'area'=a.id::text))) then
   raise exception 'Area still in use' using errcode='23514';
 end if;
 return null;
end $$;
