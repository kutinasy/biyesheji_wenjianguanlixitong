USE tenghui_dms;

SET NAMES utf8mb4;

INSERT INTO sys_role (role_code, role_name, description) VALUES
('SYS_ADMIN', '系统管理员', '系统管理员'),
('DEPT_LEADER', '部门领导', '部门领导'),
('PROJECT_LEADER', '项目领导', '项目领导'),
('DESIGNER', '设计人员', '设计人员'),
('PROJECT_LIAISON', '项目对接人', '项目对接人');

INSERT INTO sys_permission (permission_code, permission_name) VALUES
('auth:refresh', '刷新令牌'),
('file:upload', '上传资料'),
('file:batch_upload', '批量上传资料'),
('file:search', '检索资料'),
('file:preview', '预览资料'),
('file:download', '下载资料'),
('file:version:view', '查看版本'),
('file:version:update', '更新版本'),
('file:lock', '锁定资料'),
('file:mark', '置顶/标记资料'),
('approval:view', '查看审批任务'),
('approval:review', '审批任务'),
('share:apply', '发起共享申请'),
('share:review', '审批共享申请'),
('collab:create', '发起协同请求'),
('collab:view', '查看协同请求'),
('feedback:create', '提交反馈'),
('feedback:view', '查看反馈'),
('report:department', '部门报表'),
('report:project', '项目报表'),
('report:security', '安全审计报表'),
('admin:user:manage', '用户管理'),
('admin:role:manage', '角色管理'),
('admin:dict:manage', '基础字典管理'),
('admin:backup:execute', '执行备份恢复'),
('audit:operation:view', '查看操作日志'),
('audit:download:view', '查看下载日志'),
('audit:login:view', '查看登录日志');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p
WHERE r.role_code = 'SYS_ADMIN';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
'file:search','file:preview','file:download','approval:view','approval:review',
'file:mark','share:review','collab:create','collab:view','report:department'
)
WHERE r.role_code = 'DEPT_LEADER';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
'file:search','file:preview','file:download','file:lock','approval:view','approval:review',
'collab:create','collab:view','report:project'
)
WHERE r.role_code = 'PROJECT_LEADER';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
'file:upload','file:batch_upload','file:search','file:preview','file:download',
'file:version:view','file:version:update','share:apply','collab:view'
)
WHERE r.role_code = 'DESIGNER';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
'file:search','file:preview','file:download','feedback:create','feedback:view','collab:create','collab:view'
)
WHERE r.role_code = 'PROJECT_LIAISON';

DROP TEMPORARY TABLE IF EXISTS tmp_nums;
CREATE TEMPORARY TABLE tmp_nums (
    n INT PRIMARY KEY
);

INSERT INTO tmp_nums (n)
SELECT val
FROM (
    SELECT (a.d + b.d * 10 + c.d * 100 + 1) AS val
    FROM (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) a
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) b
    CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) c
) t
WHERE val BETWEEN 1 AND 1000;

INSERT INTO org_department (department_code, department_name)
SELECT CONCAT('DEPT', LPAD(n, 2, '0')), CONCAT('部门', n)
FROM tmp_nums WHERE n <= 10;

INSERT INTO biz_project (project_code, project_name, department_id, project_status, start_date)
SELECT CONCAT('PRJ', LPAD(n, 3, '0')), CONCAT('项目', n), n, 'ACTIVE', DATE('2026-01-01') + INTERVAL n DAY
FROM tmp_nums WHERE n <= 10;

INSERT INTO doc_category (parent_id, category_name, sort_no) VALUES
(NULL, '设计图纸', 1),
(NULL, '合同文档', 2),
(NULL, '交付资料', 3),
(NULL, '客户反馈', 4),
(1, '初稿图纸', 11),
(1, '终稿图纸', 12),
(2, '商务合同', 21),
(2, '补充协议', 22),
(3, '节点交付', 31),
(3, '最终交付', 32);

