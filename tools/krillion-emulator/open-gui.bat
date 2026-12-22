@echo off
setlocal
set "SCRIPT=%~dp0krillion-emu-gui.ps1"

where pwsh >nul 2>nul
if %ERRORLEVEL%==0 (
    start "" pwsh -STA -WindowStyle Hidden -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%"
) else (
    start "" powershell -STA -WindowStyle Hidden -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%"
)
