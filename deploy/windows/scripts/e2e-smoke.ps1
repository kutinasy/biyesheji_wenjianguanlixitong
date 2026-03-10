param(
    [string]$BaseUrl = "http://127.0.0.1:8080/api/v1"
)

function Login([string]$Username, [string]$Password) {
    $roleCode = switch ($Username) {
        'admin01' { 'SYS_ADMIN' }
        'dept01' { 'DEPT_LEADER' }
        'leader01' { 'PROJECT_LEADER' }
        'designer01' { 'DESIGNER' }
        'liaison01' { 'PROJECT_LIAISON' }
        default { throw "未配置账号角色映射: $Username" }
    }
    $payload = @{ username = $Username; password = $Password; selectedRole = $roleCode } | ConvertTo-Json
    $response = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -ContentType "application/json" -Body $payload
    return $response.data
}

$admin = Login "admin01" "123456"
$designer = Login "designer01" "123456"
$dept = Login "dept01" "123456"

$tmp = "D:\毕设\docs\smoke-upload.pdf"
"smoke test" | Set-Content -Path $tmp -Encoding UTF8

$uploadRaw = & curl.exe -s -X POST "$BaseUrl/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=1" -F "categoryId=1" -F "tags=smoke"
$upload = $uploadRaw | ConvertFrom-Json
if ($upload.code -ne 0) {
    throw "上传失败: $($upload.message)"
}
$fileId = $upload.data.fileId

$shareReq = @{ fileId = $fileId; reviewerUserId = 6; reason = "smoke share" } | ConvertTo-Json
$share = Invoke-RestMethod -Uri "$BaseUrl/shares/apply" -Method Post -ContentType "application/json" -Body $shareReq -Headers @{ Authorization = "Bearer $($designer.accessToken)" }

$reviewReq = @{ action = "APPROVE"; comment = "smoke approve" } | ConvertTo-Json
$review = Invoke-RestMethod -Uri "$BaseUrl/shares/$($share.data.id)/review" -Method Post -ContentType "application/json" -Body $reviewReq -Headers @{ Authorization = "Bearer $($dept.accessToken)" }

if ($review.data.shareStatus -ne "APPROVED") {
    throw "共享审批失败"
}

$forbidden = & curl.exe -s -o NUL -w "%{http_code}" -H "Authorization: Bearer $($designer.accessToken)" "$BaseUrl/users?pageNo=1&pageSize=1"

Write-Output "SMOKE_OK"
Write-Output "uploaded_file_id=$fileId"
Write-Output "share_id=$($share.data.id)"
Write-Output "forbidden_check_status=$forbidden"
