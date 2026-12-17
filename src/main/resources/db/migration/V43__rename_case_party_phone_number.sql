ALTER TABLE case_party
  RENAME COLUMN phone_number TO phone_number_for_calls;

ALTER TABLE case_party
  RENAME COLUMN mobile_phone_number TO text_updates_phone_number;

ALTER TABLE case_party
  RENAME COLUMN contact_by_text TO text_updates;

ALTER TABLE application_fee
  ALTER COLUMN amount TYPE NUMERIC(18,2);

ALTER TABLE missing_information_request
  ALTER COLUMN other_documents_information_description TYPE VARCHAR(500);

ALTER TABLE scheduled_tasks
  ALTER COLUMN execution_time TYPE TIMESTAMP,
  ALTER COLUMN last_success TYPE TIMESTAMP,
  ALTER COLUMN last_failure TYPE TIMESTAMP,
  ALTER COLUMN last_heartbeat TYPE TIMESTAMP;

ALTER TABLE case_property_details
  ALTER COLUMN applicant_suggested_market_rent_reasons TYPE VARCHAR(500);

ALTER TABLE tenancy_details
  ADD COLUMN case_property_address_id BIGINT REFERENCES case_property_address (id);

CREATE INDEX tenancy_details_case_property_address_id_idx
  ON tenancy_details (case_property_address_id);
