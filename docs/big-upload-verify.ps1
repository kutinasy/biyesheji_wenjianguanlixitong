$base='http://127.0.0.1:8080/api/v1'
$tmp='D:\毕设\docs\too-big.pdf'
if(Test-Path $tmp){Remove-Item $tmp -Force}
fsutil file createnew $tmp 210000000 | Out-Null
$designer=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='designer01';password='123456';selectedRole='DESIGNER'}|ConvertTo-Json)).data
$raw = & curl.exe -v -s -w "`nSTATUS:%{http_code}`n" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=1" -F "categoryId=1"
Write-Output $raw
