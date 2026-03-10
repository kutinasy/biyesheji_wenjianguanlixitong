param(
    [string]$ServiceExePath = "D:\deploy\service\tenghui-dms-backend.exe"
)

& $ServiceExePath stop
Write-Output "Service stopped."
