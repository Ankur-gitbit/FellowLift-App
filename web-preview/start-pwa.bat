@echo off
cd /d "%~dp0"
set PORT=8080
echo Starting FellowLift Web PWA at http://localhost:%PORT%/ ...
start "" "http://localhost:%PORT%/"
where py >nul 2>nul && (py -m http.server %PORT% --bind 127.0.0.1) || (python -m http.server %PORT% --bind 127.0.0.1)
