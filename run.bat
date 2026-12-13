@echo off
rem Compiles and runs InsureX (Windows). Double-click this file or run it from the terminal.
cd /d "%~dp0"
if not exist bin mkdir bin
dir /s /b src\*.java > sources.txt
javac -d bin -cp "lib\h2.jar" @sources.txt
if errorlevel 1 (
    echo.
    echo Compilation failed. Read the error above.
    del sources.txt
    pause
    exit /b 1
)
del sources.txt
java -cp "bin;lib\h2.jar" com.insurex.Main
