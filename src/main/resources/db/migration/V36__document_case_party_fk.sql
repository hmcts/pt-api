ALTER TABLE document
  ADD COLUMN case_party_id BIGINT REFERENCES case_party (id);
