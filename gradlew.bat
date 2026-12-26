@echo off
setlocal
set "APP_HOME=%~dp0"
set "GRADLE_VERSION=9.9.4"
set "GRADLE_SHA256=b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b"
if "%GRADLE_USER_HOME%"=="" set "GRADLE_USER_HOME=%USERPROFILE%\.gradle"
set "DIST_ROOT=%GRADLE_USER_HOME%\wrapper\dists\gradle-%GRADLE_VERSION%-bin\maylove-bootstrap"
set "ZIP=%DIST_ROOT%\gradle-%GRADLE_VERSION%-bin.zip"
set "GRADLE_BIN=%DIST_ROOT%\gradle-%GRADLE_VERSION%\bin\gradle.bat"
if not exist "%GRADLE_BIN%" (
  if not exist "%DIST_ROOT%" mkdir "%DIST_ROOT%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ErrorActionPreference='Stop'; $zip='%ZIP%'; $expected='%GRADLE_SHA256%';" ^
    "if ((Test-Path $zip) -and ((Get-FileHash $zip -Algorithm SHA256).Hash.ToLower() -ne $expected)) { Remove-Item $zip -Force };" ^
    "if (!(Test-Path $zip)) { $tmp=$zip+'.download'; Remove-Item $tmp -Force -ErrorAction SilentlyContinue; Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile $tmp; if ((Get-FileHash $tmp -Algorithm SHA256).Hash.ToLower() -ne $expected) { Remove-Item $tmp -Force; throw 'Gradle archive checksum mismatch' }; Move-Item $tmp $zip };" ^
    "Expand-Archive -Force $zip '%DIST_ROOT%'"
  if errorlevel 1 exit /b 1
)
if not exist "%GRADLE_BIN%" (
  echo Gradle extraction failed: "%GRADLE_BIN%" not found. 1>&2
  exit /b 1
)
call "%GRADLE_BIN%" -p "%APP_HOME%" %*
exit /b %ERRORLEVEL%
