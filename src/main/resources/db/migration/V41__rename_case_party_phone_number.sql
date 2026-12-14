ALTER TABLE case_party
  RENAME COLUMN phone_number TO phone_number_for_calls;

ALTER TABLE case_party
  RENAME COLUMN mobile_phone_number TO text_updates_phone_number;
