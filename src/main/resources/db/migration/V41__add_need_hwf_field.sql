ALTER TABLE fee_help_with_fees
  ADD COLUMN need_help_with_fees YES_NO,
  ALTER COLUMN applied_for_help_with_fees DROP NOT NULL;
