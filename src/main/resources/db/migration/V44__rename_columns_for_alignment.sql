ALTER TABLE case_property_details
  RENAME COLUMN floorplan_manual_details TO floor_plan_manual_details;

ALTER TABLE case_property_details
  RENAME COLUMN property_indoor_features TO indoor_features;

ALTER TABLE case_property_details
  RENAME COLUMN other_household_management_charges TO any_other_household_management_charges;

ALTER TABLE case_property_details
  RENAME COLUMN other_household_management_charges_details TO any_other_household_management_charges_details;

ALTER TABLE case_property_address
  RENAME COLUMN post_code TO postcode;

ALTER TABLE case_party_address
  RENAME COLUMN post_code TO postcode;

ALTER TABLE case_party_representative
  RENAME COLUMN post_code TO postcode;

ALTER TABLE notice_of_rent_increase
  RENAME COLUMN notice_not_legally_valid_reason TO notice_not_legally_valid_details;

ALTER TABLE tenancy_details
  RENAME COLUMN tenancy_include_facilities TO other_facilities_available;
