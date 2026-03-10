$base='http://127.0.0.1:8080/api/v1'

function ReqStatus([scriptblock]$scriptBlock){
  try {
    & $scriptBlock | Out-Null
    return 200
  } catch {
    if ($_.Exception.Response) { return [int]$_.Exception.Response.StatusCode }
    return -1
  }
}

function ParseCurlStatus($raw){
  $text = $raw | Out-String
  $match = [regex]::Match($text, 'STATUS:(\d{3})')
  if($match.Success){ return $match.Groups[1].Value }
  return 'N/A'
}

$admin=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='admin01';password='123456';selectedRole='SYS_ADMIN'}|ConvertTo-Json)).data
$s1=ReqStatus { Invoke-RestMethod -Uri "$base/auth/refresh" -Method Post -ContentType 'application/json' -Body (@{refreshToken='invalid-token'}|ConvertTo-Json) }

$badBody=@{password='123456';displayName='nouser';email='nouser@demo.local';phone='13900000002';departmentId=1;roleId=1}|ConvertTo-Json
$s2=ReqStatus { Invoke-RestMethod -Uri "$base/users" -Method Post -Headers @{Authorization="Bearer $($admin.accessToken)"} -ContentType 'application/json' -Body $badBody }

$tmp='D:\毕设\docs\too-big.pdf'
if(Test-Path $tmp){Remove-Item $tmp -Force}
fsutil file createnew $tmp 210000000 | Out-Null
$designer=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='designer01';password='123456';selectedRole='DESIGNER'}|ConvertTo-Json)).data
$raw = & curl.exe -s -w "`nSTATUS:%{http_code}" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=1" -F "categoryId=1"
$s3 = ParseCurlStatus $raw

Write-Output "refresh_invalid_token=$s1"
Write-Output "create_user_missing_username=$s2"
Write-Output "upload_too_big=$s3"
