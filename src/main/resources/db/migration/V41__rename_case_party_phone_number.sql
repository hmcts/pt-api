ALTER TABLE case_party
  RENAME COLUMN phone_number TO phone_number_for_calls;

ALTER TABLE case_party
  RENAME COLUMN mobile_phone_number TO text_updates_phone_number;

ALTER TABLE case_party
  RENAME COLUMN contact_by_text TO text_updates;

ALTER TABLE application_fee
  ALTER COLUMN amount TYPE NUMERIC(18,2);
