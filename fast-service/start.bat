@echo off
cd /d %~dp0

if not exist venv (
    echo [1/3] Creating virtual environment...
    python -m venv venv
)

echo [2/3] Installing dependencies...
call venv\Scripts\activate
pip install -r requirements.txt

echo [3/3] Starting FastAPI on port 8085...
python -m uvicorn app.main:app --host 0.0.0.0 --port 8085 --reload
pause
