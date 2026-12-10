[CmdletBinding()]
param([string]$BaseUrl = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'
$authUrl = $BaseUrl.TrimEnd('/') + '/api/v1/auth'
$cases = @(
    @{ Username = 'p1_patient_000002'; Role = 'ROLE_PATIENT'; Permission = 'appointment:create' },
    @{ Username = 'p1_doctor_002'; Role = 'ROLE_DOCTOR'; Permission = 'medical_record:write' }
)

foreach ($case in $cases) {
    $body = @{ username = $case.Username; password = 'Phase1Bench!2026' } | ConvertTo-Json -Compress
    $login = Invoke-RestMethod -Method Post -Uri "$authUrl/login" -ContentType 'application/json' -Body $body
    if ($login.code -ne 1000 -or -not $login.result.accessToken -or -not $login.result.refreshToken) {
        throw "Login failed for $($case.Username)."
    }

    $payload = $login.result.accessToken.Split('.')[1].Replace('-', '+').Replace('_', '/')
    while ($payload.Length % 4 -ne 0) { $payload += '=' }
    $claims = [System.Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($payload)) | ConvertFrom-Json
    if ($claims.sub -ne $case.Username -or $claims.authorities -notcontains $case.Role -or
        $claims.authorities -notcontains $case.Permission) {
        throw "Unexpected JWT subject/authorities for $($case.Username)."
    }

    $refreshBody = @{ refreshToken = $login.result.refreshToken } | ConvertTo-Json -Compress
    $refresh = Invoke-RestMethod -Method Post -Uri "$authUrl/refresh-token" -ContentType 'application/json' -Body $refreshBody
    if ($refresh.code -ne 1000 -or $refresh.result.refreshToken -ne $login.result.refreshToken) {
        throw "Refresh failed for $($case.Username)."
    }

    $headers = @{ Authorization = "Bearer $($refresh.result.accessToken)" }
    $logout = Invoke-RestMethod -Method Post -Uri "$authUrl/logout" -Headers $headers
    if ($logout.code -ne 1000) { throw "Logout failed for $($case.Username)." }

    try {
        Invoke-RestMethod -Method Post -Uri "$authUrl/refresh-token" -ContentType 'application/json' -Body $refreshBody | Out-Null
        throw 'Revoked refresh token was incorrectly accepted.'
    }
    catch {
        if (-not $_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 404) { throw }
    }
    Write-Host "$($case.Username): login, JWT role/permission, refresh, logout and token revocation OK."
}

Write-Host 'Auth smoke tests passed. No tokens were printed.'
