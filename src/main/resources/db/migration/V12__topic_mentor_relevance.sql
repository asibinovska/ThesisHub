create table topic_mentor_relevance (
  topic_id bigint not null references topics(id) on delete cascade,
  mentor_id bigint not null references mentors(id) on delete cascade,
  relevance_reason text not null check (length(trim(relevance_reason)) between 1 and 500),
  created_at timestamptz not null default now(),
  primary key (topic_id, mentor_id)
);
create index topic_mentor_relevance_by_mentor on topic_mentor_relevance(mentor_id, topic_id);
