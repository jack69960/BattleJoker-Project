@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0.."

echo ==========================================
echo   Battle Joker - Environment Check
echo ==========================================
echo.

where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java not found.
    echo         Install JDK 25 from https://adoptium.net/
    echo         During setup, tick "Add to PATH".
) else (
    echo [OK] Java:
    java -version 2>&1 | findstr /i "version"
)

where javac >nul 2>nul
if errorlevel 1 (
    echo [WARN] javac not found. You must build once in IntelliJ.
) else (
    echo [OK] javac found.
)

echo.
if exist "JokerServer\lib\sqlite-jdbc-3.45.2.0.jar" (echo [OK] server lib: sqlite-jdbc) else (echo [ERROR] missing JokerServer\lib\sqlite-jdbc-*.jar)
if exist "JokerServer\lib\slf4j-api-1.7.36.jar"     (echo [OK] server lib: slf4j)      else (echo [ERROR] missing JokerServer\lib\slf4j-api-*.jar)
if exist "BattleJokernew\javafx-sdk-25.0.4\lib\javafx.controls.jar" (echo [OK] JavaFX SDK) else (echo [ERROR] missing BattleJokernew\javafx-sdk-25.0.4)
if exist "BattleJokernew\images\bg.png" (echo [OK] card images) else (echo [ERROR] missing BattleJokernew\images)
if exist "JokerServer\out\production\JokerServer\JokerServer.class" (echo [OK] server compiled) else (echo [INFO] server not compiled yet - script 1 will compile it)
if exist "BattleJokernew\out\production\BattleJoker\BattleJoker.class" (echo [OK] client compiled) else (echo [INFO] client not compiled yet - script 2 will compile it)
if exist "JokerServer\data" (echo [OK] server data folder) else (echo [INFO] server data folder is created on first run)

echo.
echo Local IPv4 addresses (use one of these on the OTHER computers):
powershell -NoProfile -Command "Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' } | ForEach-Object { '   ' + $_.IPAddress + '    (' + $_.InterfaceAlias + ')' }"
echo.
echo   ^>^> Pick the one next to WLAN / Ethernet.
echo   ^>^> Ignore Tailscale, vEthernet, VirtualBox and 169.254.x.x.

echo.
echo All lines [OK]? Then double-click: 1-start-server.bat
echo.
pause
