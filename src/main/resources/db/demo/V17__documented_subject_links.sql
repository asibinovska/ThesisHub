-- Academic relevance to existing documented curricula, independent of topic authorship.
insert into topic_subjects(topic_id,code,title,source)
select t.id,s.code,s.subject,'https://finki.ukim.mk/subject/' || s.code || '/'
from (values
 ('Следење задачи за тимски проекти','F23L2W109','Интернет програмирање на клиентска страна'),
 ('Размена на студентски материјали','F23L2W109','Интернет програмирање на клиентска страна'),
 ('Редизајн на академски портал','F23L3S010','Дизајн на интеракцијата човек-компјутер'),
 ('Употребливост на образовен квиз','F23L3S010','Дизајн на интеракцијата човек-компјутер'),
 ('Пристапност на студентски портали','F23L1S146','Основи на веб дизајн')
) s(topic,code,subject)
join topics t on t.title=s.topic and t.status='IDEA'
on conflict do nothing;
