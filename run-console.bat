@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "out\com\exam\Main.class" (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1"
    if errorlevel 1 (
        pause
        exit /b 1
    )
)
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "out" com.exam.Main --console %*
if errorlevel 1 pause
