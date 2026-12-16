<#
.SYNOPSIS
  Self-test of tools/t3_09_check_windows.ps1 (T3-09, review on #175): runs it on stand-in releases.

.DESCRIPTION
  Builds three stand-in releases (a JAR named EducationalLudo.jar and the real Iteration3/run.bat). Each opens a
  window with the game's title and then:
    good    keeps running;
    crash   exits with code 3 one second later;
    dialog  opens an error dialog titled "Error" half a second later.
  Then it runs the check script in six cases and checks its table, its exit code, and what it leaves behind:
    A  good release, correct -Sha256, while other Java programs start every 400 ms: all PASS, exit code 0, every
       Java program the script did not start is still running, no game process is left
    B  crash: every start is a FAIL, exit code 1
    C  dialog: every start is a FAIL that names the dialog, exit code 1
    D  wrong -Sha256: row 1 FAIL, rows 2-4d "not run", nothing unzipped, the table still saved, exit code 1
    E  -OtherLetters: run.bat passes in the Cyrillic and Greek folder; the double-click there is the known limit
       ("FAIL, as expected") on a computer whose code page lacks those letters; exit code 0
    F  java not on PATH: row 0 says so, run.bat fails, its "pause" is not left open, exit code 1
  Needs a JDK (javac and jar) on PATH. Windows will open and close game windows for about three minutes.
  The exit code is the number of expectations that failed.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File tools\t3_09_selftest\Run-SelfTest.ps1
#>
param(
    [string] $Script = (Join-Path $PSScriptRoot "..\t3_09_check_windows.ps1"),
    [string] $OutDir = (Join-Path $env:TEMP "sharks-t309-selftest"),
    [string[]] $Only = @()
)
$ErrorActionPreference = "Stop"
$Script = (Resolve-Path -LiteralPath $Script).Path
$GameTitle = "Educational Ludo - Team Sharks"

# --- the stand-in releases ---
$build = Join-Path $OutDir ("build-" + (Get-Date -Format "yyyyMMdd-HHmmss"))
$classes = Join-Path $build "classes"
New-Item -ItemType Directory -Force -Path $classes | Out-Null
& javac --release 17 -d $classes (Join-Path $PSScriptRoot "FakeGame.java") (Join-Path $PSScriptRoot "Sleeper.java")
if ($LASTEXITCODE -ne 0) { throw "javac failed" }
$runBat = Join-Path $PSScriptRoot "..\..\Iteration3\run.bat"
foreach ($mode in "good", "crash", "dialog") {
    $modeDir = Join-Path $build "mode-$mode"
    $release = Join-Path $build "$mode\iteration3_Sharks"
    New-Item -ItemType Directory -Force -Path $modeDir, $release | Out-Null
    [IO.File]::WriteAllText((Join-Path $modeDir "mode.txt"), $mode)
    & jar --create --file (Join-Path $release "EducationalLudo.jar") --main-class FakeGame -C $classes . -C $modeDir mode.txt
    if ($LASTEXITCODE -ne 0) { throw "jar failed" }
    Copy-Item -LiteralPath $runBat -Destination $release
    Compress-Archive -Path $release -DestinationPath (Join-Path $build "$mode.zip")
}
$goodSha = (Get-FileHash (Join-Path $build "good.zip") -Algorithm SHA256).Hash.ToLowerInvariant()
$javaw = (Get-Command javaw).Source

$failures = 0
function Note([bool] $ok, [string] $what) {
    if ($ok) { Write-Host "  ok    $what" } else { Write-Host "  FAIL  $what"; $script:failures++ }
}

# Java programs the script must not touch: one now, then one every 400 ms from a separate PowerShell.
function Start-Foreign([string] $pidFile) {
    $first = Start-Process -FilePath $javaw -ArgumentList "-cp", "`"$classes`"", "Sleeper" -PassThru
    Set-Content -Path $pidFile -Value $first.Id
    Start-Job -ArgumentList $javaw, $classes, $pidFile -ScriptBlock {
        param($javaw, $classes, $pidFile)
        while ($true) {
            Start-Sleep -Milliseconds 400
            $p = Start-Process -FilePath $javaw -ArgumentList "-cp", "`"$classes`"", "Sleeper" -PassThru
            Add-Content -Path $pidFile -Value $p.Id
        }
    }
}

