@echo off
rem Compiles main sources + standalone test suite and runs ProjectTestRunner (Windows).
cd /d "%~dp0"
set "JAVAC=javac"
set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" (
    set "JAVAC=%JAVA_HOME%\bin\javac.exe"
    set "JAVA=%JAVA_HOME%\bin\java.exe"
) else for /d %%D in ("C:\Program Files\Java\jdk*") do if exist "%%D\bin\javac.exe" (
    set "JAVAC=%%D\bin\javac.exe"
    set "JAVA=%%D\bin\java.exe"
)
if not exist bin mkdir bin
if not exist bin-test mkdir bin-test
dir /s /b src\*.java > sources.txt
"%JAVAC%" -d bin -cp "lib\h2.jar" @sources.txt
if errorlevel 1 (
    del sources.txt
    exit /b 1
)
del sources.txt
dir /s /b test\*.java > test-sources.txt
"%JAVAC%" -d bin-test -cp "bin;lib\h2.jar" @test-sources.txt
if errorlevel 1 (
    del test-sources.txt
    exit /b 1
)
del test-sources.txt
"%JAVA%" -cp "bin;bin-test;lib\h2.jar" com.insurex.ProjectTestRunner
