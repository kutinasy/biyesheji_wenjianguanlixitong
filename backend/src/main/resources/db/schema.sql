CREATE DATABASE IF NOT EXISTS tenghui_dms CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE tenghui_dms;

SET NAMES utf8mb4;

DROP TABLE IF EXISTS ops_backup_record;
DROP TABLE IF EXISTS log_login;
DROP TABLE IF EXISTS log_download;
DROP TABLE IF EXISTS log_operation;
DROP TABLE IF EXISTS doc_feedback;
DROP TABLE IF EXISTS doc_collab_request;
DROP TABLE IF EXISTS doc_approval_task;
DROP TABLE IF EXISTS doc_file_access;
DROP TABLE IF EXISTS doc_share_request;
DROP TABLE IF EXISTS doc_file_tag;
DROP TABLE IF EXISTS doc_tag;
DROP TABLE IF EXISTS doc_file_version;
DROP TABLE IF EXISTS doc_file;
DROP TABLE IF EXISTS doc_category;
DROP TABLE IF EXISTS biz_project;
DROP TABLE IF EXISTS org_department;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    email VARCHAR(128),
    phone VARCHAR(32),
    department_id BIGINT,
    account_status VARCHAR(32) NOT NULL DEFAULT 'ENABLED',
    last_login_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_department (department_id),
    INDEX idx_user_status (account_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(64) NOT NULL UNIQUE,
    role_name VARCHAR(128) NOT NULL,
    description VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    permission_code VARCHAR(128) NOT NULL UNIQUE,
    permission_name VARCHAR(128) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_role (user_id, role_id),
    INDEX idx_ur_user (user_id),
    INDEX idx_ur_role (role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_role_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_role_permission (role_id, permission_id),
    INDEX idx_rp_role (role_id),
    INDEX idx_rp_permission (permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role(id),
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE org_department (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    department_code VARCHAR(64) NOT NULL UNIQUE,
    department_name VARCHAR(128) NOT NULL,
    leader_user_id BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_project (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_code VARCHAR(64) NOT NULL,
    project_name VARCHAR(128) NOT NULL,
    department_id BIGINT NOT NULL,
    project_leader_user_id BIGINT,
    project_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    start_date DATE,
    end_date DATE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_project_code (project_code),
    INDEX idx_project_department (department_id),
    CONSTRAINT fk_project_dept FOREIGN KEY (department_id) REFERENCES org_department(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    parent_id BIGINT,
    category_name VARCHAR(128) NOT NULL,
    sort_no INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_category_name (parent_id, category_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_file (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_name VARCHAR(255) NOT NULL,
    file_ext VARCHAR(32) NOT NULL,
    mime_type VARCHAR(128) NOT NULL,
    file_size BIGINT NOT NULL,
    storage_path VARCHAR(512) NOT NULL,
    storage_name VARCHAR(255) NOT NULL,
    file_hash VARCHAR(64),
    tags VARCHAR(512),
    project_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    upload_user_id BIGINT NOT NULL,
    file_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    lock_flag TINYINT NOT NULL DEFAULT 0,
    top_flag TINYINT NOT NULL DEFAULT 0,
    mark_flag TINYINT NOT NULL DEFAULT 0,
    secret_level VARCHAR(32) NOT NULL DEFAULT 'NORMAL',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_doc_file_query (project_id, category_id, file_status, created_at),
    INDEX idx_doc_file_name (file_name),
    INDEX idx_doc_file_uploader (upload_user_id),
    INDEX idx_doc_file_project (project_id),
    INDEX idx_doc_file_category (category_id),
    CONSTRAINT fk_file_project FOREIGN KEY (project_id) REFERENCES biz_project(id),
    CONSTRAINT fk_file_category FOREIGN KEY (category_id) REFERENCES doc_category(id),
    CONSTRAINT fk_file_uploader FOREIGN KEY (upload_user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_file_version (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_id BIGINT NOT NULL,
    version_no INT NOT NULL,
    storage_path VARCHAR(512) NOT NULL,
    storage_name VARCHAR(255) NOT NULL,
    file_size BIGINT NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_file_version (file_id, version_no),
    INDEX idx_file_version_time (file_id, created_at),
    CONSTRAINT fk_file_version_file FOREIGN KEY (file_id) REFERENCES doc_file(id),
    CONSTRAINT fk_file_version_creator FOREIGN KEY (created_by) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tag_name VARCHAR(64) NOT NULL UNIQUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_file_tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    UNIQUE KEY uk_file_tag (file_id, tag_id),
    CONSTRAINT fk_file_tag_file FOREIGN KEY (file_id) REFERENCES doc_file(id),
    CONSTRAINT fk_file_tag_tag FOREIGN KEY (tag_id) REFERENCES doc_tag(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_share_request (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_id BIGINT NOT NULL,
    applicant_user_id BIGINT NOT NULL,
    reviewer_user_id BIGINT NOT NULL,
    reason VARCHAR(512),
    share_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    reviewed_at DATETIME,
    reviewed_comment VARCHAR(512),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_share_reviewer (reviewer_user_id, share_status),
    INDEX idx_share_applicant (applicant_user_id, created_at),
    CONSTRAINT fk_share_file FOREIGN KEY (file_id) REFERENCES doc_file(id),
    CONSTRAINT fk_share_applicant FOREIGN KEY (applicant_user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_share_reviewer FOREIGN KEY (reviewer_user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_file_access (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    grant_type VARCHAR(32) NOT NULL DEFAULT 'SHARE',
    grant_source_id BIGINT,
    granted_by BIGINT,
    granted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_flag TINYINT NOT NULL DEFAULT 0,
    revoked_at DATETIME,
    UNIQUE KEY uk_file_access_grant (file_id, user_id, grant_type, grant_source_id),
    INDEX idx_file_access_user (user_id, revoked_flag, granted_at),
    INDEX idx_file_access_file (file_id, revoked_flag),
    CONSTRAINT fk_file_access_file FOREIGN KEY (file_id) REFERENCES doc_file(id),
    CONSTRAINT fk_file_access_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_file_access_granter FOREIGN KEY (granted_by) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_approval_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    approval_type VARCHAR(64) NOT NULL,
    biz_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    assignee_user_id BIGINT NOT NULL,
    requester_user_id BIGINT NOT NULL,
    approval_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    reviewed_at DATETIME,
    reviewed_comment VARCHAR(512),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_approval_status (approval_status, created_at),
    INDEX idx_assignee_status (assignee_user_id, approval_status),
    INDEX idx_biz (approval_type, biz_id),
    CONSTRAINT fk_approval_assignee FOREIGN KEY (assignee_user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_approval_requester FOREIGN KEY (requester_user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_collab_request (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    requester_user_id BIGINT NOT NULL,
    target_user_id BIGINT NOT NULL,
    request_type VARCHAR(64) NOT NULL,
    content VARCHAR(1024) NOT NULL,
    process_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_collab_project FOREIGN KEY (project_id) REFERENCES biz_project(id),
    CONSTRAINT fk_collab_requester FOREIGN KEY (requester_user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_collab_target FOREIGN KEY (target_user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE doc_feedback (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    file_id BIGINT,
    submitter_user_id BIGINT NOT NULL,
    feedback_content VARCHAR(1024) NOT NULL,
    process_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_project FOREIGN KEY (project_id) REFERENCES biz_project(id),
    CONSTRAINT fk_feedback_file FOREIGN KEY (file_id) REFERENCES doc_file(id),
    CONSTRAINT fk_feedback_submitter FOREIGN KEY (submitter_user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE log_operation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    username VARCHAR(64),
    request_method VARCHAR(16) NOT NULL,
    request_path VARCHAR(255) NOT NULL,
    request_ip VARCHAR(64),
    status_code INT,
    success_flag TINYINT NOT NULL,
    duration_ms BIGINT,
    trace_id VARCHAR(64),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_operation_time (created_at),
    INDEX idx_operation_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE log_download (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    username VARCHAR(64) NOT NULL,
    request_ip VARCHAR(64),
    user_agent VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_download_user_time (user_id, created_at),
    INDEX idx_download_file_time (file_id, created_at),
    CONSTRAINT fk_download_file FOREIGN KEY (file_id) REFERENCES doc_file(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE log_login (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    success_flag TINYINT NOT NULL,
    request_ip VARCHAR(64),
    user_agent VARCHAR(255),
    message VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_login_time (created_at),
    INDEX idx_login_user (username, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ops_backup_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    backup_name VARCHAR(255) NOT NULL,
    backup_path VARCHAR(512) NOT NULL,
    include_storage_flag TINYINT NOT NULL DEFAULT 1,
    include_db_flag TINYINT NOT NULL DEFAULT 1,
    backup_status VARCHAR(32) NOT NULL,
    remark VARCHAR(512),
    created_by BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
