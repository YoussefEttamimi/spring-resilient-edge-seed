@REM Maven Wrapper for Windows
@echo off

set SCRIPT_DIR=%~dp0
set PROPERTIES_FILE=%SCRIPT_DIR%.mvn\wrapper\maven-wrapper.properties

for /f "tokens=2 delims==" %%i in ('findstr "distributionUrl" "%PROPERTIES_FILE%"') do set DISTRIBUTION_URL=%%i

for %%i in ("%DISTRIBUTION_URL%") do set MAVEN_BASE_NAME=%%~ni
set MAVEN_DISTRIB_DIR=%USERPROFILE%\.m2\wrapper\dists\%MAVEN_BASE_NAME%
set MAVEN_HOME=%MAVEN_DISTRIB_DIR%\%MAVEN_BASE_NAME%

if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
  echo Downloading Maven: %DISTRIBUTION_URL%
  if not exist "%MAVEN_DISTRIB_DIR%" mkdir "%MAVEN_DISTRIB_DIR%"
  powershell -Command "Invoke-WebRequest -Uri '%DISTRIBUTION_URL%' -OutFile '%MAVEN_DISTRIB_DIR%\_download.zip'"
  powershell -Command "Expand-Archive -Path '%MAVEN_DISTRIB_DIR%\_download.zip' -DestinationPath '%MAVEN_DISTRIB_DIR%'"
  del "%MAVEN_DISTRIB_DIR%\_download.zip"
  for /d %%d in ("%MAVEN_DISTRIB_DIR%\apache-maven-*") do set MAVEN_HOME=%%d
)

"%MAVEN_HOME%\bin\mvn.cmd" -f "%SCRIPT_DIR%pom.xml" %*
