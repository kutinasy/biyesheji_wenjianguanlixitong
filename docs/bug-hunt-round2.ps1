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
  (Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username=$u;password=$p;selectedRole=$roleCode}|ConvertTo-Json)).data
}
function TryPostJson($url,$token,$payload){
  try {
    Invoke-RestMethod -Uri $url -Method Post -Headers @{Authorization="Bearer $token"} -ContentType 'application/json' -Body ($payload|ConvertTo-Json) | Out-Null
    return 200
  } catch {
    if($_.Exception.Response){ return [int]$_.Exception.Response.StatusCode }
    return -1
  }
}

function ParseCurlStatus($raw){
  $text = $raw | Out-String
  $match = [regex]::Match($text, 'STATUS:(\d{3})')
  if($match.Success){ return $match.Groups[1].Value }
  return 'N/A'
}

$admin=Login 'admin01' '123456'
$designer=Login 'designer01' '123456'
$liaison=Login 'liaison01' '123456'

$tmp='D:\毕设\docs\invalid-fk-upload.pdf'
'invalid fk upload' | Set-Content -Path $tmp -Encoding UTF8

# upload invalid project
$raw1 = & curl.exe -s -w "`nSTATUS:%{http_code}" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=999999" -F "categoryId=1"
# upload invalid category
$raw2 = & curl.exe -s -w "`nSTATUS:%{http_code}" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=1" -F "categoryId=999999"

# share apply invalid reviewer
$s1 = TryPostJson "$base/shares/apply" $designer.accessToken @{fileId=1;reviewerUserId=999999;reason='invalid reviewer'}

# collab invalid target user / invalid project
$s2 = TryPostJson "$base/collabs" $liaison.accessToken @{projectId=1;targetUserId=999999;requestType='CLARIFICATION';content='invalid target'}
$s3 = TryPostJson "$base/collabs" $liaison.accessToken @{projectId=999999;targetUserId=16;requestType='CLARIFICATION';content='invalid project'}

# feedback invalid project/file
$s4 = TryPostJson "$base/feedbacks" $liaison.accessToken @{projectId=999999;fileId=1;feedbackContent='invalid project'}
$s5 = TryPostJson "$base/feedbacks" $liaison.accessToken @{projectId=1;fileId=999999;feedbackContent='invalid file'}

# admin create user with empty password string (validation)
$s6 = TryPostJson "$base/users" $admin.accessToken @{username='u_'+(Get-Date -Format 'HHmmss');password='';displayName='x';departmentId=1;roleId=1}

Write-Output ('upload_invalid_project=' + (ParseCurlStatus $raw1))
Write-Output ('upload_invalid_category=' + (ParseCurlStatus $raw2))
Write-Output "share_invalid_reviewer=$s1"
Write-Output "collab_invalid_target_user=$s2"
Write-Output "collab_invalid_project=$s3"
Write-Output "feedback_invalid_project=$s4"
Write-Output "feedback_invalid_file=$s5"
Write-Output "create_user_empty_password=$s6"
