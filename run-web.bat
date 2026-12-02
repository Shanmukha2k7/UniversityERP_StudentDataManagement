@echo off
REM Compiles and starts the pure-Java localhost web portal at http://localhost:8080/
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo Compilation failed.
    del sources.txt
    pause
    exit /b 1
)
del sources.txt
start http://localhost:8080/
java -cp out erp.web.WebPortalServer 8080
