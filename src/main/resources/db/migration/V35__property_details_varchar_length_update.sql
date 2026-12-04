ALTER TABLE case_property_details
  ALTER COLUMN floorplan_manual_details TYPE VARCHAR(500),
  ALTER COLUMN property_indoor_features TYPE VARCHAR(500),
  ALTER COLUMN share_property_with_landlord_details TYPE VARCHAR(500);

ALTER TABLE tenancy_details
  ALTER COLUMN other_facilities_details TYPE VARCHAR(500),
  ALTER COLUMN furniture_provided_in_tenancy_details TYPE VARCHAR(500),
  ALTER COLUMN additional_services_provided_in_tenancy_details TYPE VARCHAR(500),
  ALTER COLUMN landlord_repairs_details TYPE VARCHAR(500),
  ALTER COLUMN tenant_repairs_details TYPE VARCHAR(500),
  ALTER COLUMN tenants_property_repairs_details TYPE VARCHAR(500);
