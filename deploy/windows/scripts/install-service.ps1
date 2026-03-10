param(
    [string]$ServiceExePath = "D:\deploy\service\tenghui-dms-backend.exe"
)

if (!(Test-Path $ServiceExePath)) {
    Write-Error "WinSW 可执行文件不存在: $ServiceExePath"
    exit 1
}

& $ServiceExePath install
& $ServiceExePath start
Write-Output "Service installed and started."
