import pika
import json
import os
import time
import threading
from sqlalchemy.orm import Session
from database import SessionLocal, engine
from models import Device, User, HourlyConsumption, Base
from datetime import datetime, timedelta

RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_USER = os.getenv("RABBITMQ_DEFAULT_USER", "george")
RABBITMQ_PASS = os.getenv("RABBITMQ_DEFAULT_PASS", "root")

SYNC_EXCHANGE = "sync_exchange"
DEVICE_DATA_EXCHANGE = "device_data"
MESSAGE_EXCHANGE = "message_exchange" # New Exchange
SYNC_QUEUE = "monitoring_sync_queue"
DATA_QUEUE = "monitoring_data_queue"

def get_db_session():
    return SessionLocal()

def handle_sync_message(ch, method, properties, body):
    db = get_db_session()
    try:
        data = json.loads(body)
        print(f" [x] Received Sync: {data}")
        
        # Determine if it's User or Device sync based on fields
        # User Sync: {"action": "...", "id": "...", "name": "..."}
        # Device Sync: {"action": "...", "id": "...", "maxConsumption": ..., "userId": ...}
        
        action = data.get("action")
        entity_id = data.get("id")
        
        if "maxHourlyConsumption" in data: # Device Sync
            if action == "CREATE" or action == "UPDATE":
                device = db.query(Device).filter(Device.id == entity_id).first()
                if not device:
                    device = Device(id=entity_id)
                
                device.max_consumption = data.get("maxHourlyConsumption")
                device.user_id = data.get("userId")
                db.add(device)
            elif action == "DELETE":
                db.query(Device).filter(Device.id == entity_id).delete()
                
        elif "username" in data: # User Sync
             if action == "CREATE" or action == "UPDATE":
                user = db.query(User).filter(User.id == entity_id).first()
                if not user:
                    user = User(id=entity_id)
                user.name = data.get("username")
                db.add(user)
             elif action == "DELETE":
                db.query(User).filter(User.id == entity_id).delete()

        db.commit()
    except Exception as e:
        print(f"Error processing sync message: {e}")
        db.rollback()
    finally:
        db.close()



def process_device_data(db: Session, data: dict):
    device_id = data.get("device_id")
    timestamp_str = data.get("timestamp")
    consumption = data.get("consumption")
    
    if not device_id or consumption is None:
        return


    # Publish to Message Exchange for WebSocket Service
    try:
        credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
        parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials)
        connection = pika.BlockingConnection(parameters)
        channel = connection.channel()
        channel.exchange_declare(exchange=MESSAGE_EXCHANGE, exchange_type='topic', durable=True)
        
        # Add device_id to data if not present, though it should be
        routing_key = "measurement.create"
        channel.basic_publish(exchange=MESSAGE_EXCHANGE, routing_key=routing_key, body=json.dumps(data))
        connection.close()
    except Exception as e:
        print(f"Failed to publish measurement to message exchange: {e}")

    # Parse timestamp
    timestamp = datetime.fromisoformat(timestamp_str)
    
    # Aggregate logic: Find existing hourly record or create new
    # Truncate to hour
    hour_start = timestamp.replace(minute=0, second=0, microsecond=0)
    
    hourly_record = db.query(HourlyConsumption).filter(
        HourlyConsumption.device_id == device_id,
        HourlyConsumption.timestamp == hour_start
    ).first()
    
    if hourly_record:
        hourly_record.energy_value += consumption
    else:
        # Ensure device exists (foreign key constraint)
        device = db.query(Device).filter(Device.id == device_id).first()
        if not device:
            # For testing purposes, if we are mocking, we might want to allow this or handle it.
            # But in prod, we need the device.
            # Let's try to fetch it.
            print(f" [!] Received data for unknown device {device_id}. Ignoring.")
            return
        
        hourly_record = HourlyConsumption(
            device_id=device_id,
            timestamp=hour_start,
            energy_value=consumption
        )
        db.add(hourly_record)
        
    db.commit()
    
    # Check max consumption
    device = db.query(Device).filter(Device.id == device_id).first()
    if device and device.max_consumption and hourly_record.energy_value > device.max_consumption:
        print(f"WARNING: Device {device_id} exceeded max consumption!")
        # Send alert via RabbitMQ
        try:
             alert_payload = {
                 "device_id": device_id,
                 "message": f"Device {device_id} exceeded max consumption limit of {device.max_consumption}",
                 "timestamp": str(datetime.now())
             }
             credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
             parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials)
             connection = pika.BlockingConnection(parameters)
             channel = connection.channel()
             channel.exchange_declare(exchange=MESSAGE_EXCHANGE, exchange_type='topic', durable=True)
             
             channel.basic_publish(exchange=MESSAGE_EXCHANGE, routing_key="alert.overconsumption", body=json.dumps(alert_payload))
             connection.close()
        except Exception as e:
            print(f"Failed to publish alert: {e}")

def handle_data_message(ch, method, properties, body):
    db = get_db_session()
    try:
        data = json.loads(body)
        print(f" [x] Received Data: {data}")
        process_device_data(db, data)
            
    except Exception as e:
        print(f"Error processing data message: {e}")
        db.rollback()
    finally:
        db.close()

def start_consumer():
    while True:
        try:
            credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
            parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials)
            connection = pika.BlockingConnection(parameters)
            channel = connection.channel()

            # Declare Exchanges
            channel.exchange_declare(exchange=SYNC_EXCHANGE, exchange_type='fanout')
            channel.exchange_declare(exchange=DEVICE_DATA_EXCHANGE, exchange_type='fanout')
            channel.exchange_declare(exchange=MESSAGE_EXCHANGE, exchange_type='topic', durable=True)

            # Declare Queues
            channel.queue_declare(queue=SYNC_QUEUE, durable=True)
            channel.queue_declare(queue=DATA_QUEUE, durable=True)

            # Bind Queues
            channel.queue_bind(exchange=SYNC_EXCHANGE, queue=SYNC_QUEUE)
            channel.queue_bind(exchange=DEVICE_DATA_EXCHANGE, queue=DATA_QUEUE)

            print(' [*] Waiting for messages. To exit press CTRL+C')

            channel.basic_consume(queue=SYNC_QUEUE, on_message_callback=handle_sync_message, auto_ack=True)
            channel.basic_consume(queue=DATA_QUEUE, on_message_callback=handle_data_message, auto_ack=True)

            channel.start_consuming()
        except Exception as e:
            print(f"Connection lost, retrying in 5s... Error: {e}")
            time.sleep(5)

def run_consumer_thread():
    t = threading.Thread(target=start_consumer, daemon=True)
    t.start()
