@echo off
setlocal
pushd "%~dp0"
if errorlevel 1 exit /b 1

call powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stage-dev.ps1"
set "RESULT=%ERRORLEVEL%"

popd
exit /b %RESULT%
