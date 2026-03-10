param(
    [string]$MySqlExe = "mysql",
    [Alias("Host")]
    [string]$DbHost = "127.0.0.1",
    [int]$Port = 3306,
    [string]$User = "root",
    [Parameter(Mandatory = $true)]
    [string]$Password
)

$schema = "D:\毕设\backend\src\main\resources\db\schema.sql"
$seed = "D:\毕设\backend\src\main\resources\db\seed_demo.sql"

if (!(Test-Path $schema) -or !(Test-Path $seed)) {
    Write-Error "SQL 文件不存在"
    exit 1
}

$env:MYSQL_PWD = $Password

function Invoke-MySqlScript {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ScriptPath,
        [Parameter(Mandatory = $true)]
        [string]$ScriptName
    )

    $resolvedPath = (Resolve-Path -Path $ScriptPath).Path.Replace('\', '/')
    $sourceCommand = "source `"$resolvedPath`""
    & $MySqlExe "--host=$DbHost" "--port=$Port" "--user=$User" -e $sourceCommand
    if ($LASTEXITCODE -ne 0) {
        throw "执行 $ScriptName 失败"
    }
}

try {
    Invoke-MySqlScript -ScriptPath $schema -ScriptName "schema.sql"
    Invoke-MySqlScript -ScriptPath $seed -ScriptName "seed_demo.sql"
    Write-Output "Database initialized."
}
finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
