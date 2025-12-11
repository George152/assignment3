from sqlalchemy import Column, String, Float, DateTime, ForeignKey
from sqlalchemy.dialects.postgresql import UUID
from database import Base
import uuid
from datetime import datetime

class Device(Base):
    __tablename__ = "devices"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    max_consumption = Column(Float, nullable=True)
    user_id = Column(UUID(as_uuid=True), nullable=True)

class HourlyConsumption(Base):
    __tablename__ = "hourly_consumptions"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    timestamp = Column(DateTime, default=datetime.utcnow)
    energy_value = Column(Float, nullable=False)
    device_id = Column(UUID(as_uuid=True), ForeignKey("devices.id"), nullable=False)

# We might not strictly need a User table if we only care about Device->User mapping in the Device table,
# but keeping it for completeness if we want to store user details synced from User Service.
class User(Base):
    __tablename__ = "users"

    id = Column(UUID(as_uuid=True), primary_key=True) # ID comes from User Service
    name = Column(String, nullable=True)
