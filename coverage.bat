@echo off
setlocal
pushd "%~dp0"
if errorlevel 1 exit /b 1

call "%~dp0gradlew.bat" test jacocoTestReport jacocoTestCoverageVerification %*
set "RESULT=%ERRORLEVEL%"

popd
exit /b %RESULT%
