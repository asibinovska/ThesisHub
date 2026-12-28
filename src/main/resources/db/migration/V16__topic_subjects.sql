create table topic_subjects (
  topic_id bigint not null references topics on delete cascade,
  code text not null,
  title text not null,
  source text not null,
  primary key (topic_id, code)
);
