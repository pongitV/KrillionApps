@echo off
setlocal
set "SCRIPT=%~dp0krillion-emu.ps1"

where pwsh >nul 2>nul
if %ERRORLEVEL%==0 (
    pwsh -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%" -Action menu
) else (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%" -Action menu
)