INSERT INTO sys_user (username, password_hash, display_name, email, phone, department_id, account_status)
SELECT
    CASE
        WHEN n BETWEEN 1 AND 5 THEN CONCAT('admin', LPAD(n,2,'0'))
        WHEN n BETWEEN 6 AND 10 THEN CONCAT('dept', LPAD(n-5,2,'0'))
        WHEN n BETWEEN 11 AND 15 THEN CONCAT('leader', LPAD(n-10,2,'0'))
        WHEN n BETWEEN 16 AND 20 THEN CONCAT('designer', LPAD(n-15,2,'0'))
        ELSE CONCAT('liaison', LPAD(n-20,2,'0'))
    END,
    '123456',
    CONCAT('演示用户', n),
    CONCAT('user', n, '@demo.local'),
    CONCAT('1380000', LPAD(n, 4, '0')),
    ((n - 1) % 10) + 1,
    'ENABLED'
FROM tmp_nums WHERE n <= 25;

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
JOIN sys_role r ON (
    (u.username LIKE 'admin%' AND r.role_code = 'SYS_ADMIN') OR
    (u.username LIKE 'dept%' AND r.role_code = 'DEPT_LEADER') OR
    (u.username LIKE 'leader%' AND r.role_code = 'PROJECT_LEADER') OR
    (u.username LIKE 'designer%' AND r.role_code = 'DESIGNER') OR
    (u.username LIKE 'liaison%' AND r.role_code = 'PROJECT_LIAISON')
);

UPDATE org_department d
JOIN sys_user u ON u.department_id = d.id AND u.username LIKE 'dept%'
SET d.leader_user_id = u.id;

UPDATE biz_project p
JOIN sys_user u ON u.username LIKE 'leader%' AND u.department_id = p.department_id
SET p.project_leader_user_id = u.id;

INSERT INTO doc_tag (tag_name) VALUES ('重点'), ('共享'), ('保密'), ('客户确认'), ('设计稿'), ('归档');

INSERT INTO doc_file (
    file_name, file_ext, mime_type, file_size, storage_path, storage_name, file_hash, tags,
    project_id, category_id, upload_user_id, file_status, lock_flag, top_flag, mark_flag, secret_level, created_at
)
SELECT
    CONCAT('design_file_', LPAD(n, 4, '0'), '.pdf'),
    'pdf',
    'application/pdf',
    102400 + n,
    CONCAT('/', YEAR(NOW()), '/', LPAD(MONTH(NOW()),2,'0'), '/', ((n - 1) % 10) + 1, '/', n, '/'),
    CONCAT('hash_', LPAD(n, 8, '0'), '.pdf'),
    SHA2(CONCAT('seed-file-', n), 256),
    CASE WHEN n % 5 = 0 THEN '重点,保密' ELSE '设计稿,共享' END,
    ((n - 1) % 10) + 1,
    ((n - 1) % 10) + 1,
    16 + ((n - 1) % 5),
    CASE WHEN n % 20 = 0 THEN 'LOCKED' ELSE 'ACTIVE' END,
    CASE WHEN n % 20 = 0 THEN 1 ELSE 0 END,
    CASE WHEN n % 15 = 0 THEN 1 ELSE 0 END,
    CASE WHEN n % 18 = 0 THEN 1 ELSE 0 END,
    CASE WHEN n % 8 = 0 THEN 'SECRET' ELSE 'NORMAL' END,
    NOW() - INTERVAL (500 - n) MINUTE
FROM tmp_nums WHERE n <= 500;

INSERT INTO doc_file_version (
    file_id, version_no, storage_path, storage_name, file_size, original_file_name, created_by, created_at
)
SELECT
    CASE WHEN n <= 500 THEN n ELSE n - 500 END,
    CASE WHEN n <= 500 THEN 1 ELSE 2 END,
    CONCAT('/', YEAR(NOW()), '/', LPAD(MONTH(NOW()),2,'0'), '/', ((n - 1) % 10) + 1, '/', CASE WHEN n <= 500 THEN n ELSE n - 500 END, '/'),
    CONCAT('v', CASE WHEN n <= 500 THEN 1 ELSE 2 END, '_hash_', LPAD(n, 8, '0'), '.pdf'),
    102400 + n,
    CONCAT('design_file_', LPAD(CASE WHEN n <= 500 THEN n ELSE n - 500 END, 4, '0'), '.pdf'),
    16 + ((n - 1) % 5),
    NOW() - INTERVAL (1000 - n) MINUTE
