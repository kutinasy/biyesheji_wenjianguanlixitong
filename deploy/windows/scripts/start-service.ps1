param(
    [string]$ServiceExePath = "D:\deploy\service\tenghui-dms-backend.exe"
)

& $ServiceExePath start
Write-Output "Service started."
