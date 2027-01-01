$ErrorActionPreference = 'Stop'

$repositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$launcherTemplate = Join-Path $PSScriptRoot 'start-heimdall.cmd'
if (-not (Test-Path -LiteralPath $launcherTemplate -PathType Leaf)) {
    throw "Stable launcher template not found: $launcherTemplate"
}
if ([string]::IsNullOrWhiteSpace($env:LOCALAPPDATA)) {
    throw 'LOCALAPPDATA is not defined; cannot stage the Heimdall distribution.'
}

$stageRoot = Join-Path $env:LOCALAPPDATA 'Heimdall'
$versionsRoot = Join-Path $stageRoot 'versions'
$versionId = '{0}-{1}' -f (Get-Date -Format 'yyyyMMdd-HHmmssfff'), ([guid]::NewGuid().ToString('N').Substring(0, 8))
$versionDirectory = Join-Path $versionsRoot $versionId
$pointerFile = Join-Path $stageRoot 'current.txt'
$temporaryPointer = "$pointerFile.$versionId.tmp"

New-Item -ItemType Directory -Path $versionDirectory -Force | Out-Null
try {
    Push-Location $repositoryRoot
    try {
        & (Join-Path $repositoryRoot 'gradlew.bat') installDist "-PheimdallInstallDirectory=$versionDirectory"
        if ($LASTEXITCODE -ne 0) {
            throw "Gradle installDist failed with exit code $LASTEXITCODE."
        }
    }
    finally {
        Pop-Location
    }

    $stagedLauncher = Join-Path $versionDirectory 'bin\heimdall.bat'
    $applicationJar = Get-ChildItem -LiteralPath (Join-Path $versionDirectory 'lib') -Filter 'heimdall-*.jar' -File |
        Select-Object -First 1
    if (-not (Test-Path -LiteralPath $stagedLauncher -PathType Leaf) -or $null -eq $applicationJar) {
        throw "Gradle did not produce a complete distribution under $versionDirectory"
    }

    Copy-Item -LiteralPath $launcherTemplate -Destination (Join-Path $stageRoot 'start-heimdall.cmd') -Force
    [System.IO.File]::WriteAllText($temporaryPointer, "$versionId`r`n", [System.Text.Encoding]::ASCII)
    Move-Item -LiteralPath $temporaryPointer -Destination $pointerFile -Force
}
catch {
    if (Test-Path -LiteralPath $temporaryPointer) {
        Remove-Item -LiteralPath $temporaryPointer -Force
    }
    if (Test-Path -LiteralPath $versionDirectory) {
        Remove-Item -LiteralPath $versionDirectory -Recurse -Force
    }
    throw
}

Write-Output "Staged Heimdall version $versionId at $versionDirectory"
Write-Output "IDE launcher: $(Join-Path $stageRoot 'start-heimdall.cmd')"