FROM tmp_nums WHERE n <= 1000;

INSERT INTO doc_share_request (file_id, applicant_user_id, reviewer_user_id, reason, share_status, reviewed_at, reviewed_comment, created_at)
SELECT
    ((n - 1) % 500) + 1,
    16 + ((n - 1) % 5),
    6 + ((n - 1) % 5),
    CONCAT('共享申请-', n),
    CASE WHEN n % 3 = 0 THEN 'APPROVED' WHEN n % 4 = 0 THEN 'REJECTED' ELSE 'PENDING' END,
    CASE WHEN n % 3 = 0 OR n % 4 = 0 THEN NOW() - INTERVAL n MINUTE ELSE NULL END,
    CASE WHEN n % 3 = 0 THEN '同意共享' WHEN n % 4 = 0 THEN '驳回申请' ELSE NULL END,
    NOW() - INTERVAL (200 - n) MINUTE
FROM tmp_nums WHERE n <= 150;

INSERT INTO doc_file_access (file_id, user_id, grant_type, grant_source_id, granted_by, granted_at, revoked_flag)
SELECT
    s.file_id,
    s.applicant_user_id,
    'SHARE',
    s.id,
    s.reviewer_user_id,
    COALESCE(s.reviewed_at, s.created_at),
    0
FROM doc_share_request s
WHERE s.share_status = 'APPROVED';

INSERT INTO doc_approval_task (approval_type, biz_id, title, assignee_user_id, requester_user_id, approval_status, reviewed_at, reviewed_comment, created_at)
SELECT
    CASE WHEN n % 2 = 0 THEN 'FILE_UPDATE' ELSE 'FILE_DELETE' END,
    ((n - 1) % 500) + 1,
    CONCAT('审批任务-', n),
    11 + ((n - 1) % 5),
    16 + ((n - 1) % 5),
    CASE WHEN n % 3 = 0 THEN 'APPROVED' WHEN n % 4 = 0 THEN 'REJECTED' ELSE 'PENDING' END,
    CASE WHEN n % 3 = 0 OR n % 4 = 0 THEN NOW() - INTERVAL n MINUTE ELSE NULL END,
    CASE WHEN n % 3 = 0 THEN '审批通过' WHEN n % 4 = 0 THEN '审批拒绝' ELSE NULL END,
    NOW() - INTERVAL (180 - n) MINUTE
FROM tmp_nums WHERE n <= 150;

INSERT INTO doc_collab_request (project_id, requester_user_id, target_user_id, request_type, content, process_status, created_at)
SELECT
    ((n - 1) % 10) + 1,
    6 + ((n - 1) % 5),
    16 + ((n - 1) % 5),
    CASE WHEN n % 2 = 0 THEN 'SUPPLEMENT' ELSE 'CLARIFICATION' END,
    CONCAT('协同请求内容-', n),
    CASE WHEN n % 3 = 0 THEN 'DONE' WHEN n % 5 = 0 THEN 'REJECTED' ELSE 'PENDING' END,
    NOW() - INTERVAL (120 - n) MINUTE
FROM tmp_nums WHERE n <= 80;

INSERT INTO doc_feedback (project_id, file_id, submitter_user_id, feedback_content, process_status, created_at)
SELECT
    ((n - 1) % 10) + 1,
    ((n - 1) % 500) + 1,
    21 + ((n - 1) % 5),
    CONCAT('客户反馈-', n),
    CASE WHEN n % 2 = 0 THEN 'DONE' ELSE 'PENDING' END,
    NOW() - INTERVAL (90 - n) MINUTE
FROM tmp_nums WHERE n <= 60;

INSERT INTO log_login (username, success_flag, request_ip, user_agent, message, created_at)
SELECT username, 1, '127.0.0.1', 'seed-script', 'seed login success', NOW() - INTERVAL id MINUTE
FROM sys_user;

DROP TEMPORARY TABLE IF EXISTS tmp_nums;
