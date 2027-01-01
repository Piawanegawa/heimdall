@echo off
setlocal
pushd "%~dp0"
if errorlevel 1 exit /b 1

call "%~dp0gradlew.bat" architectureTest %*
set "RESULT=%ERRORLEVEL%"

popd
exit /b %RESULT%
