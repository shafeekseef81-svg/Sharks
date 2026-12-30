@echo off
rem Builds the game, compiles the JUnit 5 tests in test\ and runs them.
rem Exit code 0 = all tests passed. JUnit (lib\) is used only for tests; it is not packed into the JAR.
rem The H2 driver (lib\, packed into the JAR by build.bat) is on the class path of the tests too (T3-07).
rem Every test package must be listed on the javac line below, as in build.bat (owner: Rakan, SM).
setlocal
cd /d "%~dp0"

call "%~dp0build.bat"
if errorlevel 1 exit /b 1

set JUNIT=lib\junit-platform-console-standalone-1.10.2.jar
set H2=lib\h2-2.5.252.jar
if not exist %JUNIT% goto nojunit

if exist build\test-classes rmdir /s /q build\test-classes
mkdir build\test-classes

echo Compiling the tests...
javac --release 17 -encoding UTF-8 -d build\test-classes -cp "build\classes;%H2%;%JUNIT%" test\Model\*.java test\View\*.java test\View\components\*.java test\View\audio\*.java test\Controller\*.java test\Architecture\*.java
if errorlevel 1 goto failed

echo Running the tests...
java -jar %JUNIT% execute --class-path "build\classes;build\test-classes;%H2%" --scan-class-path --disable-banner --details=tree
if errorlevel 1 goto failed
exit /b 0

:nojunit
echo [ERROR] %JUNIT% is missing. See README.md, section "Tests".
exit /b 1

:failed
echo [ERROR] Tests failed or did not compile. See the messages above.
exit /b 1
