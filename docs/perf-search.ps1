$base='http://127.0.0.1:8080/api/v1'
$admin=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='admin01';password='123456';selectedRole='SYS_ADMIN'}|ConvertTo-Json)).data
$headers=@{Authorization="Bearer $($admin.accessToken)"}

function Measure-Api($url,$count){
  $arr = New-Object System.Collections.Generic.List[double]
  for($i=1; $i -le $count; $i++){
    $sw=[System.Diagnostics.Stopwatch]::StartNew()
    try {
      Invoke-RestMethod -Uri $url -Method Get -Headers $headers | Out-Null
    } catch {
      # ignore for latency aggregation, still record
    }
    $sw.Stop()
    $arr.Add($sw.Elapsed.TotalMilliseconds)
  }
  $sorted=$arr | Sort-Object
  $idx=[Math]::Ceiling($sorted.Count*0.95)-1
  if($idx -lt 0){$idx=0}
  [pscustomobject]@{
    count=$sorted.Count
    avg=[Math]::Round((($sorted | Measure-Object -Average).Average),2)
    p95=[Math]::Round($sorted[$idx],2)
    max=[Math]::Round($sorted[-1],2)
  }
}

$r1 = Measure-Api "$base/files/search?pageNo=1&pageSize=20&fileName=perf_file" 120
$r2 = Measure-Api "$base/files/search?pageNo=1&pageSize=20" 120

"search_with_name avg=$($r1.avg)ms p95=$($r1.p95)ms max=$($r1.max)ms"
"search_no_filter avg=$($r2.avg)ms p95=$($r2.p95)ms max=$($r2.max)ms"
