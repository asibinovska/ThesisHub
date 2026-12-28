-- Use the generated identifier even when local registrations already exist.
with person as (
    insert into users(first_name,last_name,role,active,created)
    values ('Иван','Китановски','MENTOR',false,'2026-12-26')
    returning id
), profile as (
    insert into mentors(id,degree,bio,contact,accepting,source)
    select id,'Вонреден професор, д-р',
           'Иван Китановски започнал да работи како програмер во 2008 година. Следната година се вклучил во наставата на ФЕИТ како демонстратор. Во своето истражување на ФИНКИ се занимавал со пребарување медицински документи што комбинираат слики и текст.',
           'ivan.kitanovski@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-ivan-kitanovski/'
    from person returning id
)
insert into mentor_areas(mentor_id,area_id)
select profile.id,areas.id from profile cross join areas where areas.id in (1,3,4,5,6);
