CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(64),
    email VARCHAR(128),
    phone VARCHAR(32),
    avatar_url VARCHAR(512),
    role VARCHAR(32) NOT NULL DEFAULT 'USER',
    status TINYINT NOT NULL DEFAULT 1,
    total_quota BIGINT NOT NULL DEFAULT 5368709120,
    used_quota BIGINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS storage_file (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_md5 CHAR(32) NOT NULL,
    file_size BIGINT NOT NULL,
    file_type VARCHAR(64),
    mime_type VARCHAR(128),
    bucket_name VARCHAR(128) NOT NULL,
    object_name VARCHAR(512) NOT NULL,
    ref_count INT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_file_md5_size (file_md5, file_size)
);

CREATE TABLE IF NOT EXISTS user_file (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL DEFAULT 0,
    storage_file_id BIGINT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_ext VARCHAR(32),
    file_size BIGINT NOT NULL DEFAULT 0,
    file_category VARCHAR(32),
    is_folder TINYINT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    deleted_time DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_user_parent (user_id, parent_id),
    INDEX idx_user_name (user_id, file_name),
    INDEX idx_storage_file (storage_file_id)
);

CREATE TABLE IF NOT EXISTS upload_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    upload_id VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL DEFAULT 0,
    file_name VARCHAR(255) NOT NULL,
    file_md5 CHAR(32) NOT NULL,
    file_size BIGINT NOT NULL,
    chunk_size BIGINT NOT NULL,
    total_chunks INT NOT NULL,
    uploaded_chunks INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'UPLOADING',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expire_time DATETIME NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_user_upload (user_id, upload_id)
);

CREATE TABLE IF NOT EXISTS file_share (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    file_id BIGINT NOT NULL,
    share_code VARCHAR(64) NOT NULL UNIQUE,
    extract_code VARCHAR(16) NOT NULL,
    expire_time DATETIME NULL,
    status TINYINT NOT NULL DEFAULT 1,
    view_count INT NOT NULL DEFAULT 0,
    save_count INT NOT NULL DEFAULT 0,
    download_count INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_user_share (user_id),
    INDEX idx_share_code (share_code)
);

CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    username VARCHAR(64),
    module VARCHAR(64),
    operation VARCHAR(128),
    request_uri VARCHAR(255),
    request_method VARCHAR(16),
    ip VARCHAR(64),
    user_agent VARCHAR(512),
    status TINYINT NOT NULL DEFAULT 1,
    error_message TEXT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    INDEX idx_user_time (user_id, create_time)
);
