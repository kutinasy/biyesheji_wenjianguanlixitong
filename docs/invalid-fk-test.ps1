$base='http://127.0.0.1:8080/api/v1'
$admin=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='admin01';password='123456';selectedRole='SYS_ADMIN'}|ConvertTo-Json)).data

function TryCreate($payload){
  try {
    $r=Invoke-RestMethod -Uri "$base/users" -Method Post -Headers @{Authorization="Bearer $($admin.accessToken)"} -ContentType 'application/json' -Body ($payload|ConvertTo-Json)
    "200:$($r.message)"
  } catch {
    if($_.Exception.Response){
      $code=[int]$_.Exception.Response.StatusCode
      $sr=New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
      $body=$sr.ReadToEnd(); $sr.Close()
      "${code}:$body"
    } else { "ERR:$($_.Exception.Message)" }
  }
}

$p1=@{username='badrole_'+(Get-Date -Format 'HHmmss');password='123456';displayName='badrole';email='badrole@demo.local';phone='13900001001';departmentId=1;roleId=9999}
$p2=@{username='baddept_'+(Get-Date -Format 'HHmmss');password='123456';displayName='baddept';email='baddept@demo.local';phone='13900001002';departmentId=9999;roleId=1}

"invalid_roleId=" + (TryCreate $p1)
"invalid_departmentId=" + (TryCreate $p2)
