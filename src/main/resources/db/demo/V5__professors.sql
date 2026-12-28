-- Do not change identifiers, credentials or historical demo associations.
insert into areas(name,description) values
 ('Машинско учење','Модели што учат од податоци'),
 ('Сајбер безбедност','Заштита на системи, податоци и мрежи'),
 ('Информациски системи','Моделирање, дизајн и примена на информациски системи')
on conflict(name) do nothing;

-- Иван Китановски
update mentors set degree='Вонреден професор, д-р', bio='Иван Китановски го започнал професионалниот пат како програмер во 2008 година. Следната година се вклучил во наставата како демонстратор на ФЕИТ. Во магистерското истражување испитувал како да се подобри пребарувањето на медицински содржини. На докторските студии го проширил ова прашање на документи што содржат повеќе видови податоци. На првиот циклус на ФИНКИ учествувал во наставата по воведни предмети од компјутерските науки, програмирање на клиентската страна, веб-дизајн и дизајн на интеракцијата меѓу човекот и компјутерот. Во неговата работа се среќаваат и визуелизацијата и обработката на слики.', contact='ivan.kitanovski@finki.ukim.mk',
 source='https://finki.ukim.mk/kadar/d-r-ivan-kitanovski/', academic='{
  "verified": "26.12.2026",
  "interests": "Обработка на слики, машинско учење, податочно рударење и софтверско инженерство.",
  "hours": "Среда · 12:00–14:00 · Ф11, онлајн\nЧетврток · 12:00–14:00 · Ф11, онлајн",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/ivan.kitanovski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=vonredni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1264-01.07.2022.pdf#page=101",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/ivan_kitanovski.pdf",
  "timeline": [
    {
      "year": 2009,
      "description": "Дипломирал на ФЕИТ во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1264-01.07.2022.pdf#page=101"
    },
    {
      "year": 2012,
      "description": "Магистрирал софтверско инженерство на ФИНКИ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1264-01.07.2022.pdf#page=101"
    },
    {
      "year": 2017,
      "description": "Докторирал на ФИНКИ со истражување на мултимодални медицински документи.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1264-01.07.2022.pdf#page=101"
    },
    {
      "year": 2022,
      "description": "Избор во звањето вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/ivan_kitanovski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2021/2022",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1264-01.07.2022.pdf#page=108",
      "winter": [
        {
          "title": "Вовед во компјутерските науки",
          "url": "https://finki.ukim.mk/subject/F23L1W007/"
        },
        {
          "title": "Интернет програмирање на клиентска страна",
          "url": "https://finki.ukim.mk/subject/F23L2W109/"
        }
      ],
      "summer": [
        {
          "title": "Основи на Веб дизајн",
          "url": "https://finki.ukim.mk/subject/F23L1S146/"
        },
        {
          "title": "Дизајн на интеракцијата човек-компјутер",
          "url": "https://finki.ukim.mk/subject/F23L3S010/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb
 where source='https://finki.ukim.mk/kadar/d-r-ivan-kitanovski/';

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-ivan-kitanovski/' and a.name in ('Машинско учење')
 on conflict do nothing;

-- Вангел Ајановски
update mentors set degree='Редовен професор, д-р', bio='Вангел Ајановски студирал на Институтот за информатика на ПМФ во Скопје. За систем за пријавување испити преку интернет добил универзитетска награда во 2000 година. Во истражувањата се занимавал со начинот на кој корисниците се движат низ јавните информациски системи и со приспособување на навигацијата. Во наставата ги поврзува логичкиот дизајн на системите со физичката организација и администрацијата на базите. Учествувал и во проекти за развој на академската мрежна инфраструктура. Бил вклучен во воспоставувањето на регионалната академија на Сиско во 2003 година.', contact='vangel.ajanovski@finki.ukim.mk',
 source='https://finki.ukim.mk/kadar/d-r-vangel-ajanovski/', academic='{
  "verified": "26.12.2026",
  "interests": "Јавни информациски системи, адаптивна навигација низ информации, моделирање и имплементација на бази на податоци.",
  "hours": "Понеделник · 10:00–11:45 · M3, онлајн\nЧетврток · 12:00–13:45 · M3, онлајн",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/vangel.ajanovski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=redovni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1283-01.05.2023.pdf#page=150",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/vangel_ajanovski.pdf",
  "timeline": [
    {
      "year": 1999,
      "description": "Дипломирал информатика на ПМФ во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1283-01.05.2023.pdf#page=150"
    },
    {
      "year": 2006,
      "description": "Магистрирал со труд за јавни информациски системи и портали.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1283-01.05.2023.pdf#page=150"
    },
    {
      "year": 2013,
      "description": "Докторирал и бил избран за доцент на ФИНКИ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1283-01.05.2023.pdf#page=150"
    },
    {
      "year": 2018,
      "description": "Избор за вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1283-01.05.2023.pdf#page=150"
    },
    {
      "year": 2023,
      "description": "Избор во звањето редовен професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/vangel_ajanovski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2022/2023",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1283-01.05.2023.pdf#page=160",
      "winter": [
        {
          "title": "Бази на податоци",
          "url": "https://finki.ukim.mk/subject/F23L3W004/"
        },
        {
          "title": "Компјутерски звук, музика и говор",
          "url": "https://finki.ukim.mk/subject/F23L3S115/"
        },
        {
          "title": "Администрација на бази податоци",
          "url": "https://finki.ukim.mk/subject/F23L3W074/"
        }
      ],
      "summer": []
    },
    {
      "year": "2021/2022",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1283-01.05.2023.pdf#page=159",
      "winter": [
        {
          "title": "Бази на податоци",
          "url": "https://finki.ukim.mk/subject/F23L3W004/"
        },
        {
          "title": "Компјутерски звук, музика и говор",
          "url": "https://finki.ukim.mk/subject/F23L3S115/"
        },
        {
          "title": "Администрација на бази податоци",
          "url": "https://finki.ukim.mk/subject/F23L3W074/"
        }
      ],
      "summer": [
        {
          "title": "Развојни процеси на информациски системи",
          "url": "https://oldsite.finki.ukim.mk/sites/default/files/Razvojni_procesi_na_informaciski_sistemi_0.pdf"
        },
        {
          "title": "Интернет технологии",
          "url": "https://finki.ukim.mk/subject/F23L2S110/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb
 where source='https://finki.ukim.mk/en/kadar/d-r-vangel-ajanovski/';

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-vangel-ajanovski/' and a.name in ('Бази на податоци','Информациски системи')
 on conflict do nothing;

-- Бојана Котеска
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Бојана','Котеска','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Вонреден професор, д-р','Бојана Котеска ги завршила додипломските студии на ФИНКИ како првенец на својата генерација. Добитничка е на универзитетското признание „Златник“ и на инженерското признание „Златен прстен“. Во наставата започнала како демонстратор на Институтот за информатика, а потоа продолжила на ФИНКИ. Одржувала настава по алгоритми, тимска работа, анализа и дизајн на софтвер и проверка на неговиот квалитет. Покрај истражувањето на научниот софтвер, работи и со биомедицински сигнали. Во мрежната академија на GÉANT го води делот посветен на анализа на податоци. Коавторка е и на две книги.','bojana.koteska@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-bojana-koteska/',
 '{
  "verified": "26.12.2026",
  "interests": "Тестирање и квалитет на научен софтвер, обработка на биомедицински сигнали, биосензори, машинско и длабоко учење.",
  "hours": "Среда · 12:00–14:00 · M2, онлајн\nЧетврток · 12:00–14:00 · M2, онлајн",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/bojana.koteska",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=vonredni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1282-15.04.2023.pdf#page=243",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/bojana_koteska_0.pdf",
  "timeline": [
    {
      "year": 2011,
      "description": "Дипломирала софтверско инженерство на ФИНКИ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1282-15.04.2023.pdf#page=243"
    },
    {
      "year": 2012,
      "description": "Магистрирала во областа на софтверското инженерство.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1282-15.04.2023.pdf#page=243"
    },
    {
      "year": 2017,
      "description": "Избрана за асистент-докторанд.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1282-15.04.2023.pdf#page=243"
    },
    {
      "year": 2018,
      "description": "Докторирала и била избрана за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1282-15.04.2023.pdf#page=243"
    },
    {
      "year": 2023,
      "description": "Избор во звањето вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/bojana_koteska_0.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2022/2023",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1282-15.04.2023.pdf#page=252",
      "winter": [
        {
          "title": "Алгоритми и податочни структури",
          "url": "https://finki.ukim.mk/subject/F18L2W001/"
        },
        {
          "title": "Вовед во компјутерските науки",
          "url": "https://finki.ukim.mk/subject/F23L1W007/"
        },
        {
          "title": "Тимски проект",
          "url": "https://finki.ukim.mk/subject/F23L3W021/"
        }
      ],
      "summer": [
        {
          "title": "Објектно ориентирана анализа и дизајн",
          "url": "https://finki.ukim.mk/subject/F23L2S015/"
        },
        {
          "title": "Софтверски квалитет и тестирање",
          "url": "https://finki.ukim.mk/subject/F18L3S019/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-bojana-koteska/' and a.name in ('Софтверско инженерство','Машинско учење','Наука за податоци')
 on conflict do nothing;

-- Ефтим Здравевски
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Ефтим','Здравевски','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Вонреден професор, д-р','Ефтим Здравевски студирал компјутерска техника, информатика и автоматика на ФЕИТ. Во магистерскиот труд истражувал методи за предвидување на однесувањето на корисниците. Докторското истражување го посветил на паралелното извршување алгоритми за подготовка и класификација на податоци. Наставната работа ја започнал на Институтот за компјутерска техника и информатика. Подготвувал вежби за дистрибуирани системи и анализа на податоци. Во наставата на ФИНКИ работел и со студенти на анализа на софтверски барања, алгоритми и аналитичка обработка на големи збирки податоци. Практично искуство стекнал и во дизајнирање и имплементација на софтвер во индустријата.','eftim.zdravevski@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-eftim-zdravevski/',
 '{
  "verified": "26.12.2026",
  "interests": "Машинско учење, податочно рударење, системи за поддршка на одлуки, складишта на податоци и сензорски мрежи.",
  "hours": "Објавен термин за 26.01.2027 (вторник)\n10:00–12:00 · ТМФ 119, онлајн",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/eftim.zdravevski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=vonredni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=369",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/eftim_zdravevski.pdf",
  "timeline": [
    {
      "year": 2008,
      "description": "Дипломирал на ФЕИТ во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=369"
    },
    {
      "year": 2010,
      "description": "Магистрирал со истражување на предвидувањето на корисничкото однесување.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=369"
    },
    {
      "year": 2015,
      "description": "Избран за асистент-докторанд.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=369"
    },
    {
      "year": 2017,
      "description": "Докторирал на ФИНКИ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=369"
    },
    {
      "year": 2022,
      "description": "Избор во звањето вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/eftim_zdravevski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2021/2022",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=376",
      "winter": [
        {
          "title": "Алгоритми и податочни структури",
          "url": "https://finki.ukim.mk/subject/F18L2W001/"
        }
      ],
      "summer": [
        {
          "title": "Анализа на софтверските барања",
          "url": "https://finki.ukim.mk/subject/F23L2S002/"
        },
        {
          "title": "Претприемништво",
          "url": "https://finki.ukim.mk/subject/F23L3S028/"
        },
        {
          "title": "Складови на податоци и аналитичка обработка",
          "url": "https://finki.ukim.mk/subject/F23L3S157/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-eftim-zdravevski/' and a.name in ('Бази на податоци','Наука за податоци','Вештачка интелигенција','Машинско учење','Информациски системи')
 on conflict do nothing;

-- Ѓорѓи Маџаров
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Ѓорѓи','Маџаров','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Редовен професор, д-р','Ѓорѓи Маџаров дипломирал на насоката компјутерска техника, информатика и автоматика. За успехот на студиите ги добил признанијата „Златник“ и „Златен прстен“. Во магистерската работа ја истражувал класификацијата на податоци во повеќе класи. Докторската дисертација ја одбранил на ФИНКИ. Практично искуство стекнал во тим за софтверски и веб-развој во Скопје. Во наставата на прв циклус предавал предмети што го следат развојот на програмерските вештини од структурно и објектно ориентирано програмирање до напредно програмирање и софтверско инженерство. Научните резултати ги презентирал на домашни и меѓународни конференции и во научни списанија.','gjorgji.madjarov@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-gjorgji-madzharov/',
 '{
  "verified": "26.12.2026",
  "interests": "Препознавање облици, методи за машинско учење и софтверско инженерство.",
  "hours": "Вторник · 15:00–17:00 · АНЕКС ФЕИТ, онлајн\nПеток · 10:00–12:00 · АНЕКС ФЕИТ, онлајн",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/gjorgji.madjarov",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=redovni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=131",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/gjorgji_madzharov.pdf",
  "timeline": [
    {
      "year": 2007,
      "description": "Дипломирал на ФЕИТ како првенец на генерацијата.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=131"
    },
    {
      "year": 2009,
      "description": "Магистрирал електротехнички науки.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=131"
    },
    {
      "year": 2012,
      "description": "Докторирал на ФИНКИ и бил избран за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=131"
    },
    {
      "year": 2017,
      "description": "Избран за вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=131"
    },
    {
      "year": 2021,
      "description": "Избор во звањето редовен професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/gjorgji_madzharov.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2020/2021",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=139",
      "winter": [
        {
          "title": "Напредно програмирање",
          "url": "https://finki.ukim.mk/subject/F23L3W140/"
        },
        {
          "title": "Структурно програмирање",
          "url": "https://finki.ukim.mk/subject/F23L1W020/"
        }
      ],
      "summer": [
        {
          "title": "Објектно-ориентирано програмирање",
          "url": "https://finki.ukim.mk/subject/F23L1S016/"
        },
        {
          "title": "Софтверско инженерство",
          "url": "https://finki.ukim.mk/subject/F23L2S029/"
        },
        {
          "title": "Визуелно програмирање",
          "url": "https://finki.ukim.mk/subject/F23L2S082/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-gjorgji-madzharov/' and a.name in ('Вештачка интелигенција','Софтверско инженерство','Машинско учење')
 on conflict do nothing;

-- Горан Велинов
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Горан','Велинов','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Редовен професор, д-р','Горан Велинов го насочил своето последипломско истражување кон дизајнот на складови на податоци. Во докторската дисертација на ПМФ ги разгледал начините за подобрување на оптимизацијата во релационите складови. На овие прашања им посветил и трудови во научни списанија и на меѓународни конференции. Има учествувано во меѓународните проекти ELISA, SEE-GRID и SEE-GRID2. Во наставата работел на основите на базите на податоци, напредните техники за нивна примена и користењето информациски системи за потребите на менаџментот. Во истражувањата посебно внимание посветува на повеќедимензионалното моделирање на податоците.','goran.velinov@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-goran-velinov/',
 '{
  "verified": "26.12.2026",
  "interests": "Оптимизација на релациони складови, повеќедимензионално моделирање на податоци и деловна интелигенција.",
  "hours": "Вторник · 10:00–12:00 · M3\nЧетврток · 10:00–12:00 · M3",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/goran.velinov",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=redovni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1193-01.06.2019.pdf#page=696",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/goran_velinov.pdf",
  "timeline": [
    {
      "year": 1997,
      "description": "Завршил студии по информатика на ПМФ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1193-01.06.2019.pdf#page=696"
    },
    {
      "year": 2005,
      "description": "Одбранил магистерски труд за дизајн на складови на податоци.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1193-01.06.2019.pdf#page=696"
    },
    {
      "year": 2008,
      "description": "Докторирал информатички науки на ПМФ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1193-01.06.2019.pdf#page=696"
    },
    {
      "year": 2010,
      "description": "Избран за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1193-01.06.2019.pdf#page=696"
    },
    {
      "year": 2019,
      "description": "Избор во звањето редовен професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/goran_velinov.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2018/2019",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1193-01.06.2019.pdf#page=704",
      "winter": [
        {
          "title": "Бази на податоци",
          "url": "https://finki.ukim.mk/subject/F23L3W004/"
        },
        {
          "title": "Менаџмент информациски системи",
          "url": "https://finki.ukim.mk/subject/F23L3W027/"
        }
      ],
      "summer": []
    },
    {
      "year": "2017/2018",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1193-01.06.2019.pdf#page=704",
      "winter": [
        {
          "title": "Бази на податоци",
          "url": "https://finki.ukim.mk/subject/F23L3W004/"
        },
        {
          "title": "Менаџмент информациски системи",
          "url": "https://finki.ukim.mk/subject/F23L3W027/"
        }
      ],
      "summer": [
        {
          "title": "Концепти на информатичко општество",
          "url": "https://finki.ukim.mk/subject/F23L2S119/"
        },
        {
          "title": "Напредни бази на податоци",
          "url": "https://finki.ukim.mk/subject/F23L3S138/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-goran-velinov/' and a.name in ('Бази на податоци','Наука за податоци','Информациски системи')
 on conflict do nothing;

-- Игор Мишковски
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Игор','Мишковски','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Редовен професор, д-р','Игор Мишковски почнал да работи како демонстратор на Институтот за компјутерска техника и информатика веднаш по дипломирањето. Како помлад асистент учествувал во подготовката на аудиториски и лабораториски вежби. Докторските студии ги продолжил на Политехничкиот факултет во Торино. Неговата истражувачка работа ги опфаќа структурата и ранливоста на комплексните мрежи. На ФИНКИ учествувал во наставата по мрежи и безбедност, мобилни платформи, архитектура на компјутери и оперативни системи. Соработувал и во подготовката на книги и во научни и применети проекти. Неговите интереси ги опфаќаат и веб-технологиите и проектирањето системи на чип.','igor.mishkovski@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-igor-mishkovski/',
 '{
  "verified": "26.12.2026",
  "interests": "Комплексни мрежи и нивната ранливост, безжични ад хок мрежи, веб-технологии и системи на чип.",
  "hours": "Среда · 08:00–10:00 · M10",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/igor.mishkovski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=redovni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=149",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/igor_mishkovski.pdf",
  "timeline": [
    {
      "year": 2005,
      "description": "Дипломирал на Електротехничкиот факултет во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=149"
    },
    {
      "year": 2008,
      "description": "Магистрирал на ФЕИТ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=149"
    },
    {
      "year": 2012,
      "description": "Одбранил докторска дисертација во Торино.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=149"
    },
    {
      "year": 2017,
      "description": "Избор за вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=149"
    },
    {
      "year": 2021,
      "description": "Избор во звањето редовен професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/igor_mishkovski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2020/2021",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1248-01.11.2021.pdf#page=158",
      "winter": [
        {
          "title": "Компјутерски мрежи и безбедност",
          "url": "https://finki.ukim.mk/subject/F23L2W014/"
        },
        {
          "title": "Мобилни платформи и програмирање",
          "url": "https://finki.ukim.mk/subject/F23L3W129/"
        },
        {
          "title": "Персонални и ад хок мрежи",
          "url": null
        }
      ],
      "summer": [
        {
          "title": "Архитектура и организација на компјутери",
          "url": "https://finki.ukim.mk/subject/F23L1S003/"
        },
        {
          "title": "Оперативни системи",
          "url": "https://finki.ukim.mk/subject/F23L2S017/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-igor-mishkovski/' and a.name in ('Компјутерски мрежи','Мобилни апликации')
 on conflict do nothing;

-- Ивица Димитровски
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Ивица','Димитровски','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Редовен професор, д-р','Ивица Димитровски ја започнал наставната работа како демонстратор во 2005 година. Потоа бил избран за помлад асистент и асистент. Како гостин истражувач работел во Институтот „Јожеф Стефан“ во Љубљана. Во докторската дисертација се занимавал со пребарување слики според нивната содржина. Во наставата на првиот циклус работел на програмирање, дизајн на кориснички интерфејси и дигитална обработка на слика. Неговото наставно искуство опфаќа и вежби од областите на визуелизацијата и виртуелната реалност. Коавтор е на поглавја во книги и на научни трудови од својата област.','ivica.dimitrovski@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-ivica-dimitrovski/',
 '{
  "verified": "26.12.2026",
  "interests": "Анализа на слики и видео, издвојување визуелни карактеристики, пребарување мултимедијални содржини и машинско учење.",
  "hours": "Среда · 10:00–12:00 · АНЕКС ФЕИТ\nПеток · 10:00–12:00 · АНЕКС ФЕИТ",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/ivica.dimitrovski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=redovni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1239-01.06.2021.pdf#page=502",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/ivica_dimitrovski.pdf",
  "timeline": [
    {
      "year": 2005,
      "description": "Дипломирал на Електротехничкиот факултет во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1239-01.06.2021.pdf#page=502"
    },
    {
      "year": 2008,
      "description": "Магистрирал на ФЕИТ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1239-01.06.2021.pdf#page=502"
    },
    {
      "year": 2011,
      "description": "Докторирал и бил избран за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1239-01.06.2021.pdf#page=502"
    },
    {
      "year": 2016,
      "description": "Избор за вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1239-01.06.2021.pdf#page=502"
    },
    {
      "year": 2021,
      "description": "Избор во звањето редовен професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/ivica_dimitrovski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2020/2021",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1239-01.06.2021.pdf#page=511",
      "winter": [
        {
          "title": "Структурно програмирање",
          "url": "https://finki.ukim.mk/subject/F23L1W020/"
        },
        {
          "title": "Шаблони за дизајн на кориснички интерфејси",
          "url": "https://finki.ukim.mk/subject/F23L2W167/"
        }
      ],
      "summer": [
        {
          "title": "Објектно-ориентирано програмирање",
          "url": "https://finki.ukim.mk/subject/F23L1S016/"
        },
        {
          "title": "Дигитално процесирање на слика",
          "url": "https://finki.ukim.mk/subject/F23L2S095/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-ivica-dimitrovski/' and a.name in ('Интеракција човек-компјутер','Машинско учење','Вештачка интелигенција')
 on conflict do nothing;

-- Панче Рибарски
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Панче','Рибарски','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Вонреден професор, д-р','Панче Рибарски бил демонстратор на Институтот за информатика во текот на додипломските студии. По дипломирањето работел како асистент, а во 2009 година бил избран за соработник на ПМФ. На последипломските студии се насочил кон софтверското инженерство. Во докторската дисертација истражувал модел за електронско гласање на уреди со ограничени можности. Неговата наставна работа опфаќа теми од оперативните и дистрибуираните системи, софтверските архитектури и процесите за интеграција и испорака на софтвер. Објавувал трудови за електронска сигурност и гласање. Посебен интерес покажува и за секојдневната примена на мобилните технологии.','pance.ribarski@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-panche-ribarski/',
 '{
  "verified": "26.12.2026",
  "interests": "Безбедност на софтверот, електронско гласање, криптографија и мобилни технологии.",
  "hours": "Објавени термини за 19 и 21.01.2027\nВторник и четврток · 10:00–12:00 · ТМФ 26",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/pance.ribarski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=vonredni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1261-15.05.2022.pdf#page=235",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/panche_ribarski.pdf",
  "timeline": [
    {
      "year": 2008,
      "description": "Дипломирал информатика на ПМФ во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1261-15.05.2022.pdf#page=235"
    },
    {
      "year": 2011,
      "description": "Одбранил магистерски труд од областа на софтверското инженерство.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1261-15.05.2022.pdf#page=235"
    },
    {
      "year": 2017,
      "description": "Докторирал на ФИНКИ и бил избран за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1261-15.05.2022.pdf#page=235"
    },
    {
      "year": 2022,
      "description": "Избор во звањето вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/panche_ribarski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2021/2022",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1261-15.05.2022.pdf#page=244",
      "winter": [
        {
          "title": "Вовед во компјутерските науки",
          "url": "https://finki.ukim.mk/subject/F23L1W007/"
        },
        {
          "title": "Дистрибуирани системи",
          "url": "https://finki.ukim.mk/subject/F23L3W064/"
        },
        {
          "title": "Професионални вештини",
          "url": "https://finki.ukim.mk/subject/F23L1W018/"
        }
      ],
      "summer": []
    },
    {
      "year": "2020/2021",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1261-15.05.2022.pdf#page=244",
      "winter": [
        {
          "title": "Вовед во компјутерските науки",
          "url": "https://finki.ukim.mk/subject/F23L1W007/"
        },
        {
          "title": "Дистрибуирани системи",
          "url": "https://finki.ukim.mk/subject/F23L3W064/"
        },
        {
          "title": "Професионални вештини",
          "url": "https://finki.ukim.mk/subject/F23L1W018/"
        }
      ],
      "summer": [
        {
          "title": "Континуирана интеграција и испорака",
          "url": "https://finki.ukim.mk/subject/F18L3S118/"
        },
        {
          "title": "Сервисно ориентирани архитектури",
          "url": "https://finki.ukim.mk/subject/F23L3S155/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-panche-ribarski/' and a.name in ('Софтверско инженерство','Сајбер безбедност')
 on conflict do nothing;

-- Петре Ламески
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Петре','Ламески','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Вонреден професор, д-р','Петре Ламески започнал да работи како демонстратор на ФЕИТ во годината кога дипломирал. Во магистерското истражување се занимавал со локализација во роботиката. Во докторската дисертација ги поврзал обработката на слики и машинското учење за препознавање растителни видови. Учествувал во изведување вежби од роботика, вештачка интелигенција и анализа на податоци. Во наставата на ФИНКИ обработувал и теми од машинска визија, мобилни информациски системи, развој на апликации и дизајн на софтверски решенија. Меѓу неговите истражувачки интереси се и анализата на временски серии и когнитивните системи.','petre.lameski@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-petre-lameski/',
 '{
  "verified": "26.12.2026",
  "interests": "Интелигентни мобилни роботи, машинско учење и визија, когнитивни системи и анализа на временски серии.",
  "hours": "Среда · 10:00–12:00 · Деканат\nЧетврток · 10:00–12:00 · Деканат",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/petre.lameski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=vonredni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=396",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/petre_lameski.pdf",
  "timeline": [
    {
      "year": 2008,
      "description": "Дипломирал на ФЕИТ во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=396"
    },
    {
      "year": 2011,
      "description": "Одбранил магистерски труд од областа на роботиката според билтенот на УКИМ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=396"
    },
    {
      "year": 2014,
      "description": "Избран за асистент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=396"
    },
    {
      "year": 2017,
      "description": "Докторирал на ФИНКИ и бил избран за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=396"
    },
    {
      "year": 2022,
      "description": "Избор во звањето вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/petre_lameski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2021/2022",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1266-15.8.2022.pdf#page=404",
      "winter": [
        {
          "title": "Алгоритми и податочни структури",
          "url": "https://finki.ukim.mk/subject/F18L2W001/"
        },
        {
          "title": "Мобилни информациски системи",
          "url": "https://finki.ukim.mk/subject/F23L3W128/"
        },
        {
          "title": "Машинска визија",
          "url": "https://finki.ukim.mk/subject/F23L3W123/"
        },
        {
          "title": "Дизајн и архитектура на софтвер",
          "url": "https://finki.ukim.mk/subject/F23L3W009/"
        }
      ],
      "summer": [
        {
          "title": "Интегрирани системи",
          "url": "https://finki.ukim.mk/subject/F18L3S012/"
        },
        {
          "title": "Мобилни апликации",
          "url": "https://finki.ukim.mk/subject/F23L3S127/"
        },
        {
          "title": "Објектно ориентирана анализа и дизајн",
          "url": "https://finki.ukim.mk/subject/F23L2S015/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-petre-lameski/' and a.name in ('Вештачка интелигенција','Мобилни апликации','Машинско учење','Наука за податоци')
 on conflict do nothing;

-- Соња Филипоска
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Соња','Филипоска','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Редовен професор, д-р','Соња Филипоска ја започнала академската работа како помлад асистент на Институтот за компјутерска техника и информатика. Магистерските и докторските студии ги завршила на ФЕИТ во Скопје. Во наставата на прв циклус ги опфаќала основите на компјутерските мрежи, нивниот дизајн, безбедноста и организацијата на техничката поддршка. Учествувала во домашни и меѓународни научни проекти и проекти за практична примена на истражувањата. Покрај научните трудови, подготвувала и книги за изучување на апликативен софтвер. Во истражувањата на комуникациските технологии се занимава и со безжични ад хок мрежи и електромагнетна компатибилност.','sonja.filiposka@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-sonja-filiposka/',
 '{
  "verified": "26.12.2026",
  "interests": "Безжични мобилни ад хок мрежи, комплексни и компјутерски мрежи, апликативен софтвер и електромагнетна компатибилност.",
  "hours": "Понеделник · 12:00–14:00 · ТМФ 10\nСреда · 10:00–12:00 · ТМФ 10",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/sonja.filiposka",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=redovni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1190-15.04.2019.pdf#page=789",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/sonja_filiposka.pdf",
  "timeline": [
    {
      "year": 2003,
      "description": "Дипломирала на Електротехничкиот факултет во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1190-15.04.2019.pdf#page=789"
    },
    {
      "year": 2007,
      "description": "Магистрирала на ФЕИТ и била избрана за асистент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1190-15.04.2019.pdf#page=789"
    },
    {
      "year": 2009,
      "description": "Докторирала и била избрана за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1190-15.04.2019.pdf#page=789"
    },
    {
      "year": 2014,
      "description": "Избор за вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1190-15.04.2019.pdf#page=789"
    },
    {
      "year": 2019,
      "description": "Избор во звањето редовен професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/sonja_filiposka.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2018/2019",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1190-15.04.2019.pdf#page=807",
      "winter": [
        {
          "title": "Компјутерски мрежи",
          "url": "https://finki.ukim.mk/subject/F18L2W046/"
        },
        {
          "title": "Мрежи од следната генерација",
          "url": "https://akreditacii.finki.ukim.mk/subject/CSEW713"
        },
        {
          "title": "Управување со техничка поддршка",
          "url": "https://finki.ukim.mk/subject/F23L2W165/"
        },
        {
          "title": "Мрежни оперативни системи",
          "url": "https://oldsite.finki.ukim.mk/sites/default/files/Mrezni_operativni_sistemi.pdf"
        }
      ],
      "summer": [
        {
          "title": "Дизајн на компјутерски мрежи",
          "url": "https://finki.ukim.mk/subject/F23L3S063/"
        },
        {
          "title": "Основи на сајбер безбедноста",
          "url": "https://finki.ukim.mk/subject/F23L2S066/"
        },
        {
          "title": "Мрежна безбедност",
          "url": "https://finki.ukim.mk/subject/F18L3W065/"
        },
        {
          "title": "Креативни вештини за решавање проблеми",
          "url": "https://finki.ukim.mk/subject/F23L1S120/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-sonja-filiposka/' and a.name in ('Компјутерски мрежи','Сајбер безбедност')
 on conflict do nothing;

-- Владимир Здравески
with person as (
 insert into users(first_name,last_name,role,active,created)
 values('Владимир','Здравески','MENTOR',false,'2026-12-26') returning id
)
insert into mentors(id,degree,bio,contact,accepting,source,academic)
select id,'Вонреден професор, д-р','Владимир Здравески ја започнал наставната работа на Институтот за компјутерска техника и информатика на ФЕИТ. Подготвувал аудиториски и лабораториски вежби за компјутерски мрежи, безжични комуникации и мрежни оперативни системи. На магистерските студии истражувал како готови хардверски компоненти може автоматски да се состават во систем. Докторската работа ја посветил на примена на податоци за подобрување на хардверски кола и системи. Во наставата на ФИНКИ работел и на паралелно процесирање, организација на компјутерите и управување со проекти од информациските технологии. Други области на интерес му се семантичкиот веб, развојот на веб-системи и системскиот софтвер.','vladimir.zdraveski@finki.ukim.mk',false,'https://finki.ukim.mk/kadar/d-r-vladimir-zdraveski/',
 '{
  "verified": "26.12.2026",
  "interests": "Проектирање дигитални системи, семантички веб, веб-системи, системски софтвер и компјутерски мрежи.",
  "hours": "Понеделник · 20:00–21:00 · M7, онлајн\nСреда · 18:00–21:00 · M7, онлајн",
  "consultationUrl": "https://konsultacii.finki.ukim.mk/display/vladimir.zdraveski",
  "directoryUrl": "https://finki.ukim.mk/kadar/?kat=vonredni_profesori",
  "reportUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/1274-15.12.2022.pdf#page=114",
  "decisionUrl": "https://finki.ukim.mk/wp-content/uploads/2026/08/vladimir_zdraveski.pdf",
  "timeline": [
    {
      "year": 2010,
      "description": "Дипломирал на ФЕИТ во Скопје.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1274-15.12.2022.pdf#page=114"
    },
    {
      "year": 2012,
      "description": "Одбранил магистерски труд за составување системи од готови компоненти.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1274-15.12.2022.pdf#page=114"
    },
    {
      "year": 2017,
      "description": "Докторирал на ФИНКИ.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1274-15.12.2022.pdf#page=114"
    },
    {
      "year": 2018,
      "description": "Избран за доцент.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1274-15.12.2022.pdf#page=114"
    },
    {
      "year": 2023,
      "description": "Избор во звањето вонреден професор.",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/vladimir_zdraveski.pdf"
    }
  ],
  "teaching": [
    {
      "year": "2021/2022",
      "url": "https://finki.ukim.mk/wp-content/uploads/2026/08/1274-15.12.2022.pdf#page=123",
      "winter": [
        {
          "title": "Бизнис и менаџмент",
          "url": "https://finki.ukim.mk/subject/F23L1W005/"
        },
        {
          "title": "Паралелно и дистрибуирано процесирање",
          "url": "https://finki.ukim.mk/subject/F23L3W037/"
        }
      ],
      "summer": [
        {
          "title": "Архитектура и организација на компјутери",
          "url": "https://finki.ukim.mk/subject/F23L1S003/"
        },
        {
          "title": "Концепти на информатичко општество",
          "url": "https://finki.ukim.mk/subject/F23L2S119/"
        },
        {
          "title": "Управување со ИКТ проекти",
          "url": "https://finki.ukim.mk/subject/F23L3S022/"
        }
      ]
    }
  ],
  "unclassified": []
}'::jsonb from person;

insert into mentor_areas(mentor_id,area_id)
 select m.id,a.id from mentors m cross join areas a
 where m.source='https://finki.ukim.mk/kadar/d-r-vladimir-zdraveski/' and a.name in ('Веб програмирање','Компјутерски мрежи')
 on conflict do nothing;

