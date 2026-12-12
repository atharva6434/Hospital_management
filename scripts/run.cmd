@echo off
setlocal
set "ROOT=%~dp0.."
call "%~dp0build.cmd"
if errorlevel 1 exit /b 1

set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if "%JAVA%"=="java" if exist "C:\Program Files\Java\jdk-17\bin\java.exe" set "JAVA=C:\Program Files\Java\jdk-17\bin\java.exe"

set "DRIVER="
for %%F in ("%ROOT%\lib\mysql-connector*.jar") do set "DRIVER=%%~fF"
if "%DRIVER%"=="" (
    set "DRIVER=%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar"
)

pushd "%ROOT%"
"%JAVA%" -cp "%ROOT%\out\main;%DRIVER%" com.hospital.ui.Main %*
set "EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %EXIT_CODE%
