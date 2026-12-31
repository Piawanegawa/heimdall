@echo off
setlocal
pushd "%~dp0"
if errorlevel 1 exit /b 1

call "%~dp0gradlew.bat" installDist
if errorlevel 1 goto :build_failed

call "%~dp0build\install\heimdall\bin\heimdall.bat"
set "RESULT=%ERRORLEVEL%"

popd
exit /b %RESULT%

:build_failed
set "RESULT=%ERRORLEVEL%"
popd
exit /b %RESULT%
