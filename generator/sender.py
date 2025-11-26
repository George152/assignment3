import pika
import json
import random
import time
from datetime import datetime

DEVICE_ID = "746e0e6e-ad9b-4883-89cf-4e50d8ab4436"
MIN_VALUE = 10
MAX_VALUE = 50
INTERVAL_SECONDS = 1  # generate every 1 sec


import sys

def main():
    if len(sys.argv) > 1:
        device_id = sys.argv[1]
    else:
        device_id = DEVICE_ID

    connection = pika.BlockingConnection(
        pika.ConnectionParameters(
            host="localhost", credentials=pika.PlainCredentials("george", "root"))
    )
    channel = connection.channel()

    # fanout exchange → message can be consumed by multiple consumers
    channel.exchange_declare(exchange="device_data", exchange_type="fanout")

    print(f"Producer started for device {device_id}. Generating hourly values for today...")

    # Get start of today (Local time)
    now = datetime.now()
    start_of_day = now.replace(hour=0, minute=0, second=0, microsecond=0)

    for hour in range(24):
        # Create timestamp for this hour
        timestamp = start_of_day.replace(hour=hour)
        
        # Random consumption
        value = random.uniform(MIN_VALUE, MAX_VALUE)

        message = {
            "device_id": device_id,
            "timestamp": timestamp.isoformat(),
            "consumption": value
        }

        channel.basic_publish(
            exchange="device_data",
            routing_key="",
            body=json.dumps(message)
        )

        print(f"Sent hour {hour}: {message}")
        time.sleep(0.5) # 0.5 second delay to visualize

    connection.close()
    print("Done generating daily data.")

if __name__ == "__main__":
    main()
