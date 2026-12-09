ALTER TABLE notice_of_rent_change
  RENAME TO notice_of_rent_increase;

ALTER TABLE notice_of_rent_increase ADD COLUMN pt_case_id BIGINT,
  ADD CONSTRAINT notice_of_rent_increase_pt_case_id_fkey FOREIGN KEY (pt_case_id) REFERENCES pt_case (id);

ALTER TABLE public.notice_of_rent_increase
  RENAME CONSTRAINT notice_of_rent_change_pkey
  TO notice_of_rent_increase_pkey;

ALTER TABLE public.notice_of_rent_increase
  RENAME CONSTRAINT notice_of_rent_change_case_property_id_fkey
  TO notice_of_rent_increase_case_property_details_id_fkey;

