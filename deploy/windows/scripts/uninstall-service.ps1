param(
    [string]$ServiceExePath = "D:\deploy\service\tenghui-dms-backend.exe"
)

& $ServiceExePath stop
& $ServiceExePath uninstall
Write-Output "Service uninstalled."
