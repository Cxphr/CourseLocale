@echo off
setlocal
set PSModulePath=
cd /d "%~dp0"
set "COURSE_CODEX_EXE="
for /f "delims=" %%i in ('powershell.exe -NoProfile -Command "$exe=(Get-Command codex.exe -ErrorAction SilentlyContinue).Source; if (!$exe) { $app=Get-AppxPackage -Name OpenAI.Codex; if ($app) { $exe=Join-Path $app.InstallLocation 'app\resources\codex.exe' } }; if ($exe -and (Test-Path -LiteralPath $exe -PathType Leaf)) { $exe }"') do set "COURSE_CODEX_EXE=%%i"
if not defined COURSE_CODEX_EXE (
  echo Codex CLI introuvable. Utiliser Lancer.cmd pour jouer en local.
  pause
  exit /b 1
)
echo Codex via ChatGPT, au plus 5 demandes par monde. Lancer.cmd reste local.
call Lancer.cmd avecCodex
exit /b %errorlevel%
