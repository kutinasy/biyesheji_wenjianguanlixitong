$base='http://127.0.0.1:8080/api/v1'
$designer=(Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType 'application/json' -Body (@{username='designer01';password='123456';selectedRole='DESIGNER'}|ConvertTo-Json)).data
$tmp='D:\毕设\docs\invalid-fk-upload.pdf'
'invalid fk upload' | Set-Content -Path $tmp -Encoding UTF8
$raw1 = & curl.exe -s -w "`nSTATUS:%{http_code}`n" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=999999" -F "categoryId=1"
$raw2 = & curl.exe -s -w "`nSTATUS:%{http_code}`n" -X POST "$base/files/upload" -H "Authorization: Bearer $($designer.accessToken)" -F "file=@$tmp;type=application/pdf" -F "projectId=1" -F "categoryId=999999"
Write-Output '---RAW1---'
Write-Output $raw1
Write-Output '---RAW2---'
Write-Output $raw2
