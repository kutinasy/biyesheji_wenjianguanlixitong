@echo off
setlocal
chcp 65001 >nul

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "SCRIPT=%ROOT%\deploy\windows\scripts\start-all.ps1"

if not exist "%SCRIPT%" (
  echo [ERROR] Script not found: %SCRIPT%
  pause
  exit /b 1
)

echo [INFO] Project root: %ROOT%
echo [INFO] Starting backend/frontend...

powershell -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%" -ProjectRoot "%ROOT%" -DbPassword "NinZHiYi1599"
if errorlevel 1 (
  echo [ERROR] Startup failed. Please check logs in %ROOT%\deploy\windows\logs
  pause
  exit /b 1
)

echo.
echo [OK] Startup finished.
echo [URL] Frontend: http://127.0.0.1:5173
echo [URL] Backend:  http://127.0.0.1:8080/api/v1
pause

