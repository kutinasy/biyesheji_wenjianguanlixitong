# API 概览

## 认证
- `GET /api/v1/auth/login-roles`
- `POST /api/v1/auth/login`（请求体必须包含 `username`、`password`、`selectedRole`）
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `GET /api/v1/auth/me`

## 文件
- `POST /api/v1/files/upload`
- `POST /api/v1/files/batch-upload`
- `GET /api/v1/files/search`
- `GET /api/v1/files/{id}`
- `GET /api/v1/files/{id}/versions`
- `POST /api/v1/files/{id}/versions`
- `GET /api/v1/files/{id}/preview`
- `GET /api/v1/files/{id}/download`

## 审批与共享
- `GET /api/v1/approvals/tasks`
- `POST /api/v1/approvals/{id}/approve`
- `POST /api/v1/approvals/{id}/reject`
- `POST /api/v1/shares/apply`
- `GET /api/v1/shares`
- `POST /api/v1/shares/{id}/review`

## 协同与反馈
- `GET/POST /api/v1/collabs`
- `GET/POST /api/v1/feedbacks`

## 报表与审计
- `GET /api/v1/reports/department`
- `GET /api/v1/reports/project`
- `GET /api/v1/reports/security`
- `GET /api/v1/reports/progress`
- `GET /api/v1/audits/operations`
- `GET /api/v1/audits/downloads`（支持 `mine=true/false`，非审计管理员仅可查本人日志）
- `GET /api/v1/audits/logins`

## 运维
- `POST /api/v1/ops/backup/create`
- `POST /api/v1/ops/backup/restore`
- `GET /api/v1/ops/backup/records`
- `GET /api/v1/ops/storage/usage`
