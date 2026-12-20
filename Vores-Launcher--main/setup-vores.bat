@echo off
setlocal
cd /d "%~dp0"
echo [VORES] Checking required source modules...
where git >nul 2>nul
if errorlevel 1 (
  echo ERROR: Git is required. Install Git for Windows, then run this file again.
  pause
  exit /b 1
)

call :clone "https://github.com/MobileGL-Dev/MobileGlues.git" "MobileGlues" "dev-es"
if errorlevel 1 goto :fail
call :clone "https://github.com/libsdl-org/SDL.git" "app_pojavlauncher\src\main\jni\SDL" "main"
if errorlevel 1 goto :fail
call :clone "https://github.com/libsdl-org/sdl2-compat.git" "app_pojavlauncher\src\main\jni\sdl2-compat" "main"
if errorlevel 1 goto :fail
call :clone "https://github.com/AngelAuraMC/MioLibPatcher.git" "MioLibPatcher" ""
if errorlevel 1 goto :fail
call :clone "https://github.com/alexytomi/androidnsbypass.git" "androidnsbypass" ""
if errorlevel 1 goto :fail

echo.
if not exist "app_pojavlauncher\src\main\assets\components\jre\*" (
  echo [WARN] No bundled Java runtime detected. APK may build, but Minecraft will not launch until a compatible runtime is installed.
)
echo [VORES] Modules ready. Building debug APK...
call gradlew.bat :app_pojavlauncher:assembleDebug
if errorlevel 1 goto :fail

echo.
echo BUILD SUCCESS.
echo APK: app_pojavlauncher\build\outputs\apk\debug\app_pojavlauncher-debug.apk
pause
exit /b 0

:clone
set "URL=%~1"
set "DEST=%~2"
set "BRANCH=%~3"
if exist "%DEST%\.git" (
  echo [OK] %DEST% already cloned.
  exit /b 0
)
if exist "%DEST%" (
  dir /b "%DEST%" 2>nul | findstr . >nul
  if not errorlevel 1 (
    echo [USE] %DEST% already contains packaged source; keeping it.
    exit /b 0
  )
  rmdir "%DEST%" 2>nul
)
if defined BRANCH (
  echo [GET] %DEST% (%BRANCH%)
  git clone --depth 1 --branch "%BRANCH%" "%URL%" "%DEST%"
) else (
  echo [GET] %DEST%
  git clone --depth 1 "%URL%" "%DEST%"
)
if errorlevel 1 exit /b 1
exit /b 0

:fail
echo.
echo SETUP/BUILD FAILED. Check the error above and internet connection.
pause
exit /b 1
