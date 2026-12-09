@echo off
setlocal
pushd "%~dp0" || exit /b 1
title CampusFind

where javac >nul 2>&1
if errorlevel 1 (
  echo Java JDK 21 is required. Install it and reopen this window.
  goto failed
)

if not exist "lib" mkdir "lib"
set "JDBC=lib\sqlite-jdbc-3.54.1.0.jar"
set "SLF4JAPI=lib\slf4j-api-2.0.17.jar"
set "SLF4JSIMPLE=lib\slf4j-simple-2.0.17.jar"

if not exist "%JDBC%" (
  echo Downloading official Maven Central SQLite JDBC library...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.54.1.0/sqlite-jdbc-3.54.1.0.jar' -OutFile '%JDBC%'"
  if errorlevel 1 goto dependency_failed
)
if not exist "%SLF4JAPI%" (
  echo Downloading required SLF4J API...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar' -OutFile '%SLF4JAPI%'"
  if errorlevel 1 goto dependency_failed
)
if not exist "%SLF4JSIMPLE%" (
  echo Downloading required SLF4J binding...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/org/slf4j/slf4j-simple/2.0.17/slf4j-simple-2.0.17.jar' -OutFile '%SLF4JSIMPLE%'"
  if errorlevel 1 goto dependency_failed
)

if not exist "build\desktop" mkdir "build\desktop"
echo Compiling CampusFind...
javac -encoding UTF-8 -cp "lib/*" -d "build\desktop" "src\main\java\campusfind\CampusFind.java" "src\main\java\campusfind\LocalDatabase.java" "src\main\java\campusfind\CampusFindDesktop.java"
if errorlevel 1 goto failed

if /I "%~1"=="--prepare" (
  echo CampusFind is ready to run.
  popd
  exit /b 0
)

echo Launching CampusFind...
java -cp "build\desktop;lib/*" campusfind.CampusFindDesktop
if errorlevel 1 goto failed
popd
exit /b 0

:dependency_failed
echo.
echo Could not download a required library.
echo Check your internet connection or copy JDBC and SLF4J JAR files into the lib folder.
:failed
echo.
echo CampusFind could not start. Review the error above.
pause
popd
exit /b 1
