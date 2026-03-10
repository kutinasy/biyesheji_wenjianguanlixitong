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

function ReqStatus([scriptblock]$scriptBlock){
  try {
    & $scriptBlock | Out-Null
    return 200
  } catch {
    if ($_.Exception.Response) { return [int]$_.Exception.Response.StatusCode }
    return -1
  }
}

function ParseCurlStatus($raw) {
  $text = $raw | Out-String
  $match = [regex]::Match($text, 'STATUS:(\d{3})')
  if ($match.Success) { return $match.Groups[1].Value }
  return 'N/A'
}

$admin=Login 'admin01' '123456'
$designer=Login 'designer01' '123456'
$leader=Login 'leader01' '123456'

$results=@()

$st = ReqStatus { Invoke-RestMethod -Uri "$base/auth/refresh" -Method Post -ContentType 'application/json' -Body (@{refreshToken='invalid-token'}|ConvertTo-Json) }
$results += "refresh_invalid_token=$st"

$st = ReqStatus { Invoke-RestMethod -Uri "$base/auth/refresh" -Method Post -ContentType 'application/json' -Body (@{refreshToken=$admin.accessToken}|ConvertTo-Json) }
$results += "refresh_with_access_token=$st"

$dupBody=@{username='admin01';password='123456';displayName='dup';email='dup@demo.local';phone='13900000001';departmentId=1;roleId=1}|ConvertTo-Json
$st = ReqStatus { Invoke-RestMethod -Uri "$base/users" -Method Post -Headers @{Authorization="Bearer $($admin.accessToken)"} -ContentType 'application/json' -Body $dupBody }
$results += "create_duplicate_user=$st"

$badBody=@{password='123456';displayName='nouser';email='nouser@demo.local';phone='13900000002';departmentId=1;roleId=1}|ConvertTo-Json
$st = ReqStatus { Invoke-RestMethod -Uri "$base/users" -Method Post -Headers @{Authorization="Bearer $($admin.accessToken)"} -ContentType 'application/json' -Body $badBody }
$results += "create_user_missing_username=$st"

$tmpExe='D:\毕设\docs\bad.exe'; 'bad' | Set-Content -Path $tmpExe -Encoding UTF8
$uploadRaw = & curl.exe -s -w "`nSTATUS:%{http_code}" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmpExe;type=application/octet-stream" -F "projectId=1" -F "categoryId=1" -F "tags=bad"
$results += ('upload_disallowed_ext=' + (ParseCurlStatus $uploadRaw))

$big='D:\毕设\docs\too-big.pdf'
if(Test-Path $big){ Remove-Item $big -Force }
fsutil file createnew $big 210000000 | Out-Null
$bigRaw = & curl.exe -s -w "`nSTATUS:%{http_code}" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$big;type=application/pdf" -F "projectId=1" -F "categoryId=1" -F "tags=big"
$results += ('upload_too_big=' + (ParseCurlStatus $bigRaw))

$tmp='D:\毕设\docs\share-test.pdf'; 'share test' | Set-Content -Path $tmp -Encoding UTF8
$up = (& curl.exe -s -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=1" -F "categoryId=1") | ConvertFrom-Json
$share = Invoke-RestMethod -Uri "$base/shares/apply" -Method Post -Headers @{Authorization="Bearer $($designer.accessToken)"} -ContentType 'application/json' -Body (@{fileId=$up.data.fileId;reviewerUserId=6;reason='wrong reviewer test'}|ConvertTo-Json)
$st = ReqStatus { Invoke-RestMethod -Uri "$base/shares/$($share.data.id)/review" -Method Post -Headers @{Authorization="Bearer $($leader.accessToken)"} -ContentType 'application/json' -Body (@{action='APPROVE';comment='wrong'}|ConvertTo-Json) }
$results += "share_review_wrong_user=$st"

$tasks = Invoke-RestMethod -Uri "$base/approvals/tasks?pageNo=1&pageSize=50" -Method Get -Headers @{Authorization="Bearer $($leader.accessToken)"}
$pending = $tasks.data.records | Where-Object { $_.approvalStatus -eq 'PENDING' } | Select-Object -First 1
if($null -ne $pending){
  $st1 = ReqStatus { Invoke-RestMethod -Uri "$base/approvals/$($pending.id)/approve" -Method Post -Headers @{Authorization="Bearer $($leader.accessToken)"} -ContentType 'application/json' -Body (@{comment='first'}|ConvertTo-Json) }
  $st2 = ReqStatus { Invoke-RestMethod -Uri "$base/approvals/$($pending.id)/approve" -Method Post -Headers @{Authorization="Bearer $($leader.accessToken)"} -ContentType 'application/json' -Body (@{comment='second'}|ConvertTo-Json) }
  $results += "approval_duplicate_first=$st1"
  $results += "approval_duplicate_second=$st2"
} else {
  $results += 'approval_duplicate_test=NO_PENDING'
}

$results | ForEach-Object { Write-Output $_ }
