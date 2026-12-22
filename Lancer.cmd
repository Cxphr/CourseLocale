@echo off
setlocal
set PSModulePath=
cd /d "%~dp0"
if exist "%USERPROFILE%\.jdks\openjdk-27.0.1.0.3\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-27.0.1.0.3"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0dependances.ps1"
if errorlevel 1 goto faute
if not exist CourseLocale-Lab mkdir CourseLocale-Lab
if not exist CourseLocale-Lab\options.txt (
  echo onboardAccessibility:false
  echo pauseOnLostFocus:false
  echo renderDistance:7
  echo simulationDistance:5
  echo maxFps:40
  echo tutorialStep:none
) > CourseLocale-Lab\options.txt
if /I "%~1"=="avecCodex" (
  call gradlew.bat runClient -PavecCodex
) else (
  call gradlew.bat runClient
)
if not errorlevel 1 exit /b 0
:faute
echo Echec du lancement. Voir le journal ci-dessus.
pause
exit /b 1
