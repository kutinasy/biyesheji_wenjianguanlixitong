$base='http://127.0.0.1:8080/api/v1'
$admin=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='admin01';password='123456';selectedRole='SYS_ADMIN'}|ConvertTo-Json)).data
$headers=@{Authorization="Bearer $($admin.accessToken)"}

function Burst($url,$n){
  $jobs=@()
  for($i=1; $i -le $n; $i++){
    $jobs += Start-Job -ScriptBlock {
      param($u,$h)
      $sw=[System.Diagnostics.Stopwatch]::StartNew()
      try {
        Invoke-RestMethod -Uri $u -Method Get -Headers $h | Out-Null
        $sw.Stop()
        [pscustomobject]@{status=200;ms=$sw.Elapsed.TotalMilliseconds}
      } catch {
        $sw.Stop()
        $st = if($_.Exception.Response){ [int]$_.Exception.Response.StatusCode } else { -1 }
        [pscustomobject]@{status=$st;ms=$sw.Elapsed.TotalMilliseconds}
      }
    } -ArgumentList $url,$headers
  }
  Wait-Job $jobs | Out-Null
  $r = Receive-Job $jobs
  Remove-Job $jobs
  return $r
}

$urls=@(
  "$base/reports/department",
  "$base/reports/project",
  "$base/reports/security"
)

foreach($u in $urls){
  $r = Burst $u 40
  $ok = ($r | Where-Object {$_.status -eq 200}).Count
  $avg = [Math]::Round((($r.ms | Measure-Object -Average).Average),2)
  $sorted = $r.ms | Sort-Object
  $idx=[Math]::Ceiling($sorted.Count*0.95)-1; if($idx -lt 0){$idx=0}
  $p95=[Math]::Round($sorted[$idx],2)
  Write-Output "$u ok=$ok/40 avg=${avg}ms p95=${p95}ms"
}
