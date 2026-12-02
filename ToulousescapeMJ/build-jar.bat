@echo off
rem Construit le JAR de livraison (executable, dependances incluses).
rem Usage : build-jar.bat <version>    ex. build-jar.bat 32  ->  ..\toulousescape_v32.jar
rem Compile en Java 17 : les postes de prod ont Java 17 ou plus.
setlocal
if "%~1"=="" (
    echo Usage : build-jar.bat ^<version^>
    exit /b 1
)
cd /d "%~dp0"
set OUT=..\toulousescape_v%~1.jar

if exist build rmdir /s /q build
mkdir build\classes

rem 1. Compilation (sources en Cp1252 jusqu'a la tache 0.2 de la roadmap)
dir /s /b src\*.java > build\sources.txt
javac --release 17 -encoding Cp1252 -nowarn -cp "libs/*" -d build\classes @build\sources.txt
if errorlevel 1 goto erreur

rem 2. Dependances extraites dans le JAR (sauf sources, javadoc et tests)
pushd build\classes
for %%J in (..\..\libs\*.jar) do (
    echo %%~nJ | findstr /i "sources javadoc junit" >nul || jar xf "%%J"
)
if exist META-INF\MANIFEST.MF del /q META-INF\MANIFEST.MF
popd

rem 3. Creation du JAR
if exist "%OUT%" del /q "%OUT%"
jar --create --file "%OUT%" --main-class fr.toulousescape.Main -C build\classes .
if errorlevel 1 goto erreur

rmdir /s /q build
echo JAR cree : %OUT%
exit /b 0

:erreur
echo ECHEC de la construction du JAR.
exit /b 1
