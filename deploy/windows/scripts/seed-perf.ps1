param(
    [string]$MySqlExe = "mysql",
    [string]$Host = "127.0.0.1",
    [int]$Port = 3306,
    [string]$User = "root",
    [Parameter(Mandatory = $true)]
    [string]$Password
)

$seed = "D:\毕设\backend\src\main\resources\db\seed_perf_10k.sql"

if (!(Test-Path $seed)) {
    Write-Error "seed_perf_10k.sql 不存在"
    exit 1
}

$env:MYSQL_PWD = $Password
& $MySqlExe -h $Host -P $Port -u $User < $seed
if ($LASTEXITCODE -ne 0) {
    Write-Error "执行 seed_perf_10k.sql 失败"
    exit 1
}

Write-Output "Performance seed applied."
