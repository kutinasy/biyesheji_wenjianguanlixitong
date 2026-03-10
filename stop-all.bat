@echo off
setlocal
chcp 65001 >nul

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "SCRIPT=%ROOT%\deploy\windows\scripts\stop-all.ps1"

if not exist "%SCRIPT%" (
  echo [ERROR] Script not found: %SCRIPT%
  pause
  exit /b 1
)

echo [INFO] Stopping backend/frontend...
powershell -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%" -Ports "8080,5173"
if errorlevel 1 (
  echo [WARN] Stop command returned non-zero. Check process list manually.
  pause
  exit /b 1
)

echo [OK] Stop finished.
pause
