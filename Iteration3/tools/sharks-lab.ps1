# Bonus B19: lets the game play itself many thousands of times and writes docs\SHARKS_LAB.md.
# Compiles into a temporary folder; nothing else in the project and nothing in data\ is written.
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $out = Join-Path $env:TEMP 'ludo-sharks-lab-classes'
    if (Test-Path $out) { Remove-Item -Recurse -Force $out }
    New-Item -ItemType Directory $out | Out-Null
    javac --release 17 -encoding UTF-8 -cp lib\h2-2.5.252.jar -sourcepath "src;test" -d $out tools\lab\SharksLab.java
    if ($LASTEXITCODE -ne 0) { throw 'The lab did not compile.' }
    java -cp "$out;lib\h2-2.5.252.jar" Model.SharksLab @args
    $code = $LASTEXITCODE
}
finally { Pop-Location }
exit $code
