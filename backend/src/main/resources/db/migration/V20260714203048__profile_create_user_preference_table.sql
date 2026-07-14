CREATE TABLE sys_user_preference (
    id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL, dashboard_layout JSON NULL, notify_preferences JSON NULL,
    theme VARCHAR(32) NULL, version INT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_user_preference_user (user_id)
);
