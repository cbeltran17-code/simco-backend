@echo off
rem Lanzador minimo: descarga Maven en %USERPROFILE%\.m2\wrapper la primera vez y lo ejecuta.
setlocal
set "VERSION=3.9.11"
set "BASE=%USERPROFILE%\.m2\wrapper\dists\simco"
set "MVN=%BASE%\apache-maven-%VERSION%\bin\mvn.cmd"
if exist "%MVN%" goto run
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; New-Item -ItemType Directory -Force '%BASE%' | Out-Null; Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%VERSION%/apache-maven-%VERSION%-bin.zip' -OutFile '%BASE%\maven.zip'; Expand-Archive -Force '%BASE%\maven.zip' '%BASE%'"
if errorlevel 1 exit /b 1
:run
"%MVN%" -f "%~dp0pom.xml" %*
