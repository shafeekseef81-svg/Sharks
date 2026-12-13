<#
.SYNOPSIS
  T3-09 (#146): checks 0-4 of the release-candidate check, on one Windows computer (NFR-02, NFR-10, NFR-21).

.DESCRIPTION
  Runs the start-up checks of Iteration3/docs/T3-09_TwoComputers.md, section 4, on the release ZIP and prints a
  Markdown table to paste into that document:
    0  the computer: Windows version, locale, ANSI code page, Java, and what a double-click on a .jar runs
    1  the SHA-256 of the ZIP, compared with the published one (-Sha256)
    2  a double-click on EducationalLudo.jar in a folder without Hebrew letters
    3  run.bat in that folder
    4  run.bat, then a double-click on the JAR, in a folder named with Hebrew letters
  With -OtherLetters it also tries a folder named in Cyrillic and Greek letters. On a Hebrew Windows (code page
  1255) this shows what an English Windows (code page 1252) does with a Hebrew folder name.

  A "double-click" is Start-Process on the file: the same Windows "open" action Explorer runs on a double-click.
  A start passes when a window titled "Educational Ludo - Team Sharks" appears within -TimeoutSeconds; the time to
  that window is recorded (NFR-02: under 2 seconds). Any other window, for example the Java launcher's
  "Unable to access jarfile" message, is recorded as it is. Every Java process this script started is closed.
  Checks 5-10 (playing, history, administrator) are done by hand.

  The script only reads the ZIP. It unzips into a new folder under -WorkDir and deletes nothing.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File tools\t3_09_check_windows.ps1 -Zip C:\Users\me\Downloads\iteration3_Sharks.zip -Sha256 <published SHA-256>
#>
param(
    [Parameter(Mandatory = $true)] [string] $Zip,
    [string] $Sha256 = "",
    [string] $WorkDir = (Join-Path $env:TEMP "sharks-t309"),
    [int] $TimeoutSeconds = 20,
    [switch] $OtherLetters
)
$ErrorActionPreference = "Stop"
$GameTitle = "Educational Ludo - Team Sharks"

# Folder names from code points, so this file is plain ASCII and reads the same under any code page.
function Get-Name([int[]] $codePoints) { -join ($codePoints | ForEach-Object { [char]$_ }) }
$HebrewName = Get-Name 0x05DE, 0x05E9, 0x05D7, 0x05E7, 0x20, 0x05E9, 0x05E8, 0x05E7, 0x05D9, 0x05DD
$OtherName = Get-Name 0x0422, 0x0435, 0x0441, 0x0442, 0x5F, 0x03A9, 0x03BC, 0x03AD, 0x03B3, 0x03B1

$rows = New-Object System.Collections.Generic.List[object]
function Add-Row([string] $number, [string] $check, [string] $result) {
    $rows.Add([pscustomobject]@{ Number = $number; Check = $check; Result = $result })
    Write-Host ("[{0}] {1}: {2}" -f $number, $check, $result)
}

function Get-JarOpenCommand {
    $choice = (Get-ItemProperty "HKCU:\Software\Microsoft\Windows\CurrentVersion\Explorer\FileExts\.jar\UserChoice" -ErrorAction SilentlyContinue).ProgId
    $progId = $choice
    if (-not $progId) { $progId = (Get-ItemProperty "Registry::HKEY_CLASSES_ROOT\.jar" -ErrorAction SilentlyContinue).'(default)' }
    if (-not $progId) { return "no program is set to open .jar files" }
    $command = (Get-ItemProperty "Registry::HKEY_CLASSES_ROOT\$progId\shell\open\command" -ErrorAction SilentlyContinue).'(default)'
    if (-not $command) { return "$progId (no open command found)" }
    return $command
}

# The Java processes started since the given time. Another user's process (for example a service) cannot be read
# and is left out.
function Get-StartedJava([datetime] $since) {
    Get-Process -Name javaw, java -ErrorAction SilentlyContinue |
        Where-Object { try { $_.StartTime -ge $since } catch { $false } }
}

# Starts one way of opening the game and waits for its window. Returns the outcome as text.
function Test-Start([string] $file, [string] $workingDirectory) {
    $since = (Get-Date).AddSeconds(-1)
    $clock = [Diagnostics.Stopwatch]::StartNew()
    Start-Process -FilePath $file -WorkingDirectory $workingDirectory
    $outcome = $null
    while ($clock.Elapsed.TotalSeconds -lt $TimeoutSeconds -and -not $outcome) {
        $windows = Get-StartedJava $since | Where-Object { $_.MainWindowTitle }
        if ($windows) {
            $title = ($windows | Select-Object -First 1).MainWindowTitle
            if ($title -eq $GameTitle) {
                $outcome = "PASS: the game window opened after {0:N2} s" -f $clock.Elapsed.TotalSeconds
            } else {
                $outcome = "FAIL: a window titled '$title' opened instead of the game"
            }
        } else {
            Start-Sleep -Milliseconds 50
        }
    }
    if (-not $outcome) { $outcome = "FAIL: no window within $TimeoutSeconds s" }
    Start-Sleep -Seconds 1
    Get-StartedJava $since | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Milliseconds 500
    return $outcome
}

# Unzips the ZIP into a new folder with the given name and returns the folder that holds the JAR.
function Expand-Release([string] $name) {
    $target = Join-Path $script:RunDir $name
    Expand-Archive -LiteralPath $Zip -DestinationPath $target
    $jar = Get-ChildItem -LiteralPath $target -Recurse -Filter EducationalLudo.jar | Select-Object -First 1
    if (-not $jar) { throw "EducationalLudo.jar is not in $Zip" }
    return $jar.DirectoryName
}

# 0: the computer
$os = Get-CimInstance Win32_OperatingSystem
$codePages = Get-ItemProperty "HKLM:\SYSTEM\CurrentControlSet\Control\Nls\CodePage"
$javaVersion = ((& cmd /c "java -version 2>&1") | Select-Object -First 1)
if (-not $javaVersion) { $javaVersion = "java was not found" }
# A Hebrew Windows puts right-to-left marks before its name; they are left out.
$osName = $os.Caption.Replace([string][char]0x200E, "").Replace([string][char]0x200F, "").Trim()
Add-Row "0" "Computer" ("{0} (build {1}); locale {2}; ANSI code page {3}; {4}; a .jar opens with: {5}" -f `
    $osName, $os.BuildNumber, (Get-WinSystemLocale).Name, $codePages.ACP, $javaVersion, (Get-JarOpenCommand))

# 1: the ZIP is the published one
$Zip = (Resolve-Path -LiteralPath $Zip).Path
$actual = (Get-FileHash -LiteralPath $Zip -Algorithm SHA256).Hash.ToLowerInvariant()
if (-not $Sha256) {
    Add-Row "1" "SHA-256 of the ZIP" "not compared (no -Sha256 given): $actual"
} elseif ($actual -eq $Sha256.Trim().ToLowerInvariant()) {
    Add-Row "1" "SHA-256 of the ZIP" "PASS: $actual"
} else {
    Add-Row "1" "SHA-256 of the ZIP" "FAIL: $actual, published $Sha256"
}

$script:RunDir = Join-Path $WorkDir (Get-Date -Format "yyyyMMdd-HHmmss")
New-Item -ItemType Directory -Path $script:RunDir | Out-Null

# 2 and 3: a folder without Hebrew letters
$plain = Expand-Release "plain"
Add-Row "2" "Double-click the JAR, folder without Hebrew letters" (Test-Start (Join-Path $plain "EducationalLudo.jar") $plain)
Add-Row "3" "run.bat, folder without Hebrew letters" (Test-Start (Join-Path $plain "run.bat") $env:TEMP)

# 4: a folder named with Hebrew letters
$hebrew = Expand-Release $HebrewName
Add-Row "4a" "run.bat, folder '$HebrewName'" (Test-Start (Join-Path $hebrew "run.bat") $env:TEMP)
Add-Row "4b" "Double-click the JAR, folder '$HebrewName'" (Test-Start (Join-Path $hebrew "EducationalLudo.jar") $hebrew)

if ($OtherLetters) {
    $other = Expand-Release $OtherName
    Add-Row "4c" "run.bat, folder '$OtherName' (letters code page $($codePages.ACP) does not have)" (Test-Start (Join-Path $other "run.bat") $env:TEMP)
    Add-Row "4d" "Double-click the JAR, folder '$OtherName'" (Test-Start (Join-Path $other "EducationalLudo.jar") $other)
}

$table = @("| # | Check | Result ($(Get-Date -Format 'dd/MM/yyyy HH:mm')) |", "|---|---|---|")
foreach ($row in $rows) { $table += "| $($row.Number) | $($row.Check) | $($row.Result) |" }
$report = Join-Path $script:RunDir "t3_09_results.md"
[System.IO.File]::WriteAllLines($report, [string[]]$table, (New-Object System.Text.UTF8Encoding($true)))
Write-Host ""
$table | ForEach-Object { Write-Host $_ }
Write-Host ""
Write-Host "Saved to $report"
