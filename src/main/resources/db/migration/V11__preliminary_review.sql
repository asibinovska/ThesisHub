alter table requests add column source_topic_id bigint references topics;
alter table requests add column submitted_at timestamp;
alter table requests add column review_revision integer not null default 0;

-- Replace the v1 checks while preserving the shape of historical requests.
do $$
declare rule record;
begin
  for rule in select conname from pg_constraint where conrelid='requests'::regclass and contype='c'
  loop
    execute format('alter table requests drop constraint %I', rule.conname);
  end loop;
end $$;

alter table requests
  add check (status in ('PENDING','SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED','ACCEPTED','WITHDRAWN','REJECTED','CLOSED')),
  add check ((status='ACCEPTED')=(agreement is not null)),
  add check (agreement in ('ACTIVE','COMPLETED','CANCELLED')),
  add check (status<>'ACCEPTED' or topic_id is not null or submitted_at is not null),
  add check ((kind='TOPIC_APPLICATION' and topic_id is not null and motivation is not null and experience is not null)
          or (kind='CUSTOM_PROPOSAL' and title is not null and area_id is not null and description is not null and objective is not null and outcome is not null)),
  add check (submitted_at is null or (kind='CUSTOM_PROPOSAL' and topic_id is null and proposal is not null)),
  add check (status not in ('SUBMITTED','UNDER_REVIEW','REVISION_REQUESTED') or submitted_at is not null);

create table proposal_events (
  id bigint generated always as identity primary key,
  request_id bigint not null references requests,
  actor_id bigint not null references users,
  status text not null,
  occurred timestamp not null default now(),
  message text,
  snapshot text
);
create index proposal_events_request on proposal_events(request_id,id);
