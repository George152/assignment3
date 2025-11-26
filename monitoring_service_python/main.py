from fastapi import FastAPI, Depends, HTTPException
from sqlalchemy.orm import Session
from database import engine, Base, get_db
from models import HourlyConsumption
from consumer import run_consumer_thread
import consumer
from datetime import datetime
import uvicorn
from typing import List
from pydantic import BaseModel
from uuid import UUID
from websocket_manager import manager
import asyncio
from fastapi import WebSocket

# Create tables
Base.metadata.create_all(bind=engine)

app = FastAPI()

from fastapi.middleware.cors import CORSMiddleware

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

@app.on_event("startup")
async def startup_event():
    loop = asyncio.get_running_loop()
    consumer.set_main_loop(loop)

@app.websocket("/ws/{device_id}")
async def websocket_endpoint(websocket: WebSocket, device_id: str):
    await manager.connect(websocket, device_id)
    try:
        while True:
            await websocket.receive_text()
    except Exception:
        manager.disconnect(websocket, device_id)

# Start Consumer
run_consumer_thread()

class HourlyConsumptionDTO(BaseModel):
    id: UUID
    device_id: UUID
    timestamp: datetime
    energy_value: float

    class Config:
        orm_mode = True

@app.get("/monitoring/history", response_model=List[HourlyConsumptionDTO])
def get_history(device_id: UUID, date: str, db: Session = Depends(get_db)):
    # Parse date (YYYY-MM-DD)
    try:
        target_date = datetime.strptime(date, "%Y-%m-%d")
    except ValueError:
        # Try ISO format if simple date fails
        try:
            target_date = datetime.fromisoformat(date)
        except ValueError:
             raise HTTPException(status_code=400, detail="Invalid date format. Use YYYY-MM-DD")

    start_of_day = target_date.replace(hour=0, minute=0, second=0, microsecond=0)
    end_of_day = target_date.replace(hour=23, minute=59, second=59, microsecond=999999)

    results = db.query(HourlyConsumption).filter(
        HourlyConsumption.device_id == device_id,
        HourlyConsumption.timestamp >= start_of_day,
        HourlyConsumption.timestamp <= end_of_day
    ).all()

    return results

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8084)
