# 腾辉设计有限公司内部资料管理系统

## 目录
- `backend`：SpringBoot3 + MyBatis-Plus + MySQL8 + JWT/RBAC
- `frontend`：Vue3 + Vite + Element Plus + Pinia + Vue Router
- `deploy`：Windows Server（WinSW + Nginx）部署脚本
- `docs`：接口、测试、风险与演示文档

## 本机联调（Windows）
1. 初始化演示数据库（500 文件元数据 + 1000 版本 + 300 审批/共享）
```powershell
powershell -ExecutionPolicy Bypass -File D:\毕设\deploy\windows\scripts\init-db.ps1 -MySqlExe "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -Password "<你的root密码>"
```
2. 导入压测数据（补足到 10000 文件元数据）
```powershell
powershell -ExecutionPolicy Bypass -File D:\毕设\deploy\windows\scripts\seed-perf.ps1 -MySqlExe "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -Password "<你的root密码>"
```
3. 启动后端（禁用自动 SQL 初始化，避免覆盖已导入数据）
```powershell
cd D:\毕设\backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=dev,--spring.datasource.password=<你的root密码>,--spring.sql.init.mode=never"
```
4. 启动前端
```powershell
cd D:\毕设\frontend
npm install
npm run dev
```
5. 访问
- 前端：`http://127.0.0.1:5173`
- 后端 Swagger：`http://127.0.0.1:8080/swagger-ui.html`

## 一键冒烟
```powershell
powershell -ExecutionPolicy Bypass -File D:\毕设\deploy\windows\scripts\e2e-smoke.ps1
```
预期包含 `SMOKE_OK` 与 `forbidden_check_status=403`。

## 演示账号
- 系统管理员：`admin01 / 123456`
- 部门领导：`dept01 / 123456`
- 项目领导：`leader01 / 123456`
- 设计人员：`designer01 / 123456`
- 项目对接人：`liaison01 / 123456`
- 登录接口 `POST /api/v1/auth/login` 需传 `selectedRole`：
  - `admin01 -> SYS_ADMIN`
  - `dept01 -> DEPT_LEADER`
  - `leader01 -> PROJECT_LEADER`
  - `designer01 -> DESIGNER`
  - `liaison01 -> PROJECT_LIAISON`

详细答辩流程见：[docs/demo-runbook.md](/D:/毕设/docs/demo-runbook.md)

