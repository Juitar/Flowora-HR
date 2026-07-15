CREATE TABLE IF NOT EXISTS department (
    id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    code VARCHAR(8) NOT NULL,
    parent_id BIGINT DEFAULT NULL,
    dept_path VARCHAR(256) DEFAULT NULL,
    level TINYINT NOT NULL DEFAULT 1,
    manager_id BIGINT DEFAULT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    description VARCHAR(256) DEFAULT NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NOT NULL,
    updater_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_department_code (code),
    KEY idx_department_parent_id (parent_id),
    KEY idx_department_dept_path (dept_path),
    KEY idx_department_level (level),
    KEY idx_department_is_deleted (is_deleted),
    CONSTRAINT ck_department_level CHECK (level BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

CREATE TABLE IF NOT EXISTS organization_node (
    id BIGINT NOT NULL,
    node_type VARCHAR(20) NOT NULL,
    business_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version INT NOT NULL DEFAULT 0,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NOT NULL,
    updater_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_org_node_business (node_type, business_id),
    KEY idx_org_node_status (node_type, status, is_deleted),
    CONSTRAINT ck_org_node_type CHECK (node_type IN ('DEPARTMENT', 'EMPLOYEE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一组织节点表';

CREATE TABLE IF NOT EXISTS organization_node_relation (
    id BIGINT NOT NULL,
    parent_node_id BIGINT DEFAULT NULL,
    child_node_id BIGINT NOT NULL,
    relation_type VARCHAR(20) NOT NULL DEFAULT 'PRIMARY',
    sort_order INT NOT NULL DEFAULT 0,
    node_level TINYINT NOT NULL,
    department_level TINYINT DEFAULT NULL,
    node_path VARCHAR(1024) NOT NULL,
    effective_start_time DATETIME NOT NULL,
    effective_end_time DATETIME DEFAULT NULL,
    current_flag TINYINT NOT NULL DEFAULT 1,
    current_child_key BIGINT GENERATED ALWAYS AS (CASE WHEN current_flag = 1 THEN child_node_id ELSE NULL END) STORED,
    version INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NOT NULL,
    updater_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_org_relation_current_child (current_child_key, relation_type),
    KEY idx_org_relation_parent_current_sort (parent_node_id, current_flag, sort_order, id),
    KEY idx_org_relation_child_effective (child_node_id, effective_start_time, effective_end_time),
    KEY idx_org_relation_node_path (node_path(255)),
    CONSTRAINT fk_org_relation_parent FOREIGN KEY (parent_node_id) REFERENCES organization_node (id),
    CONSTRAINT fk_org_relation_child FOREIGN KEY (child_node_id) REFERENCES organization_node (id),
    CONSTRAINT ck_org_relation_time CHECK (effective_end_time IS NULL OR effective_end_time >= effective_start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织节点当前及历史关系表';

CREATE TABLE IF NOT EXISTS organization_revision (
    id BIGINT NOT NULL,
    revision BIGINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NOT NULL,
    updater_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_org_revision_singleton CHECK (id = 1),
    CONSTRAINT ck_org_revision_positive CHECK (revision >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织架构全局版本';

CREATE TABLE IF NOT EXISTS position (
    id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    sequence VARCHAR(8) NOT NULL,
    department_id BIGINT DEFAULT NULL,
    parent_position_id BIGINT DEFAULT NULL,
    level_range VARCHAR(32) NOT NULL,
    default_probation INT NOT NULL DEFAULT 3,
    description VARCHAR(256) DEFAULT NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NOT NULL,
    updater_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_position_sequence (sequence),
    KEY idx_position_department_id (department_id),
    KEY idx_position_parent_position_id (parent_position_id),
    KEY idx_position_is_deleted (is_deleted),
    CONSTRAINT ck_position_sequence CHECK (sequence IN ('M', 'P', 'S')),
    CONSTRAINT ck_position_probation CHECK (default_probation >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='职位表';

CREATE TABLE IF NOT EXISTS organization_event_outbox (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    organization_version VARCHAR(32) NOT NULL,
    payload JSON NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    next_retry_time DATETIME DEFAULT NULL,
    published_time DATETIME DEFAULT NULL,
    last_error VARCHAR(512) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NOT NULL,
    updater_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_org_outbox_event_id (event_id),
    KEY idx_org_outbox_dispatch (status, next_retry_time, create_time),
    CONSTRAINT ck_org_outbox_status CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织架构事件Outbox';

INSERT IGNORE INTO organization_revision (id, revision, creator_id, updater_id)
VALUES (1, 1, 0, 0);
