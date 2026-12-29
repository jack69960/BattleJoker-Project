@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\JokerServer"

title Battle Joker SERVER - keep this window open
echo ==========================================
echo   Battle Joker - SERVER
echo ==========================================
echo.

if not exist "out\production\JokerServer\JokerServer.class" goto build
goto run

:build
echo [1/2] Compiling server (first time only) ...
javac -encoding UTF-8 -cp "lib\*" -d "out\production\JokerServer" src\*.java
if errorlevel 1 goto fail
echo       Compiled.
echo.

:run
echo [2/2] Starting server ... TCP port 15556
echo       DO NOT close this window while playing.
echo       Close it to stop the server.
echo.
java -cp "out\production\JokerServer;lib\*" JokerServer
echo.
echo Server stopped.
pause
exit /b 0

:fail
echo.
echo [ERROR] Compile failed.
echo         Read the red text above, or build once in IntelliJ.
pause
exit /b 1
