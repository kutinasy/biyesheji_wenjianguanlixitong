$base='http://127.0.0.1:8080/api/v1'
$designer=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='designer01';password='123456';selectedRole='DESIGNER'}|ConvertTo-Json)).data
$big='D:\毕设\docs\too-big.pdf'
if(Test-Path $big){Remove-Item $big -Force}
fsutil file createnew $big 210000000 | Out-Null
& curl.exe -s -w "`nSTATUS:%{http_code}`n" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$big;type=application/pdf" -F "projectId=1" -F "categoryId=1" -F "tags=big"