function Stop-Foreign($job, [string] $pidFile) {
    Stop-Job $job
    Remove-Job $job
    $ids = @(Get-Content $pidFile | ForEach-Object { [int]$_ })
    $alive = @($ids | Where-Object { Get-Process -Id $_ -ErrorAction SilentlyContinue })
    Stop-Sleepers
    return @{ Started = $ids.Count; Alive = $alive.Count }
}

# Closes every Sleeper of this self-test, including one started just before its PowerShell was stopped.
function Stop-Sleepers {
    Get-CimInstance Win32_Process -Filter "Name='javaw.exe'" |
        Where-Object { $_.CommandLine -and $_.CommandLine.Contains($classes) } |
        ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
}

function Invoke-Check([string] $name, [string[]] $arguments, [hashtable] $environment = @{}) {
    $workDir = Join-Path $build "work-$name"
    New-Item -ItemType Directory -Force -Path $workDir | Out-Null
    $saved = @{}
    foreach ($key in $environment.Keys) {
        $saved[$key] = [Environment]::GetEnvironmentVariable($key)
        [Environment]::SetEnvironmentVariable($key, $environment[$key])
    }
    try {
        $null = & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $Script -WorkDir $workDir -TimeoutSeconds 10 @arguments 2>&1
        $code = $LASTEXITCODE
    } finally {
        foreach ($key in $saved.Keys) { [Environment]::SetEnvironmentVariable($key, $saved[$key]) }
    }
    $report = Get-ChildItem -Path $workDir -Recurse -Filter t3_09_results.md -ErrorAction SilentlyContinue | Select-Object -Last 1
    $rows = @{}
    if ($report) {
        foreach ($line in [IO.File]::ReadAllLines($report.FullName, [Text.Encoding]::UTF8)) {
            if ($line -match '^\| ([0-9a-z]+) \| (.*?) \| (.*) \|$') { $rows[$Matches[1]] = $Matches[3] }
        }
    }
    $leftCmd = @(Get-CimInstance Win32_Process -Filter "Name='cmd.exe'" | Where-Object { $_.CommandLine -and $_.CommandLine.Contains($workDir) })
    $leftGame = @(Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -and $_.CommandLine.Contains("EducationalLudo") -and $_.CommandLine.Contains($workDir) })
    $leftWindows = @(Get-Process | Where-Object { $_.MainWindowTitle -eq $GameTitle })
    foreach ($row in ($rows.Keys | Sort-Object)) { Write-Host ("     [{0}] {1}" -f $row, $rows[$row]) }
    Write-Host "     exit code $code"
    return @{ Code = $code; Rows = $rows; Report = $report; WorkDir = $workDir; LeftCmd = $leftCmd; LeftGame = $leftGame; LeftWindows = $leftWindows }
}

function Test-Case([string] $case) { return ($Only.Count -eq 0 -or $Only -contains $case) }

if (Test-Case "A") {
    Write-Host "A. good release, while other Java programs start"
    $pidFile = Join-Path $build "foreign.txt"
    $job = Start-Foreign $pidFile
    $r = Invoke-Check "A" @("-Zip", (Join-Path $build "good.zip"), "-Sha256", $goodSha)
    $foreign = Stop-Foreign $job $pidFile
    foreach ($row in "2", "3", "4a", "4b") { Note ($r.Rows[$row] -match '^PASS') "A: row $row is PASS" }
    Note ($r.Code -eq 0) "A: exit code 0 when every check passes"
    Note ($foreign.Alive -eq $foreign.Started) ("A: every Java program the script did not start is still running ({0} of {1})" -f $foreign.Alive, $foreign.Started)
    Note ($r.LeftGame.Count -eq 0 -and $r.LeftWindows.Count -eq 0) "A: no game process or window is left"
    Note ($r.Rows["0"] -match [regex]::Escape($r.WorkDir)) "A: row 0 shows the test folder"
}

