$base='http://127.0.0.1:8080/api/v1'
function Login($u,$p){
  $roleCode = switch ($u) {
    'admin01' { 'SYS_ADMIN' }
    'dept01' { 'DEPT_LEADER' }
    'leader01' { 'PROJECT_LEADER' }
    'designer01' { 'DESIGNER' }
    'liaison01' { 'PROJECT_LIAISON' }
    default { throw "未配置账号角色映射: $u" }
  }
  $body=@{username=$u;password=$p;selectedRole=$roleCode} | ConvertTo-Json
  (Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body $body).data
}

$leader = Login 'leader01' '123456'
$tasks = Invoke-RestMethod -Uri "$base/approvals/tasks?pageNo=1&pageSize=200" -Method Get -Headers @{Authorization="Bearer $($leader.accessToken)"}
$pending = $tasks.data.records | Where-Object { $_.approvalStatus -eq 'PENDING' } | Select-Object -First 1
if($null -eq $pending){
  Write-Output 'NO_PENDING_TASK'
  exit 0
}
$id = $pending.id
$headers = @{ Authorization = "Bearer $($leader.accessToken)"; 'Content-Type'='application/json' }
$body = @{ comment='concurrency-burst' } | ConvertTo-Json

$jobs = @()
for($i=1; $i -le 10; $i++){
  $jobs += Start-Job -ScriptBlock {
    param($idx,$u,$h,$b)
    try {
      $r = Invoke-RestMethod -Uri $u -Method Post -Headers $h -Body $b
      "JOB$($idx):200:$($r.data.approvalStatus)"
    } catch {
      if($_.Exception.Response){
        "JOB$($idx):$([int]$_.Exception.Response.StatusCode)"
      } else { "JOB$($idx):ERR" }
    }
  } -ArgumentList $i,"$base/approvals/$id/approve",$headers,$body
}
Wait-Job -Job $jobs | Out-Null
Receive-Job -Job $jobs
Remove-Job -Job $jobs
