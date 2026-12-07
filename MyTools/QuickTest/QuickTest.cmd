@echo off
setlocal EnableExtensions DisableDelayedExpansion

set "AVD_NAME=Telegram_API36_x86_64"
if not defined ANDROID_HOME set "ANDROID_HOME=G:\AndroidDev\Sdk"
if not defined ANDROID_AVD_HOME set "ANDROID_AVD_HOME=G:\AndroidDev\Emulator\avd"
set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
set "EMULATOR=%ANDROID_HOME%\emulator\emulator.exe"
set "STUDIO_JDK=G:\AndroidDev\android-studio\jbr"

pushd "%~dp0..\.." || exit /b 1
set "STAGE=Check the Android development tools"
if not exist "gradle\wrapper\gradle-wrapper.jar" goto :failed
if not exist "%ADB%" goto :failed
if not exist "%EMULATOR%" goto :failed
if not exist "%ANDROID_AVD_HOME%\%AVD_NAME%.ini" goto :failed
rem Match Android Studio when its local Gradle settings request Java 25.
if exist "%STUDIO_JDK%\bin\java.exe" if exist "gradle\gradle-daemon-jvm.properties" (
    findstr /b /l /c:"toolchainVersion=25" "gradle\gradle-daemon-jvm.properties" >nul
    if not errorlevel 1 set "JAVA_HOME=%STUDIO_JDK%"
)
set "JAVA=java.exe"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java.exe"
where "%JAVA%" >nul 2>&1
if errorlevel 1 if not exist "%JAVA%" goto :failed

echo [1/4] Building Telegram afatDebug for x86_64...
set "STAGE=Build the APK"
"%JAVA%" -classpath "gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain :TMessagesProj_App:assembleAfatDebug "-Pandroid.injected.build.abi=x86_64" "-Pandroid.injected.testOnly=false" --console=plain
if errorlevel 1 goto :failed

set "STAGE=Locate the new APK"
set "OUTPUT_DIR=%CD%\TMessagesProj_App\build\intermediates\apk\afat\debug"
set "QUICKTEST_METADATA=%OUTPUT_DIR%\output-metadata.json"
set "PACKAGE="
set "APK="
for /f "usebackq tokens=1,* delims=|" %%I in (`powershell.exe -NoProfile -NonInteractive -Command "$m = Get-Content -Raw -LiteralPath $env:QUICKTEST_METADATA | ConvertFrom-Json; if ($m.variantName -ne 'afatDebug' -or @($m.elements).Count -ne 1) { exit 1 }; $m.applicationId + '|' + $m.elements[0].outputFile"`) do (
    set "PACKAGE=%%I"
    set "APK=%OUTPUT_DIR%\%%J"
)
if not defined PACKAGE goto :failed
if not exist "%APK%" goto :failed

echo [2/4] Connecting to %AVD_NAME%...
set "STAGE=Start ADB"
"%ADB%" start-server
if errorlevel 1 goto :failed
call :findEmulator
if not defined SERIAL (
    set "STAGE=Start the Telegram emulator"
    powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference = 'Stop'; Start-Process -FilePath $env:EMULATOR -ArgumentList @('-avd', $env:AVD_NAME, '-gpu', 'auto') -WindowStyle Normal"
    if errorlevel 1 goto :failed
)
set "STAGE=Wait for the Telegram emulator to finish booting"
call :waitForBoot
if errorlevel 1 goto :failed

echo [3/4] Installing the APK on %SERIAL%...
set "STAGE=Install the APK"
"%ADB%" -s "%SERIAL%" install -r "%APK%"
if errorlevel 1 goto :failed

echo [4/4] Launching %PACKAGE%...
set "STAGE=Resolve and start the launcher activity"
set "ACTIVITY="
for /f "delims=" %%A in ('call "%ADB%" -s "%SERIAL%" shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER "%PACKAGE%" ^| findstr /b /l /c:"%PACKAGE%/"') do set "ACTIVITY=%%A"
if not defined ACTIVITY goto :failed
"%ADB%" -s "%SERIAL%" shell am force-stop "%PACKAGE%"
if errorlevel 1 goto :failed
"%ADB%" -s "%SERIAL%" shell am start -W -n "%ACTIVITY%"
if errorlevel 1 goto :failed
echo Preview ready. Run this script again after the next code change.
popd
exit /b 0

:findEmulator
set "SERIAL="
for /f "tokens=1" %%D in ('call "%ADB%" devices ^| findstr /b /c:"emulator-"') do call :matchEmulator "%%D"
exit /b 0

:matchEmulator
if defined SERIAL exit /b 0
"%ADB%" -s "%~1" emu avd name 2>nul | findstr /x /l /c:"%AVD_NAME%" >nul
if not errorlevel 1 set "SERIAL=%~1"
exit /b 0

:waitForBoot
for /l %%T in (1,1,120) do (
    call :findEmulator
    if defined SERIAL (
        call :checkBoot
        if not errorlevel 1 exit /b 0
    )
    ping -n 3 127.0.0.1 >nul
)
exit /b 1

:checkBoot
for /f "tokens=*" %%B in ('call "%ADB%" -s "%SERIAL%" shell getprop sys.boot_completed 2^>nul') do if "%%B"=="1" exit /b 0
exit /b 1

:failed
echo.
echo QuickTest failed: %STAGE%
popd
pause
exit /b 1
