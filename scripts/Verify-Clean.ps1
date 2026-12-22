param(
    [Parameter(Mandatory = $true)][string]$CacheDirectory,
    [Parameter(Mandatory = $true)][string]$EvidenceDirectory,
    [switch]$ResumeCache,
    [ValidateRange(1, 5)][int]$Attempts = 2
)
$ErrorActionPreference = 'Stop'
$root = Join-Path (Split-Path -Parent $PSScriptRoot) 'minispring-project'
$cache = [System.IO.Path]::GetFullPath($CacheDirectory)
$evidence = [System.IO.Path]::GetFullPath($EvidenceDirectory)
$cacheHasFiles = (Test-Path -LiteralPath $cache) -and (Get-ChildItem -LiteralPath $cache -Force | Select-Object -First 1)
if ($cacheHasFiles -and -not $ResumeCache) {
    throw "Choose an empty cache directory for this clean-cache verification. Existing cache is preserved at $cache"
}
New-Item -ItemType Directory -Force -Path $cache, $evidence | Out-Null
$log = Join-Path $evidence 'clean-verify.log'
$utf8 = New-Object System.Text.UTF8Encoding($false)
[Console]::OutputEncoding = $utf8
$OutputEncoding = $utf8
$originalMavenOptions = $env:MAVEN_OPTS
$env:MAVEN_OPTS = "$originalMavenOptions -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
Push-Location -LiteralPath $root
try {
    & java --version 2>&1 | Out-File -LiteralPath (Join-Path $evidence 'environment.txt') -Encoding utf8
    & mvn --version 2>&1 | Out-File -LiteralPath (Join-Path $evidence 'environment.txt') -Encoding utf8 -Append
    $sourceCommit = & git rev-parse HEAD
    $testEncoding = '-DargLine=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8'
    "Started=$(Get-Date -Format o)`nSourceCommit=$sourceCommit`nWorkingTree=$(git status --porcelain | Out-String)`nCacheInitiallyEmpty=$(-not [bool]$cacheHasFiles)`nResumeCache=$ResumeCache`nmvn -B -ntp -Dmaven.repo.local=$cache -Dmaven.wagon.http.retryHandler.count=3 $testEncoding clean verify" | Out-File -LiteralPath (Join-Path $evidence 'command.txt') -Encoding utf8
    for ($attempt = 1; $attempt -le $Attempts; $attempt++) {
        $attemptLog = Join-Path $evidence "attempt-$attempt.log"
        # Windows PowerShell wraps native stderr as ErrorRecord. Expected Java
        # logger output must not terminate verification before the exit code is read.
        $savedErrorPreference = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            & mvn -B -ntp "-Dmaven.repo.local=$cache" '-Dmaven.wagon.http.retryHandler.count=3' $testEncoding clean verify 2>&1 |
                ForEach-Object { $_.ToString() } | Tee-Object -FilePath $attemptLog
            $mavenExit = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $savedErrorPreference
        }
        [System.IO.File]::WriteAllText($attemptLog, [System.IO.File]::ReadAllText($attemptLog), $utf8)
        Copy-Item -LiteralPath $attemptLog -Destination $log
        if ($mavenExit -eq 0) { break }
        if ($attempt -lt $Attempts) { Start-Sleep -Seconds 3 }
    }
    if ($mavenExit -ne 0) { throw "Maven failed. Read $log" }
    $files = @(Get-ChildItem -LiteralPath 'minispring-tests\target\surefire-reports' -Filter 'TEST-*.xml')
    if ($files.Count -eq 0) { throw 'No Surefire XML results were produced.' }
    $summary = foreach ($file in $files) {
        [xml]$xml = Get-Content -LiteralPath $file.FullName -Raw -Encoding utf8
        [PSCustomObject]@{
            Class = $xml.testsuite.name
            Tests = [int]$xml.testsuite.tests
            Failures = [int]$xml.testsuite.failures
            Errors = [int]$xml.testsuite.errors
            Skipped = [int]$xml.testsuite.skipped
        }
        Copy-Item -LiteralPath $file.FullName -Destination $evidence
    }
    $summary | ConvertTo-Json | Out-File -LiteralPath (Join-Path $evidence 'test-summary.json') -Encoding utf8
    if (($summary | Measure-Object -Property Tests -Sum).Sum -eq 0) { throw 'Zero tests executed.' }
    if (($summary | Measure-Object -Property Failures -Sum).Sum -ne 0 -or
        ($summary | Measure-Object -Property Errors -Sum).Sum -ne 0 -or
        ($summary | Measure-Object -Property Skipped -Sum).Sum -ne 0) { throw 'Review failed, erroneous or skipped tests.' }
} finally {
    $env:MAVEN_OPTS = $originalMavenOptions
    Pop-Location
}
