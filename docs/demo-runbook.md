# 本机联调与答辩演示脚本

## 一、启动准备（5 分钟）
1. 初始化数据库（演示数据）
```powershell
powershell -ExecutionPolicy Bypass -File D:\毕设\deploy\windows\scripts\init-db.ps1 -MySqlExe "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -Password "<你的root密码>"
```
2. 灌入压测数据（1 万条文件元数据）
```powershell
powershell -ExecutionPolicy Bypass -File D:\毕设\deploy\windows\scripts\seed-perf.ps1 -MySqlExe "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -Password "<你的root密码>"
```
3. 启动后端
```powershell
cd D:\毕设\backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=dev,--spring.datasource.password=<你的root密码>,--spring.sql.init.mode=never"
```
4. 启动前端
```powershell
cd D:\毕设\frontend
npm run dev
```

## 二、演示账号
- 系统管理员：`admin01 / 123456`
- 部门领导：`dept01 / 123456`
- 项目领导：`leader01 / 123456`
- 设计人员：`designer01 / 123456`
- 项目对接人：`liaison01 / 123456`
- 登录接口 `POST /api/v1/auth/login` 需同时传入 `selectedRole`：
  - `admin01 -> SYS_ADMIN`
  - `dept01 -> DEPT_LEADER`
  - `leader01 -> PROJECT_LEADER`
  - `designer01 -> DESIGNER`
  - `liaison01 -> PROJECT_LIAISON`

## 三、答辩演示主线（建议 12-15 分钟）
1. 设计人员登录：上传文件 -> 更新版本 -> 发起共享申请。
2. 部门领导登录：审批共享申请 -> 查看部门统计报表。
3. 项目领导登录：处理审批任务 -> 查看项目报表 -> 查看进度管理看板。
4. 项目对接人登录：提交客户反馈 -> 发起协同请求。
5. 系统管理员登录：新增账号 -> 创建备份记录 -> 执行备份恢复 -> 查看审计日志。

## 四、异常场景演示
1. 用项目对接人访问 `/admin/users`，展示 403。
2. 登录输错密码，展示 401 和错误提示。
3. 上传超 200MB 或不在白名单的文件，展示 400。

## 五、现场快速验收（脚本）
```powershell
powershell -ExecutionPolicy Bypass -File D:\毕设\deploy\windows\scripts\e2e-smoke.ps1
```
预期输出包含：
- `SMOKE_OK`
- `forbidden_check_status=403`
