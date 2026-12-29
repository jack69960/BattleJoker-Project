@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\BattleJokernew"
set "JFX=javafx-sdk-25.0.4\lib"
title Battle Joker CLIENT launcher

echo ==========================================
echo   Battle Joker - CLIENT launcher
echo ==========================================
echo.

if not exist "out\production\BattleJoker\BattleJoker.class" goto build
goto run

:build
echo [1/2] Compiling client (first time only) ...
javac -encoding UTF-8 --module-path "%JFX%" --add-modules javafx.controls,javafx.fxml -d "out\production\BattleJoker" src\*.java
if errorlevel 1 goto fail
copy /y "src\*.fxml" "out\production\BattleJoker\" >nul
echo       Compiled.
echo.

:run
echo [2/2] Starting client ...
start "" javaw --module-path "%JFX%" --add-modules javafx.controls,javafx.fxml -cp "out\production\BattleJoker" BattleJoker
echo.
echo A window "Battle Joker" should appear in a few seconds.
echo Double-click this file again for the 2nd / 3rd / 4th player.
echo.
timeout /t 4 >nul
exit /b 0

:fail
echo.
echo [ERROR] Compile failed. Read the red text above.
pause
exit /b 1
