-- Older drafts retain their answers and revision. Revisit the idea when an old
-- intermediate step had not yet reached mentor selection.
update thesis_drafts
set step = case when step = 7 then 3 else 1 end
where step > 1;
