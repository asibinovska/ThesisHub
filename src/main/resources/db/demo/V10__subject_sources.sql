-- Additional institution-published curricula, including one documented historical course.
update mentors set academic=jsonb_set(academic,'{teaching}',
 '[{"year":"Прв циклус · историска предметна програма","url":"https://finki.ukim.mk/sites/default/files/Inteligentni_informaciski_sistemi.pdf#page=1","winter":[],"summer":[{"title":"Интелигентни информациски системи","url":"https://finki.ukim.mk/sites/default/files/Inteligentni_informaciski_sistemi.pdf#page=1"}]}]')
where source='https://finki.ukim.mk/kadar/d-r-sonja-gievska/';

update mentors set academic=jsonb_set(academic,'{teaching}',
 '[{"year":"Втор циклус · предметна програма","url":"https://finki.ukim.mk/subject/m23_s_034/","winter":[],"summer":[{"title":"Графови на знаење","url":"https://finki.ukim.mk/subject/m23_s_034/"}]}]')
where source='https://finki.ukim.mk/kadar/d-r-riste-stojanov/';

update mentors set academic=jsonb_set(academic,'{timeline}',
 '[{"year":1996,"description":"Дипломирал на Електротехничкиот факултет во Скопје.","url":"https://old.finki.ukim.mk/mk/staff/dimitar-trajanov"},{"year":1998,"description":"Магистрирал на Електротехничкиот факултет во Скопје.","url":"https://old.finki.ukim.mk/mk/staff/dimitar-trajanov"}]'::jsonb || (academic->'timeline'))
where source='https://finki.ukim.mk/kadar/d-r-dimitar-trajanov/';
