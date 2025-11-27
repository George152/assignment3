import pika
import time
import json
import psycopg2
import subprocess
import sys
import os
import uuid

# Configuration
RABBITMQ_HOST = "localhost"
RABBITMQ_USER = "george"
RABBITMQ_PASS = "root"
DB_HOST = "localhost"
DB_PORT = "5436"
DB_NAME = "monitoring_db"
DB_USER = "postgres"
DB_PASS = "root"

def run_command(command):
    print(f"Running: {command}")
    result = subprocess.run(command, shell=True, capture_output=True, text=True)
    if result.returncode != 0:
        print(f"Error: {result.stderr}")
    return result.returncode == 0

def send_test_message(device_id, timestamp, consumption):
    credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
    parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials)
    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()
    
    message = {
        "device_id": device_id,
        "timestamp": timestamp,
        "consumption": consumption
    }
    
    channel.basic_publish(
        exchange="device_data",
        routing_key="",
        body=json.dumps(message),
        properties=pika.BasicProperties(
            delivery_mode=2,  # Persistent
        )
    )
    print(f"Sent persistent message for {device_id}")
    connection.close()

def setup_db(device_id):
    try:
        conn = psycopg2.connect(
            host=DB_HOST,
            port=DB_PORT,
            database=DB_NAME,
            user=DB_USER,
            password=DB_PASS
        )
        cur = conn.cursor()
        
        # Insert device if not exists
        try:
            cur.execute("INSERT INTO devices (id, max_consumption) VALUES (%s, %s)", (device_id, 100.0))
            conn.commit()
            print(f"Ensured device {device_id} exists in DB")
        except Exception as e:
            conn.rollback()
            print(f"Device might already exist or error: {e}")
        
        conn.close()
        return True
    except Exception as e:
        print(f"DB Setup Error: {e}")
        return False

def main():
    device_id = str(uuid.uuid4()) # Use a valid UUID
    timestamp = "2024-01-01T12:00:00"
    consumption = 50.0
    
    print(f"--- Starting Persistence Verification for Device {device_id} ---")
    
    # 0. Setup DB (Ensure device exists)
    if not setup_db(device_id):
        return
    
    # 1. Stop Monitoring Service
    print("\n1. Stopping Monitoring Service...")
    if not run_command("docker stop monitoring-service"):
        return

    # 2. Sending Data (while consumer is down)...
    print("\n2. Sending Data (while consumer is down)...")
    try:
        send_test_message(device_id, timestamp, consumption)
    except Exception as e:
        print(f"Failed to send message: {e}")
        return

    # 3. Restart RabbitMQ (to prove disk persistence)
    print("\n3. Restarting RabbitMQ (to prove disk persistence)...")
    if not run_command("docker restart rabbitmq"):
        return
    
    print("Waiting for RabbitMQ to come back up (20s)...")
    time.sleep(20)

    # 3.5 Check Queue Depth
    print("\n3.5 Checking Queue Depth...")
    # We need to wait for the app to start
    run_command("docker exec rabbitmq rabbitmqctl await_startup")
    run_command("docker exec rabbitmq rabbitmqctl list_queues name messages durable")

    # 4. Start Monitoring Service
    print("\n4. Starting Monitoring Service...")
    if not run_command("docker start monitoring-service"):
        return
        
    print("Waiting for Monitoring Service to process messages (15s)...")
    time.sleep(15)

    # 5. Verify Data in DB
    print("\n5. Verifying Data in Database...")
    try:
        conn = psycopg2.connect(
            host=DB_HOST,
            port=DB_PORT,
            database=DB_NAME,
            user=DB_USER,
            password=DB_PASS
        )
        cur = conn.cursor()
        
        # Correct table name: hourly_consumptions
        query = "SELECT * FROM hourly_consumptions WHERE device_id = %s"
        cur.execute(query, (device_id,))
        rows = cur.fetchall()
        
        found = False
        for row in rows:
            print(f"Found record: {row}")
            found = True
            
        conn.close()
        
        if found:
            print("\nSUCCESS: Data was processed after service restart!")
        else:
            print("\nFAILURE: Data not found in database.")
            
    except Exception as e:
        print(f"DB Verification Error: {e}")

if __name__ == "__main__":
    main()
