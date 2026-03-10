Get-NetTCPConnection -State Listen -LocalPort 8080,5173 -ErrorAction SilentlyContinue |
    Select-Object LocalPort, OwningProcess, State |
    Sort-Object LocalPort
