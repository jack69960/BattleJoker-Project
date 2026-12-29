@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\BattleJokernew"
set "JFX=javafx-sdk-25.0.4\lib"
title Battle Joker SCOREBOARD (multicast)

echo ==========================================
echo   Battle Joker - Multicast Scoreboard
echo ==========================================
echo.

if not exist "out\production\BattleJoker\MulticastScoreboard.class" goto build
goto run

:build
echo [1/2] Compiling client side (first time only) ...
javac -encoding UTF-8 --module-path "%JFX%" --add-modules javafx.controls,javafx.fxml -d "out\production\BattleJoker" src\*.java
if errorlevel 1 goto fail
copy /y "src\*.fxml" "out\production\BattleJoker\" >nul
echo       Compiled.
echo.

:run
echo [2/2] Starting multicast scoreboard ...
echo       It refreshes by itself every few seconds.
start "" javaw --module-path "%JFX%" --add-modules javafx.controls,javafx.fxml -cp "out\production\BattleJoker" MulticastScoreboard
timeout /t 4 >nul
exit /b 0

:fail
echo.
echo [ERROR] Compile failed. Read the red text above.
pause
exit /b 1
