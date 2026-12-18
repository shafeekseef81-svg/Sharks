<#
.SYNOPSIS
  T3-09 (#146): checks 0-4 of the release-candidate check, on one Windows computer (NFR-01, NFR-10, NFR-21).

.DESCRIPTION
  Runs the start-up checks of Iteration3/docs/T3-09_TwoComputers.md, section 4, on the release ZIP and prints a
  Markdown table to paste into that document:
    0  the computer: Windows version, locale, ANSI code page, Java, what a double-click on a .jar runs, and the
       test folder
    1  the SHA-256 of the ZIP, compared with the published one (-Sha256). If they differ, nothing is unzipped or
       started: checks 2-4 are "not run".
    2  a double-click on EducationalLudo.jar in a folder without Hebrew letters
    3  run.bat in a folder without Hebrew letters
    4  run.bat, then a double-click on the JAR, in folders named with Hebrew letters
  With -OtherLetters it also tries folders named in Cyrillic and Greek letters. On a Hebrew Windows (code page
  1255) this shows what an English Windows (code page 1252) does with a Hebrew folder name.
  Every start gets its own newly unzipped folder, so every start is a first start, with no data folder yet.

  A "double-click" is the Windows "open" action on the JAR (ShellExecute, through cmd's "start"): the action
  Explorer runs on a double-click. run.bat is started by cmd, from another folder, without a console window.

  A start passes when all of these hold:
    - a window titled "Educational Ludo - Team Sharks" appears within -TimeoutSeconds. The time is measured from
      the start until Windows reports that window with its title (NFR-01: the main menu within 5 seconds; our
      own target is 2 seconds). The script looks every 25 ms, so a time can be up to about 0.05 s late;
    - for -StableSeconds after that, the game is still running and no other window of it opens, such as an
      error dialog. This wait is not part of the time;
    - with -ExpectDatabase, data\sharks.mv.db exists next to the JAR after that wait.
  Any other window, for example the Java launcher's "Unable to access jarfile" message, is a FAIL with its title.

  Known limit (N3-05, 3(a)): a double-click passes the JAR's full path to the Java launcher in the ANSI code page.
  If the path has letters that code page does not have, the launcher's window "Java Virtual Machine Launcher"
  is expected. That case alone is reported as "FAIL, as expected" and does not count as a failure.

  Every start runs inside its own Windows job object. The processes it starts, and every process they start,
  belong to that job, and closing the job closes exactly those. A Java program this script did not start, such
  as an IDE or a Gradle daemon, is never closed. If the game window appears in a process outside the job, the
  check fails and that process is left running.

  Exit code: 0 if every check passed or failed only as expected; 1 if any check failed or was not run.

  The script only reads the ZIP. It unzips into a new folder under -WorkDir and deletes nothing.
  Checks 5-10 (playing, history, administrator) are done by hand.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File tools\t3_09_check_windows.ps1 -Zip C:\Users\me\Downloads\iteration3_Sharks.zip -Sha256 <published SHA-256> -WorkDir C:\sharks-t309
#>
param(
    [Parameter(Mandatory = $true)] [string] $Zip,
    [string] $Sha256 = "",
    [string] $WorkDir = (Join-Path $env:TEMP "sharks-t309"),
    [int] $TimeoutSeconds = 20,
    [int] $StableSeconds = 3,
    [switch] $OtherLetters,
    [switch] $ExpectDatabase
)
$ErrorActionPreference = "Stop"
$GameTitle = "Educational Ludo - Team Sharks"
$LauncherTitle = "Java Virtual Machine Launcher"

if (-not ("T309Job" -as [type])) {
    Add-Type -TypeDefinition @'
using System;
using System.Collections.Generic;
using System.ComponentModel;
using System.Runtime.InteropServices;
using System.Text;

public sealed class T309Window
{
    public int ProcessId;
    public bool InJob;
    public string Title;
}

// A Windows job object. A process started in it, and every process that one starts, belongs to it.
public sealed class T309Job
{
    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
    struct STARTUPINFO
    {
        public int cb; public string lpReserved; public string lpDesktop; public string lpTitle;
        public int dwX; public int dwY; public int dwXSize; public int dwYSize;
        public int dwXCountChars; public int dwYCountChars; public int dwFillAttribute; public int dwFlags;
        public short wShowWindow; public short cbReserved2; public IntPtr lpReserved2;
        public IntPtr hStdInput; public IntPtr hStdOutput; public IntPtr hStdError;
    }

    [StructLayout(LayoutKind.Sequential)]
    struct PROCESS_INFORMATION { public IntPtr hProcess; public IntPtr hThread; public int dwProcessId; public int dwThreadId; }

    [StructLayout(LayoutKind.Sequential)]
    struct BASIC_LIMIT
    {
        public long PerProcessUserTimeLimit; public long PerJobUserTimeLimit; public uint LimitFlags;
        public UIntPtr MinimumWorkingSetSize; public UIntPtr MaximumWorkingSetSize; public uint ActiveProcessLimit;
        public UIntPtr Affinity; public uint PriorityClass; public uint SchedulingClass;
    }

    [StructLayout(LayoutKind.Sequential)]
    struct EXTENDED_LIMIT
    {
        public BASIC_LIMIT Basic;
        public ulong ReadOperations, WriteOperations, OtherOperations, ReadBytes, WriteBytes, OtherBytes;
        public UIntPtr ProcessMemoryLimit, JobMemoryLimit, PeakProcessMemoryUsed, PeakJobMemoryUsed;
    }

    delegate bool EnumWindowsProc(IntPtr window, IntPtr parameter);

    [DllImport("kernel32.dll", SetLastError = true, CharSet = CharSet.Unicode)]
    static extern IntPtr CreateJobObject(IntPtr attributes, string name);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool SetInformationJobObject(IntPtr job, int infoClass, ref EXTENDED_LIMIT info, int length);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool QueryInformationJobObject(IntPtr job, int infoClass, IntPtr info, int length, IntPtr returnLength);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool AssignProcessToJobObject(IntPtr job, IntPtr process);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool TerminateJobObject(IntPtr job, uint exitCode);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool TerminateProcess(IntPtr process, uint exitCode);
    [DllImport("kernel32.dll", SetLastError = true, CharSet = CharSet.Unicode)]
    static extern bool CreateProcess(string application, StringBuilder commandLine, IntPtr processAttributes,
        IntPtr threadAttributes, bool inheritHandles, uint flags, IntPtr environment, string directory,
        ref STARTUPINFO startup, out PROCESS_INFORMATION info);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern int ResumeThread(IntPtr thread);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool CloseHandle(IntPtr handle);
    [DllImport("user32.dll")]
    static extern bool EnumWindows(EnumWindowsProc callback, IntPtr parameter);
    [DllImport("user32.dll")]
    static extern uint GetWindowThreadProcessId(IntPtr window, out uint processId);
    [DllImport("user32.dll")]
    static extern bool IsWindowVisible(IntPtr window);
    [DllImport("user32.dll", CharSet = CharSet.Unicode)]
    static extern int GetWindowText(IntPtr window, StringBuilder text, int length);
    [DllImport("user32.dll")]
    static extern int GetWindowTextLength(IntPtr window);

    const uint CREATE_SUSPENDED = 0x4;
    const uint CREATE_NO_WINDOW = 0x08000000;
    const uint KILL_ON_JOB_CLOSE = 0x2000;
    const int BASIC_PROCESS_ID_LIST = 3;
    const int EXTENDED_LIMIT_INFORMATION = 9;

    IntPtr handle;

    public T309Job()
    {
        handle = CreateJobObject(IntPtr.Zero, null);
        if (handle == IntPtr.Zero) throw new Win32Exception();
        // If the script itself is stopped, Windows closes the job and the processes it started.
        EXTENDED_LIMIT limit = new EXTENDED_LIMIT();
        limit.Basic.LimitFlags = KILL_ON_JOB_CLOSE;
        if (!SetInformationJobObject(handle, EXTENDED_LIMIT_INFORMATION, ref limit, Marshal.SizeOf(typeof(EXTENDED_LIMIT))))
            throw new Win32Exception();
    }

    // Starts the command line suspended, puts it in the job, and only then lets it run,
    // so nothing it starts can be outside the job.
    public int Start(string commandLine, string directory)
    {
        STARTUPINFO startup = new STARTUPINFO();
        startup.cb = Marshal.SizeOf(typeof(STARTUPINFO));
        PROCESS_INFORMATION info;
        if (!CreateProcess(null, new StringBuilder(commandLine), IntPtr.Zero, IntPtr.Zero, false,
                CREATE_SUSPENDED | CREATE_NO_WINDOW, IntPtr.Zero, directory, ref startup, out info))
            throw new Win32Exception();
        try
        {
            if (!AssignProcessToJobObject(handle, info.hProcess))
            {
                int error = Marshal.GetLastWin32Error();
                TerminateProcess(info.hProcess, 1);
                throw new Win32Exception(error);
            }
            ResumeThread(info.hThread);
            return info.dwProcessId;
        }
        finally
        {
            CloseHandle(info.hThread);
            CloseHandle(info.hProcess);
        }
    }

    // The processes of the job that are still running.
    public int[] ProcessIds()
    {
        if (handle == IntPtr.Zero) return new int[0];
        const int size = 8 + 8 * 1024;
        IntPtr buffer = Marshal.AllocHGlobal(size);
        try
        {
            if (!QueryInformationJobObject(handle, BASIC_PROCESS_ID_LIST, buffer, size, IntPtr.Zero))
                throw new Win32Exception();
            int count = Marshal.ReadInt32(buffer, 4);
            int[] ids = new int[count];
            for (int i = 0; i < count; i++) ids[i] = (int)Marshal.ReadIntPtr(buffer, 8 + i * IntPtr.Size).ToInt64();
            return ids;
        }
        finally
        {
            Marshal.FreeHGlobal(buffer);
        }
    }

    // Every visible window that has a title, and whether its process belongs to the job.
    public T309Window[] Windows()
    {
        HashSet<int> mine = new HashSet<int>(ProcessIds());
        List<T309Window> found = new List<T309Window>();
        EnumWindows(delegate (IntPtr window, IntPtr unused)
        {
            if (!IsWindowVisible(window)) return true;
            int length = GetWindowTextLength(window);
            if (length == 0) return true;
            StringBuilder text = new StringBuilder(length + 1);
            GetWindowText(window, text, text.Capacity);
            uint id;
            GetWindowThreadProcessId(window, out id);
            T309Window w = new T309Window();
            w.ProcessId = (int)id;
            w.InJob = mine.Contains((int)id);
            w.Title = text.ToString();
            found.Add(w);
            return true;
        }, IntPtr.Zero);
        return found.ToArray();
    }

    // Closes every process of the job and returns how many were still running.
    public int Close()
    {
        if (handle == IntPtr.Zero) return 0;
        int count = ProcessIds().Length;
        TerminateJobObject(handle, 1);
        CloseHandle(handle);
        handle = IntPtr.Zero;
        return count;
    }
}
'@
}

# Folder names from code points, so this file is plain ASCII and reads the same under any code page.
function Get-Name([int[]] $codePoints) { -join ($codePoints | ForEach-Object { [char]$_ }) }
$HebrewName = Get-Name 0x05DE, 0x05E9, 0x05D7, 0x05E7, 0x20, 0x05E9, 0x05E8, 0x05E7, 0x05D9, 0x05DD
$OtherName = Get-Name 0x0422, 0x0435, 0x0441, 0x0442, 0x5F, 0x03A9, 0x03BC, 0x03AD, 0x03B3, 0x03B1

$rows = New-Object System.Collections.Generic.List[object]
function Add-Row([string] $number, [string] $check, $outcome) {
    $rows.Add([pscustomobject]@{ Number = $number; Check = $check; Status = $outcome.Status; Result = $outcome.Text })
    Write-Host ("[{0}] {1}: {2}" -f $number, $check, $outcome.Text)
}

# Status is PASS, FAIL, EXPECTED (the known limit), NOT RUN, or INFO.
function New-Outcome([string] $status, [string] $text) { [pscustomobject]@{ Status = $status; Text = $text } }

function Get-JarOpenCommand {
    $choice = (Get-ItemProperty "HKCU:\Software\Microsoft\Windows\CurrentVersion\Explorer\FileExts\.jar\UserChoice" -ErrorAction SilentlyContinue).ProgId
    $progId = $choice
    if (-not $progId) { $progId = (Get-ItemProperty "Registry::HKEY_CLASSES_ROOT\.jar" -ErrorAction SilentlyContinue).'(default)' }
    if (-not $progId) { return "no program is set to open .jar files" }
    $command = (Get-ItemProperty "Registry::HKEY_CLASSES_ROOT\$progId\shell\open\command" -ErrorAction SilentlyContinue).'(default)'
    if (-not $command) { return "$progId (no open command found)" }
    return $command
}

# True if every letter of the text exists in the ANSI code page (no "?" and no look-alike substitute).
function Test-InAnsiCodePage([string] $text) {
    $encoding = [Text.Encoding]::GetEncoding($script:AnsiCodePage, [Text.EncoderFallback]::ExceptionFallback, [Text.DecoderFallback]::ExceptionFallback)
    try { $null = $encoding.GetBytes($text); return $true } catch { return $false }
}

# Starts the game with the command line, in a job of its own, and checks it.
function Test-Start([string] $commandLine, [string] $workingDirectory, [string] $jarFolder, [bool] $limitExpected) {
    $job = New-Object T309Job
    try {
        $open = @($job.Windows() | Where-Object { $_.Title -eq $GameTitle })
        if ($open.Count -gt 0) {
            return New-Outcome "NOT RUN" ("not run: a game window is already open (process {0}); close it and run the script again" -f $open[0].ProcessId)
        }
        $clock = [Diagnostics.Stopwatch]::StartNew()
        $null = $job.Start($commandLine, $workingDirectory)
        $game = $null
        $other = $null
        while ($clock.Elapsed.TotalSeconds -lt $TimeoutSeconds) {
            $windows = $job.Windows()
            $other = $windows | Where-Object { $_.InJob -and $_.Title -ne $GameTitle } | Select-Object -First 1
            if ($other) { break }
            $game = $windows | Where-Object { $_.InJob -and $_.Title -eq $GameTitle } | Select-Object -First 1
            if ($game) { break }
            $stray = $windows | Where-Object { -not $_.InJob -and $_.Title -eq $GameTitle } | Select-Object -First 1
            if ($stray) {
                return New-Outcome "FAIL" ("FAIL: the game window opened in process {0}, which this script did not start, so it was left running" -f $stray.ProcessId)
            }
            Start-Sleep -Milliseconds 25
        }
        # The time (NFR-01) ends here. The stability check below is not part of it.
        $seconds = $clock.Elapsed.TotalSeconds
        if ($other) {
            if ($limitExpected -and $other.Title -eq $LauncherTitle) {
                return New-Outcome "EXPECTED" ("FAIL, as expected (known limit): the window '{0}' opened instead of the game; the path has letters that code page {1} does not have" -f $other.Title, $script:AnsiCodePage)
            }
            return New-Outcome "FAIL" ("FAIL: a window titled '{0}' opened instead of the game" -f $other.Title)
        }
        if (-not $game) { return New-Outcome "FAIL" "FAIL: no window within $TimeoutSeconds s" }
        $opened = "the game window opened after {0:N2} s" -f $seconds

        try { $process = [Diagnostics.Process]::GetProcessById($game.ProcessId); $null = $process.Handle } catch { $process = $null }
        $stable = [Diagnostics.Stopwatch]::StartNew()
        while ($stable.Elapsed.TotalSeconds -lt $StableSeconds) {
            if ($null -eq $process -or $process.HasExited) {
                $exitCode = "unknown"
                if ($process) { $exitCode = $process.ExitCode }
                return New-Outcome "FAIL" ("FAIL: {0}, but the game closed {1:N1} s later (exit code {2})" -f $opened, $stable.Elapsed.TotalSeconds, $exitCode)
            }
            $other = $job.Windows() | Where-Object { $_.InJob -and $_.Title -ne $GameTitle } | Select-Object -First 1
            if ($other) {
                return New-Outcome "FAIL" ("FAIL: {0}, but {1:N1} s later a window titled '{2}' opened" -f $opened, $stable.Elapsed.TotalSeconds, $other.Title)
            }
            Start-Sleep -Milliseconds 100
        }
        if ($ExpectDatabase -and -not (Test-Path -LiteralPath (Join-Path $jarFolder "data\sharks.mv.db"))) {
            return New-Outcome "FAIL" ("FAIL: {0}, but data\sharks.mv.db was not created next to the JAR" -f $opened)
        }
        $note = ""
        if ($limitExpected) { $note = "; the known limit did not appear" }
        return New-Outcome "PASS" ("PASS: {0}; {1} s later it was still running, with no other window{2}" -f $opened, $StableSeconds, $note)
    } finally {
        $closed = $job.Close()
        Write-Host ("    closed {0} process(es) this check started" -f $closed)
        Start-Sleep -Milliseconds 300
    }
}

# Unzips the ZIP into <run folder>\<check>\<name> and returns the folder that holds the JAR.
function Expand-Release([string] $check, [string] $name) {
    $target = Join-Path (Join-Path $script:RunDir $check) $name
    Expand-Archive -LiteralPath $Zip -DestinationPath $target
    $jar = Get-ChildItem -LiteralPath $target -Recurse -Filter EducationalLudo.jar | Select-Object -First 1
    if (-not $jar) { throw "EducationalLudo.jar is not in $Zip" }
    return $jar.DirectoryName
}

$script:RunDir = Join-Path $WorkDir (Get-Date -Format "yyyyMMdd-HHmmss")
New-Item -ItemType Directory -Path $script:RunDir | Out-Null
$plainRunDir = $script:RunDir -notmatch '[^\x20-\x7E]'

# 0: the computer
$os = Get-CimInstance Win32_OperatingSystem
$codePages = Get-ItemProperty "HKLM:\SYSTEM\CurrentControlSet\Control\Nls\CodePage"
$script:AnsiCodePage = [int]$codePages.ACP
if (Get-Command java -ErrorAction SilentlyContinue) {
    $javaVersion = ((& cmd /c "java -version 2>&1") | Select-Object -First 1)
} else {
    $javaVersion = "java was not found (it is not on PATH)"
}
# A Hebrew Windows puts right-to-left marks before its name; they are left out.
$osName = $os.Caption.Replace([string][char]0x200E, "").Replace([string][char]0x200F, "").Trim()
$folderNote = ""
if (-not $plainRunDir) {
    $folderNote = " (WARNING: it has letters outside ASCII, so checks 2 and 3 are not run; run the script again with -WorkDir C:\sharks-t309)"
}
Add-Row "0" "Computer" (New-Outcome "INFO" ("{0} (build {1}); locale {2}; ANSI code page {3}; {4}; a .jar opens with: {5}; test folder: {6}{7}" -f `
    $osName, $os.BuildNumber, (Get-WinSystemLocale).Name, $codePages.ACP, $javaVersion, (Get-JarOpenCommand), $script:RunDir, $folderNote))

# 1: the ZIP is the published one
$Zip = (Resolve-Path -LiteralPath $Zip).Path
$actual = (Get-FileHash -LiteralPath $Zip -Algorithm SHA256).Hash.ToLowerInvariant()
$mismatch = $false
if (-not $Sha256) {
    Add-Row "1" "SHA-256 of the ZIP" (New-Outcome "INFO" "not compared (no -Sha256 given): $actual")
} elseif ($actual -eq $Sha256.Trim().ToLowerInvariant()) {
    Add-Row "1" "SHA-256 of the ZIP" (New-Outcome "PASS" "PASS: $actual")
} else {
    Add-Row "1" "SHA-256 of the ZIP" (New-Outcome "FAIL" "FAIL: $actual, published $Sha256")
    $mismatch = $true
}

# 2-4: the starts. Each one gets a newly unzipped folder.
$starts = @(
    @{ Number = "2"; Check = "Double-click the JAR, folder without Hebrew letters"; Folder = "plain"; RunBat = $false },
    @{ Number = "3"; Check = "run.bat, folder without Hebrew letters"; Folder = "plain"; RunBat = $true },
    @{ Number = "4a"; Check = "run.bat, folder '$HebrewName'"; Folder = $HebrewName; RunBat = $true },
    @{ Number = "4b"; Check = "Double-click the JAR, folder '$HebrewName'"; Folder = $HebrewName; RunBat = $false }
)
if ($OtherLetters) {
    $starts += @{ Number = "4c"; Check = "run.bat, folder '$OtherName' (letters code page $($codePages.ACP) does not have)"; Folder = $OtherName; RunBat = $true }
    $starts += @{ Number = "4d"; Check = "Double-click the JAR, folder '$OtherName'"; Folder = $OtherName; RunBat = $false }
}
$cmd = $env:ComSpec
foreach ($start in $starts) {
    if ($mismatch) {
        Add-Row $start.Number $start.Check (New-Outcome "NOT RUN" "not run: SHA-256 mismatch (row 1)")
        continue
    }
    if ($start.Folder -eq "plain" -and -not $plainRunDir) {
        Add-Row $start.Number $start.Check (New-Outcome "NOT RUN" "not run: the test folder has letters outside ASCII (row 0)")
        continue
    }
    $folder = Expand-Release $start.Number $start.Folder
    if ($start.RunBat) {
        # From another folder: run.bat must change into its own folder by itself.
        $outcome = Test-Start ('"{0}" /d /c ""{1}""' -f $cmd, (Join-Path $folder "run.bat")) $script:RunDir $folder $false
    } else {
        $jar = Join-Path $folder "EducationalLudo.jar"
        $outcome = Test-Start ('"{0}" /d /c start "" "{1}"' -f $cmd, $jar) $folder $folder (-not (Test-InAnsiCodePage $jar))
    }
    Add-Row $start.Number $start.Check $outcome
}

$table = @("| # | Check | Result ($(Get-Date -Format 'dd/MM/yyyy HH:mm')) |", "|---|---|---|")
foreach ($row in $rows) { $table += "| $($row.Number) | $($row.Check) | $($row.Result) |" }
$report = Join-Path $script:RunDir "t3_09_results.md"
[System.IO.File]::WriteAllLines($report, [string[]]$table, (New-Object System.Text.UTF8Encoding($true)))
Write-Host ""
$table | ForEach-Object { Write-Host $_ }
Write-Host ""
Write-Host "Saved to $report"

$bad = @($rows | Where-Object { $_.Status -eq "FAIL" -or $_.Status -eq "NOT RUN" })
if ($bad.Count -gt 0) {
    Write-Host ("{0} check(s) failed or were not run: exit code 1" -f $bad.Count)
    exit 1
}
Write-Host "Every check passed, or failed only as expected: exit code 0"
exit 0
