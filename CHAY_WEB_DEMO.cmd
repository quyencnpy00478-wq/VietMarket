@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0chay_vietmarket_mysql_moi.ps1" -Demo
if errorlevel 1 echo ERROR: Read the messages above.
pause
