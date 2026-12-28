-- Reference data is read as a single document. Operational relationships remain relational.
alter table mentors add column academic jsonb;
alter table mentors add constraint reference_only
 check (academic is null or (source is not null and not accepting));
