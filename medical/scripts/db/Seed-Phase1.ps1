[CmdletBinding()]
param(
    [ValidatePattern('^[A-Za-z_][A-Za-z0-9_]*$')]
    [string]$Database = 'medical_db',
    [ValidatePattern('^[A-Za-z0-9][A-Za-z0-9_.-]*$')]
    [string]$Container = 'medical_postgres_container',
    [ValidatePattern('^[A-Za-z_][A-Za-z0-9_]*$')]
    [string]$DbUser = 'admin',
    [string]$AnchorDate,
    [switch]$VerifyOnly,
    [switch]$TestConstraints
)

$ErrorActionPreference = 'Stop'
if ($VerifyOnly -and $TestConstraints) {
    throw 'Choose either -VerifyOnly or -TestConstraints.'
}
if ($AnchorDate) {
    $parsedDate = [datetime]::MinValue
    if (-not [datetime]::TryParseExact($AnchorDate, 'yyyy-MM-dd',
        [System.Globalization.CultureInfo]::InvariantCulture,
        [System.Globalization.DateTimeStyles]::None, [ref]$parsedDate)) {
        throw 'AnchorDate must be a valid yyyy-MM-dd date.'
    }
}

function Invoke-DockerChecked {
    param([string[]]$DockerArguments)
    & docker @DockerArguments
    if ($LASTEXITCODE -ne 0) {
        throw "Docker command failed with exit code $LASTEXITCODE. Database data was not deleted."
    }
}

Write-Host "Target: container=$Container database=$Database user=$DbUser"
Write-Host 'Flyway V8-V11 must already have been applied by Spring Boot.'

$remoteDirectory = (& docker exec $Container mktemp -d '/tmp/medical-phase1.XXXXXX' | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or $remoteDirectory -notmatch '^/tmp/medical-phase1\.[A-Za-z0-9]+$') {
    throw 'Could not create a verified temporary script directory in the container.'
}

$scriptNames = @('seed_phase1.sql', 'verify_phase1.sql', 'test_phase1_constraints.sql')
try {
    foreach ($scriptName in $scriptNames) {
        $sourcePath = Join-Path $PSScriptRoot $scriptName
        Invoke-DockerChecked -DockerArguments @('cp', $sourcePath, "${Container}:${remoteDirectory}/${scriptName}")
    }

    $entryPoint = 'seed_phase1.sql'
    if ($VerifyOnly) { $entryPoint = 'verify_phase1.sql' }
    if ($TestConstraints) { $entryPoint = 'test_phase1_constraints.sql' }
    $psqlArguments = @('exec', $Container, 'psql', '-X', '-U', $DbUser, '-d', $Database,
        '-v', 'ON_ERROR_STOP=1', '-P', 'pager=off', '-f', "$remoteDirectory/$entryPoint")
    if ($AnchorDate) { $psqlArguments += @('-v', "anchor_date=$AnchorDate") }
    Invoke-DockerChecked -DockerArguments $psqlArguments
}
finally {
    # Remove only the three script copies in this validated temporary directory.
    # No database, table, data row or local source file is removed.
    $cleanupArguments = @('exec', $Container, 'rm', '-f', '--')
    foreach ($scriptName in $scriptNames) { $cleanupArguments += "$remoteDirectory/$scriptName" }
    & docker @cleanupArguments
    & docker exec $Container rmdir -- $remoteDirectory
}
