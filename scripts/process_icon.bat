@echo off
setlocal

echo Checking for Python...
python --version >nul 2>&1
if %errorlevel% neq 0 (
    echo Python is not installed or not in your PATH. 
    echo Please install Python from https://www.python.org/ and try again.
    pause
    exit /b
)

echo Installing dependencies (rembg, pillow)...
python -m pip install rembg pillow

echo Processing icon...
python scripts\process_icon.py

if %errorlevel% equ 0 (
    echo.
    echo Success! The new icon has been generated.
    echo Please restart your app to see the changes.
) else (
    echo.
    echo Processing failed. Please check the error message above.
)

pause
