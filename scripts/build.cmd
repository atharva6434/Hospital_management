@echo off
setlocal enabledelayedexpansion
set "ROOT=%~dp0.."
set "OUT=%ROOT%\out\main"
if not exist "%OUT%" mkdir "%OUT%"

set "JAVAC=javac"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC=%JAVA_HOME%\bin\javac.exe"
if "%JAVAC%"=="javac" if exist "C:\Program Files\Java\jdk-17\bin\javac.exe" set "JAVAC=C:\Program Files\Java\jdk-17\bin\javac.exe"

set "DRIVER="
for %%F in ("%ROOT%\lib\mysql-connector*.jar") do set "DRIVER=%%~fF"
if "%DRIVER%"=="" (
    if exist "%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar" (
        set "DRIVER=%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar"
    )
)

set "SRC_LIST=%ROOT%\out\main_sources.txt"
type nul > "%SRC_LIST%"
for /f "delims=" %%F in ('dir /s /b "%ROOT%\src\main\java\*.java"') do (
    set "LINE=%%F"
    set "LINE=!LINE:\=/!"
    echo "!LINE!">> "%SRC_LIST%"
)

if "%DRIVER%"=="" (
    "%JAVAC%" -encoding UTF-8 -d "%OUT%" @"%SRC_LIST%"
) else (
    "%JAVAC%" -encoding UTF-8 -cp "%DRIVER%" -d "%OUT%" @"%SRC_LIST%"
)
if errorlevel 1 exit /b 1
echo Build succeeded: %OUT%
