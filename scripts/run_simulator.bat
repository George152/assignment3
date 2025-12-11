@echo off
if exist ..\.venv\Scripts\python.exe (
    echo Using virtual environment...
    ..\.venv\Scripts\python.exe -m pip install pika flask requests
    ..\.venv\Scripts\python.exe ..\simulator\simulator.py
) else (
    echo Virtual environment not found. Using global python...
    pip install pika flask requests
    python ..\simulator\simulator.py
)
pause
