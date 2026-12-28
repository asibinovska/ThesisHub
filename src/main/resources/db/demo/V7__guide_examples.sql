update topics set difficulty=(array['BEGINNER','INTERMEDIATE','ADVANCED'])[1+id%3], estimated_months=2+id%6 where id<=20 and mentor_id between 2 and 6 and status='AVAILABLE';
update topics set tech='Java, Spring Boot, PostgreSQL, Docker',difficulty='INTERMEDIATE',estimated_months=4 where id=9 and title='Резервации за лабораториски вежби' and tech='Java, PostgreSQL' and status='AVAILABLE';
update topics set kind='THEORETICAL' where id=16 and title='Споредба на мрежни протоколи' and status='AVAILABLE';
update students set preferences='{"area":"1","tech":"Java,Spring Boot,PostgreSQL","kind":"PRACTICAL","time":"4","level":"BEGINNER"}' where id=7 and student_index='290007';
insert into thesis_drafts(id,student_id,answers,step) select gen_random_uuid(),id,'{"title":"Платформа за размена на книги","area":"1","kind":"PRACTICAL","idea":"Студентите ќе разменуваат учебници преку заеднички каталог."}',2 from students where id=7 and student_index='290007';
