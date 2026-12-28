create table users(
 id bigserial primary key, first_name text not null,last_name text not null,email text unique,
 password_hash text, role text not null check(role in ('ADMIN','STUDENT','MENTOR')),
 active boolean not null default true, created timestamp not null default now(),
 check(not active or (email is not null and password_hash is not null))
);
create unique index email_lower on users(lower(email));
create table students(
 id bigint primary key references users, student_index text unique not null, program text not null, interests text
);
create table mentors(
 id bigint primary key references users, degree text not null, bio text, contact text, accepting boolean not null default true,
 source text, check(source is null or not accepting)
);
create table areas(id bigserial primary key,name text unique not null,description text,active boolean not null default true);
create table mentor_areas(mentor_id bigint references mentors,area_id bigint references areas,primary key(mentor_id,area_id));
create table topics(
 id bigserial primary key,mentor_id bigint not null references mentors,area_id bigint not null references areas,
 title text not null,summary text not null,description text not null,objective text not null,requirements text not null,
 tech text,outcome text not null,kind text not null check(kind in ('PRACTICAL','RESEARCH','MIXED')),
 status text not null check(status in ('AVAILABLE','ASSIGNED','DRAFT','ARCHIVED')),published timestamp,
 unique(id,mentor_id)
);
create table requests(
 id bigserial primary key,student_id bigint not null references students,mentor_id bigint not null references mentors,
 topic_id bigint, area_id bigint references areas, kind text not null,status text not null,
 motivation text,experience text,title text,description text,objective text,tech text,outcome text,note text,feedback text,
 created timestamp not null default now(),decided timestamp,closed timestamp,agreement text,
 foreign key(topic_id,mentor_id) references topics(id,mentor_id),
 check(status in ('PENDING','ACCEPTED','WITHDRAWN','REJECTED','CLOSED')),
 check((status='ACCEPTED')=(agreement is not null)),
 check(agreement in ('ACTIVE','COMPLETED','CANCELLED')),
 check(status!='ACCEPTED' or topic_id is not null),
 check((kind='TOPIC_APPLICATION' and topic_id is not null and motivation is not null and experience is not null)
 or (kind='CUSTOM_PROPOSAL' and title is not null and area_id is not null and description is not null and objective is not null and outcome is not null))
);
create unique index pending_once on requests(student_id,topic_id) where status='PENDING';
create unique index student_active on requests(student_id) where agreement='ACTIVE';
create unique index topic_active on requests(topic_id) where agreement='ACTIVE';
