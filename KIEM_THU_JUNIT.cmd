@echo off
cd /d "%~dp0"
call mvn test
if errorlevel 1 echo ERROR: Read the messages above.
pause
