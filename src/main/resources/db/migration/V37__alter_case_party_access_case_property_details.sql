ALTER TABLE case_party_access_code
  RENAME TO case_party_access;

ALTER TABLE case_party_access
  DROP CONSTRAINT uq_case_party_access_code_case_party;

ALTER TABLE case_party_access
  ADD CONSTRAINT uq_case_party_access_case_party UNIQUE (case_party_id);


ALTER TABLE case_property_details
  DROP COLUMN status,
  DROP COLUMN method,
  DROP COLUMN channel,
  DROP COLUMN version,
  DROP COLUMN market_rent_case_type;
