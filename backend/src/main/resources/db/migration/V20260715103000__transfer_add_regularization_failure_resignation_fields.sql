ALTER TABLE transfer_regularization
    ADD COLUMN resignation_date DATE NULL AFTER new_base_salary,
    ADD COLUMN handover_person_id BIGINT NULL AFTER resignation_date,
    ADD COLUMN handover_note VARCHAR(512) NULL AFTER handover_person_id;
