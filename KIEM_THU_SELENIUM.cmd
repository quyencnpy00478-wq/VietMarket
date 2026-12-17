@echo off
cd /d "%~dp0"
call mvn -f e2e/pom.xml test
if errorlevel 1 echo ERROR: Check that the app is running on port 8081 and Chrome is installed.
pause
