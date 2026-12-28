-- Keep existing categories and activation settings, including manual deactivations.
insert into technologies(name, category)
select min(btrim(tag)), 'Технологии од дипломски теми'
from topics cross join lateral regexp_split_to_table(tech, ',') as tag
where status='IDEA' and btrim(tag) <> ''
group by lower(btrim(tag))
on conflict do nothing;
