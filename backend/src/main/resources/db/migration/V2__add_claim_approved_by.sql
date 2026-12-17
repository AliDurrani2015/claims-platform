-- Who approved the claim. Needed so that the same person cannot also settle it.
alter table claim add column approved_by varchar(60);

-- Claims approved before this change: the approver is already in the history.
update claim set approved_by = (
    select max(a.actor) from claim_activity a where a.claim_id = claim.id and a.type = 'APPROVED'
);
