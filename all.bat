@echo off
setlocal

call "%~dp0ktlint.bat" %*
if errorlevel 1 exit /b %ERRORLEVEL%

call "%~dp0architecture.bat" %*
if errorlevel 1 exit /b %ERRORLEVEL%

call "%~dp0build.bat" %*
if errorlevel 1 exit /b %ERRORLEVEL%

call "%~dp0coverage.bat" %*
if errorlevel 1 exit /b %ERRORLEVEL%

call "%~dp0detekt.bat" %*
if errorlevel 1 exit /b %ERRORLEVEL%

call "%~dp0dokka.bat" %*
if errorlevel 1 exit /b %ERRORLEVEL%

exit /b 0
