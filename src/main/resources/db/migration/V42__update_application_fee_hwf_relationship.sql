ALTER TABLE fee_help_with_fees
  ADD CONSTRAINT fee_help_with_fees_application_fee_id_key UNIQUE (application_fee_id);

ALTER TABLE application_fee
  DROP COLUMN need_help_with_application_fee;
