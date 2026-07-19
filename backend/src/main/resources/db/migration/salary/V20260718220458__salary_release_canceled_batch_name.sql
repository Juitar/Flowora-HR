ALTER TABLE sal_salary_batch
    DROP INDEX uk_salary_month_batch,
    ADD COLUMN active_batch_name VARCHAR(100)
        GENERATED ALWAYS AS (
            CASE WHEN status = 'CANCELED' THEN NULL ELSE batch_name END
        ) STORED
        COMMENT '仅用于约束同月未撤销批次名称唯一；撤销批次为 NULL 并释放名称',
    ADD UNIQUE KEY uk_sal_active_month_batch_name (salary_month, active_batch_name);
