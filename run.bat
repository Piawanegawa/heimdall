@echo off
setlocal
pushd "%~dp0"
if errorlevel 1 exit /b 1

call powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stage-dev.ps1"
if errorlevel 1 goto :build_failed

call "%LOCALAPPDATA%\Heimdall\start-heimdall.cmd"
set "RESULT=%ERRORLEVEL%"

popd
exit /b %RESULT%

:build_failed
set "RESULT=%ERRORLEVEL%"
popd
exit /b %RESULT%
