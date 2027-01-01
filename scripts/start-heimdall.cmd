@echo off
setlocal
set "HEIMDALL_ROOT=%~dp0"
set "HEIMDALL_VERSION="

if not exist "%HEIMDALL_ROOT%current.txt" (
    echo Heimdall is not staged. Run scripts\stage-dev.ps1 first. 1>&2
    exit /b 1
)

set /p "HEIMDALL_VERSION="<"%HEIMDALL_ROOT%current.txt"
if not defined HEIMDALL_VERSION (
    echo The staged Heimdall version pointer is empty. Run scripts\stage-dev.ps1 again. 1>&2
    exit /b 1
)

set "HEIMDALL_LAUNCHER=%HEIMDALL_ROOT%versions\%HEIMDALL_VERSION%\bin\heimdall.bat"
if not exist "%HEIMDALL_LAUNCHER%" (
    echo The staged Heimdall launcher is missing. Run scripts\stage-dev.ps1 again. 1>&2
    exit /b 1
)

call "%HEIMDALL_LAUNCHER%"
exit /b %ERRORLEVEL%
