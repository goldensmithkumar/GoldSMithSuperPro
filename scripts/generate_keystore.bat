@echo off
echo ========================================
echo    Keystore Generation for Release
echo ========================================
echo.
echo This will create a keystore for signing your app.
echo Please provide the requested information:
echo.

set KEYSTORE_FILE=release-keystore.jks
set KEY_ALIAS=alloymasterpro-key

echo Generating keystore...
echo.
echo IMPORTANT: Remember your passwords - you'll need them!
echo.

keytool -genkey -v -keystore android\app\%KEYSTORE_FILE% -alias %KEY_ALIAS% -keyalg RSA -keysize 2048 -validity 10000

if %errorlevel% equ 0 (
    echo.
    echo ========================================
    echo SUCCESS! Keystore created.
    echo ========================================
    echo.
    echo Location: android\app\%KEYSTORE_FILE%
    echo Alias: %KEY_ALIAS%
    echo.
    echo NEXT STEPS:
    echo 1. Update android\app\build.gradle with your keystore details
    echo 2. NEVER commit your keystore to version control!
    echo 3. Keep a backup of your keystore file in a safe place
    echo.
) else (
    echo.
    echo ERROR: Keystore generation failed.
    echo Make sure you have Java JDK installed.
)

pause
