@echo off
setlocal
set PSModulePath=
cd /d "%~dp0"
if exist "%USERPROFILE%\.jdks\openjdk-27.0.1.0.3\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-27.0.1.0.3"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0dependances.ps1"
if errorlevel 1 goto faute
set "ESSAI=%TEMP%\CourseDragon-%RANDOM%-%RANDOM%"
echo Combat assiste HORS SCORE dans "%ESSAI%"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0tests\dragon\Essai.ps1" -Dossier "%ESSAI%"
if not errorlevel 1 exit /b 0
:faute
echo Echec du test. Voir le journal ci-dessus.
pause
exit /b 1
