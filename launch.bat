@echo off
color 0a
echo ========================================
echo    Fast Build and Deploy (Android)
echo    GoldSmith SuperPro
echo ========================================
echo.

set "ADB=E:\Android\SDK\platform-tools\adb.exe"
set "EMULATOR=E:\Android\SDK\emulator\emulator.exe"
set "AVD_NAME=Pixel"
set "SCRIPT_DIR=%~dp0"
set "LOCAL_JDK_DIR=%SCRIPT_DIR%android\.jdks\jdk-17"

:: ---- Auto-Provision JDK 17 to bypass Java 25 issues ----
if exist "%LOCAL_JDK_DIR%\bin\java.exe" goto :jdk_ready

echo [0/4] System JDK is incompatible. Downloading portable JDK 17...
if not exist "%SCRIPT_DIR%android\.jdks" mkdir "%SCRIPT_DIR%android\.jdks"

powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile '%SCRIPT_DIR%android\.jdks\jdk17.zip'"

echo [0/4] Extracting JDK 17 (this may take a minute)...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -Path '%SCRIPT_DIR%android\.jdks\jdk17.zip' -DestinationPath '%SCRIPT_DIR%android\.jdks\extracted' -Force"

:: The zip contains a nested folder. Move it to our target directory.
for /d %%I in ("%SCRIPT_DIR%android\.jdks\extracted\*") do move "%%I" "%LOCAL_JDK_DIR%" >nul
rmdir "%SCRIPT_DIR%android\.jdks\extracted" 2>nul
del "%SCRIPT_DIR%android\.jdks\jdk17.zip" 2>nul
echo [0/4] JDK 17 configured successfully.
echo.

:jdk_ready
set "JAVA_HOME=%LOCAL_JDK_DIR%"
set "PATH=%JAVA_HOME%\bin;%PATH%"
:: --------------------------------------------------------

:: ---- Step 1: Start Emulator if not running ----
echo [1/4] Checking for running emulator...
"%ADB%" start-server >nul 2>&1

:: Check if any device/emulator is already connected
"%ADB%" devices | findstr /R "emulator device$" >nul 2>&1
if %errorlevel%==0 (
    echo       Emulator already running.
) else (
    echo       No emulator detected. Starting %AVD_NAME%...
    start "" "%EMULATOR%" -avd %AVD_NAME% -no-snapshot-load
    echo       Waiting for emulator to come online...
    "%ADB%" wait-for-device
    echo       Waiting for boot to complete...
    :wait_boot
    "%ADB%" shell getprop sys.boot_completed 2>nul | findstr "1" >nul 2>&1
    if %errorlevel% neq 0 (
        timeout /t 2 /nobreak >nul
        goto :wait_boot
    )
    echo       Emulator booted successfully!
)
echo.

:: ---- Step 2: Build and Install ----
cd /d "%SCRIPT_DIR%android"

echo [2/4] Building and installing APK using JDK 17...
call gradlew.bat installDebug

echo.
echo [3/4] Verifying device connection...
"%ADB%" wait-for-device

echo.
echo [4/4] Launching application...
"%ADB%" shell am start -n com.alloymaster.goldsmithpro/.SplashScreenActivity

echo.
echo ========================================
echo    GoldSmith SuperPro launched!
echo ========================================
pause

