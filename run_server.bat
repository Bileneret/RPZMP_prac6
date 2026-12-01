@echo off
cd /d "%~dp0"
echo Starting IoT Lighting Prac6 Mock Server on port 8083...
echo Tip: run "adb reverse tcp:8083 tcp:8083" for USB/Wi-Fi debug device access.
python tools\mock_server.py --port 8083 %*
