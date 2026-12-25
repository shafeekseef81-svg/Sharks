# Bonus B17: opens the results screen of an automatically played match, ready for "Watch Replay".
# Compiles into a temporary folder; nothing is written to the project or to data/.
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
$out = Join-Path $env:TEMP 'ludo-replay-demo-classes'
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory $out | Out-Null
javac --release 17 -encoding UTF-8 -cp lib\h2-2.5.252.jar -sourcepath "src;test" -d $out tools\demo\ReplayDemo.java
if ($LASTEXITCODE -ne 0) { throw 'The demo did not compile.' }
java -cp "$out;lib\h2-2.5.252.jar" Controller.ReplayDemo @args
exit $LASTEXITCODE
