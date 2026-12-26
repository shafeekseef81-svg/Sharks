@echo off
rem Builds EducationalLudo.jar from src\ (Model, View, View\components, View\ocean, View\audio, Controller),
rem the pictures (assets\images, res\) and the sounds (resources\).
rem Needs a JDK 17 or later; no internet connection. Uses only relative paths, so it also works
rem from folders whose names contain Hebrew letters.
rem A new package must be added to the javac line below (owner: Rakan, SM).
rem The JAR is a "fat JAR" (T3-07, NFR-10): it also contains the H2 database engine from lib\, so
rem java -jar EducationalLudo.jar runs from a folder that has only the JAR. The pictures in assets\images are
rem packed too, under the same path.
setlocal
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 goto nojdk
set H2=lib\h2-2.5.252.jar
if not exist %H2% goto noh2

if exist build\classes rmdir /s /q build\classes
if exist build\h2 rmdir /s /q build\h2
mkdir build\classes
mkdir build\h2

echo Compiling the sources...
javac --release 17 -encoding UTF-8 -cp %H2% -d build\classes src\Model\*.java src\View\*.java src\View\components\*.java src\View\ocean\*.java src\View\audio\*.java src\Controller\*.java
if errorlevel 1 goto failed

echo Adding the pictures...
mkdir build\classes\assets\images
copy /y assets\images\*.* build\classes\assets\images >nul
if errorlevel 1 goto failed
rem The packed images (res\) go into the JAR beside the classes.
xcopy res build\classes /e /i /q /y >nul
if errorlevel 1 goto failed
rem B22: the sounds (resources\audio) go next to the classes, so the tests and the JAR find them as /audio/...
if not exist resources goto nosounds
echo Adding the sounds...
xcopy /e /i /q /y resources build\classes >nul
if errorlevel 1 goto failed
:nosounds

echo Adding the H2 database engine...
pushd build\h2
jar --extract --file ..\..\%H2%
if errorlevel 1 (
    popd
    goto failed
)
popd
rem H2's own manifest is replaced by ours; H2 is not signed, but signature files would break a merged JAR.
del /q build\h2\META-INF\MANIFEST.MF build\h2\META-INF\*.SF build\h2\META-INF\*.RSA build\h2\META-INF\*.DSA build\h2\META-INF\*.EC 2>nul
> build\manifest.txt echo Main-Class: Controller.Main
>> build\manifest.txt echo Multi-Release: true

echo Packaging EducationalLudo.jar...
jar --create --file EducationalLudo.jar --manifest build\manifest.txt -C build\classes . -C build\h2 .
if errorlevel 1 goto failed

echo Done: EducationalLudo.jar
exit /b 0

:nojdk
echo [ERROR] javac was not found.
echo Install a Java Development Kit 17 or later, for example Eclipse Temurin, then run build.bat again.
exit /b 1

:noh2
echo [ERROR] %H2% is missing. See lib\README.md.
exit /b 1

:failed
echo [ERROR] The build failed. See the messages above.
exit /b 1