if (Test-Case "B") {
    Write-Host "B. the game exits 1 s after its window appears"
    $r = Invoke-Check "B" @("-Zip", (Join-Path $build "crash.zip"))
    foreach ($row in "2", "3", "4a", "4b") { Note ($r.Rows[$row] -match '^FAIL') "B: row $row is FAIL" }
    Note ($r.Code -ne 0) "B: exit code is not 0"
}

if (Test-Case "C") {
    Write-Host "C. an error dialog after the game window"
    $r = Invoke-Check "C" @("-Zip", (Join-Path $build "dialog.zip"))
    foreach ($row in "2", "3", "4a", "4b") { Note ($r.Rows[$row] -match "^FAIL.*'Error'") "C: row $row is FAIL and names the dialog 'Error'" }
    Note ($r.Code -ne 0) "C: exit code is not 0"
    Note ($r.LeftGame.Count -eq 0) "C: the game with the dialog is closed"
}

if (Test-Case "D") {
    Write-Host "D. wrong -Sha256"
    $r = Invoke-Check "D" @("-Zip", (Join-Path $build "good.zip"), "-Sha256", ("0" * 64), "-OtherLetters")
    Note ($r.Rows["1"] -match '^FAIL') "D: row 1 is FAIL"
    foreach ($row in "2", "3", "4a", "4b", "4c", "4d") { Note ($r.Rows[$row] -match '^not run.*SHA-256') "D: row $row is 'not run: SHA-256 mismatch'" }
    $jars = @(Get-ChildItem -Path $r.WorkDir -Recurse -Filter EducationalLudo.jar -ErrorAction SilentlyContinue)
    Note ($jars.Count -eq 0) "D: nothing was unzipped"
    Note ($null -ne $r.Report) "D: the table is still saved"
    Note ($r.Code -ne 0) "D: exit code is not 0"
}

if (Test-Case "E") {
    Write-Host "E. -OtherLetters"
    $r = Invoke-Check "E" @("-Zip", (Join-Path $build "good.zip"), "-OtherLetters")
    Note ($r.Rows["4c"] -match '^PASS') "E: row 4c (run.bat) is PASS"
    $acp = [int](Get-ItemProperty "HKLM:\SYSTEM\CurrentControlSet\Control\Nls\CodePage").ACP
    if ($acp -eq 65001) {
        Note ($r.Rows["4d"] -match '^PASS') "E: row 4d is PASS (code page 65001 has every letter)"
    } else {
        Note ($r.Rows["4d"] -match '^FAIL, as expected' -and $r.Rows["4d"] -match 'Java Virtual Machine Launcher') "E: row 4d is the expected failure, with the launcher's window"
    }
    Note ($r.Code -eq 0) "E: exit code 0"
    Note ($r.LeftGame.Count -eq 0) "E: no game process or launcher message is left"
}

if (Test-Case "F") {
    Write-Host "F. java not on PATH"
    $path = ($env:Path -split ';' | Where-Object { $_ -and -not (Test-Path (Join-Path $_ "java.exe")) }) -join ';'
    $r = Invoke-Check "F" @("-Zip", (Join-Path $build "good.zip")) @{ Path = $path }
    Note ($r.Rows["0"] -match 'java was not found') "F: row 0 says java was not found"
    Note ($r.Rows["3"] -match '^FAIL') "F: row 3 (run.bat) is FAIL"
    Note ($r.LeftCmd.Count -eq 0) ("F: run.bat's 'pause' is not left open ({0} cmd.exe left)" -f $r.LeftCmd.Count)
    Note ($r.Code -ne 0) "F: exit code is not 0"
    $r.LeftCmd | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
}

Stop-Sleepers
Write-Host ""
Write-Host ("{0} expectation(s) failed; the stand-ins and tables are in {1}" -f $failures, $build)
exit $failures
