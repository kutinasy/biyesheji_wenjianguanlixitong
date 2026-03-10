# Windows Server 部署步骤

1. 后端
- 将 `backend-0.0.1-SNAPSHOT.jar` 放到 `D:\deploy\backend\`
- 将 `backend\src\main\resources\application-prod.yml` 复制到同目录并按生产数据库修改

2. WinSW 服务
- 下载 WinSW 二进制并重命名为 `tenghui-dms-backend.exe`
- 将 `tenghui-dms-backend.exe` 与 `tenghui-dms-backend.xml` 放到 `D:\deploy\service\`
- 执行：
  - `powershell -ExecutionPolicy Bypass -File D:\deploy\scripts\install-service.ps1`

3. 前端
- 在 `frontend` 执行 `npm run build`
- 将 `frontend\dist` 拷贝到 `D:\deploy\frontend\dist`

4. Nginx
- 将 `deploy\windows\nginx\nginx.conf` 复制替换 Nginx 配置
- 重载 Nginx

5. 校验
- 访问 `http://<server-ip>/`
- 访问 `http://<server-ip>/api/v1/auth/login`
- 登录请求体需包含 `selectedRole`（如 `SYS_ADMIN`、`DEPT_LEADER`、`PROJECT_LEADER`、`DESIGNER`、`PROJECT_LIAISON`）
