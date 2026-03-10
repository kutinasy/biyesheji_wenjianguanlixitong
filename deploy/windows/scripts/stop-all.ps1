param(
    [string[]]$Ports = @("8080", "5173")
)

$ErrorActionPreference = "Continue"

function Resolve-Ports {
    param([string[]]$InputPorts)

    $resolved = New-Object System.Collections.Generic.List[int]
    foreach ($item in $InputPorts) {
        if ([string]::IsNullOrWhiteSpace($item)) {
            continue
        }
        $parts = $item -split '[,\s;]+' | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
        foreach ($part in $parts) {
            $value = 0
            if (-not [int]::TryParse($part, [ref]$value) -or $value -lt 1 -or $value -gt 65535) {
                Write-Warning "Invalid port value skipped: $part"
                continue
            }
            if (-not $resolved.Contains($value)) {
                $resolved.Add($value)
            }
        }
    }
    return $resolved
}

$resolvedPorts = Resolve-Ports -InputPorts $Ports
if ($resolvedPorts.Count -eq 0) {
    Write-Error "No valid ports were provided."
    exit 1
}

foreach ($port in $resolvedPorts) {
    $listeners = Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
    if ($null -eq $listeners) {
        Write-Output "No process is listening on port $port"
        continue
    }
    $procIds = $listeners | Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($procId in $procIds) {
        try {
            Stop-Process -Id $procId -Force -ErrorAction Stop
            Write-Output "Stopped PID=$procId (port $port)"
        } catch {
            Write-Warning "Failed to stop PID=$procId on port ${port}: $($_.Exception.Message)"
        }
    }
}
