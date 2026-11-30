ALTER TABLE case_property_address
  ALTER COLUMN address_line_1 DROP NOT NULL,
  ALTER COLUMN town_city DROP NOT NULL,
  ALTER COLUMN post_code DROP NOT NULL;

ALTER TABLE case_party_address
  ALTER COLUMN address_line_1 DROP NOT NULL,
  ALTER COLUMN town_city DROP NOT NULL,
  ALTER COLUMN post_code DROP NOT NULL;

ALTER TABLE notice_of_rent_change
  ALTER COLUMN received_landlord_notice_proposing_new_rent DROP NOT NULL;
