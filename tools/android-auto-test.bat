@echo off
setlocal
REM ---------------------------------------------------------------
REM  FoDrive - Android Auto Testbildschirm (Desktop Head Unit)
REM  Voraussetzungen am Handy:
REM   1. USB-Debugging aktiv, Handy per USB verbunden
REM   2. Android Auto > Einstellungen > 10x auf "Version" tippen (Entwicklermodus)
REM   3. Android Auto > Menue (3 Punkte) > "Head Unit Server starten"
REM ---------------------------------------------------------------
set SDK=C:\Users\f.fuehring\AndroidDev\sdk
set ADB=%SDK%\platform-tools\adb.exe
set DHU=%SDK%\extras\google\auto\desktop-head-unit.exe

echo Suche Handy...
"%ADB%" wait-for-device
for /f "tokens=1" %%d in ('"%ADB%" devices ^| findstr /r /c:"device$"') do set DEVICE=%%d
echo Verbunden mit: %DEVICE%

echo Leite Port 5277 weiter...
"%ADB%" forward tcp:5277 tcp:5277
if errorlevel 1 (
  echo Portweiterleitung fehlgeschlagen.
  pause
  exit /b 1
)

echo Starte Desktop Head Unit...
echo (Falls sich nichts tut: In Android Auto "Head Unit Server starten" pruefen)
"%DHU%" -c "C:\Users\f.fuehring\Desktop\fodrive\tools\dhu-fodrive.ini"
endlocal
