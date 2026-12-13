@echo off
rem Compiles and runs InsureX (Windows). Double-click this file or run it from the terminal.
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
dir /s /b src\*.java > sources.txt
"%JAVAC%" -d bin -cp "lib\h2.jar" @sources.txt
if errorlevel 1 (
    echo.
    echo Compilation failed. Read the error above.
    del sources.txt
    pause
    exit /b 1
)
del sources.txt
"%JAVA%" -cp "bin;lib\h2.jar" com.insurex.Main
