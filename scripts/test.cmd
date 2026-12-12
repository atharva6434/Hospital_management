@echo off
setlocal enabledelayedexpansion
set "ROOT=%~dp0.."
call "%~dp0build.cmd"
if errorlevel 1 exit /b 1

set "JAVA=java"
set "JAVAC=javac"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    set "JAVA=%JAVA_HOME%\bin\java.exe"
    set "JAVAC=%JAVA_HOME%\bin\javac.exe"
)
if "%JAVA%"=="java" if exist "C:\Program Files\Java\jdk-17\bin\java.exe" (
    set "JAVA=C:\Program Files\Java\jdk-17\bin\java.exe"
    set "JAVAC=C:\Program Files\Java\jdk-17\bin\javac.exe"
)

set "TEST_OUT=%ROOT%\out\test"
if not exist "%TEST_OUT%" mkdir "%TEST_OUT%"

set "JUNIT_JAR=%USERPROFILE%\.m2\repository\junit\junit\4.13.1\junit-4.13.1.jar"
set "HAMCREST_JAR=%USERPROFILE%\.m2\repository\org\hamcrest\hamcrest-core\1.3\hamcrest-core-1.3.jar"
set "CP=%ROOT%\out\main;%TEST_OUT%;%JUNIT_JAR%;%HAMCREST_JAR%"

set "TEST_LIST=%ROOT%\out\test_sources.txt"
type nul > "%TEST_LIST%"
for /f "delims=" %%F in ('dir /s /b "%ROOT%\src\test\java\*.java"') do (
    set "LINE=%%F"
    set "LINE=!LINE:\=/!"
    echo "!LINE!">> "%TEST_LIST%"
)

"%JAVAC%" -encoding UTF-8 -cp "%CP%" -d "%TEST_OUT%" @"%TEST_LIST%"
if errorlevel 1 exit /b 1

pushd "%ROOT%"
"%JAVA%" -cp "%CP%" org.junit.runner.JUnitCore com.hospital.ValidationUtilsTest com.hospital.SqlScriptRunnerTest com.hospital.HospitalServicesTest
set "EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %EXIT_CODE%
