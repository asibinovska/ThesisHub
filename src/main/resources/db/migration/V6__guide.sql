alter table topics drop constraint topics_kind_check,
 add check(kind in ('PRACTICAL','RESEARCH','THEORETICAL','MIXED')),
 add difficulty text check(difficulty in ('BEGINNER','INTERMEDIATE','ADVANCED')),
 add estimated_months integer check(estimated_months between 1 and 36);
alter table students add preferences jsonb;
alter table requests add proposal text, add proposal_kind text, add proposal_months integer;
create table thesis_drafts(
 id uuid primary key, student_id bigint not null references students,
 answers jsonb not null, step integer not null check(step between 1 and 7),
 updated timestamp not null default now(), revision integer not null default 0,
 request_id bigint unique references requests);
create index draft_owner on thesis_drafts(student_id,updated desc);
create table technologies(name text primary key, category text not null, active boolean not null default true);
create unique index technology_name on technologies(lower(name));
insert into technologies(name,category)
 select unnest(string_to_array(names,',')),category from (values
 ('Јазици','Java,Python,C++,C#,JavaScript,Kotlin,Swift'),
 ('Веб','Spring Boot,Django,.NET,Node.js,React,Angular,HTML,CSS,Vue'),
 ('Податоци','SQL,PostgreSQL,MySQL,MongoDB,Pandas,NumPy,TensorFlow,PyTorch'),
 ('Алатки и околини','Flutter,Docker,Git,Linux,Figma')) as groups(category,names);
insert into technologies(name,category) select trim(s),'Други' from topics cross join lateral regexp_split_to_table(tech,',') s where trim(s)<>'' on conflict do nothing;
