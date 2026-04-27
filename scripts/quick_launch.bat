@echo off
echo ========================================
echo    Quick Launch: Emulator + App
echo ========================================
echo.

set SDK_PATH=E:\Android\SDK
set AVD_NAME=Pixel
set EMULATOR=%SDK_PATH%\emulator\emulator.exe
set ADB=%SDK_PATH%\platform-tools\adb.exe

echo Starting emulator '%AVD_NAME%'...
start "" "%EMULATOR%" -avd %AVD_NAME%

echo Waiting for emulator to boot...
timeout /t 30 /nobreak >nul

echo Checking device status...
"%ADB%" wait-for-device

echo Building and installing app...
cd /d "e:\gold\GoldSMith Pro v24\android"
call gradlew.bat installDebug

echo Launching app...
"%ADB%" shell am start -n com.alloymaster.goldsmithpro/.SplashScreenActivity

echo.
echo ========================================
echo App is running on emulator!
echo ========================================
pause
