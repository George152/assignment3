import pika
import json
import random
import time
from datetime import datetime

DEVICE_ID = "device_123"
MIN_VALUE = 10
MAX_VALUE = 50
INTERVAL_SECONDS = 1  # generate every 1 sec


def main():
    connection = pika.BlockingConnection(
        pika.ConnectionParameters(
            host="localhost", credentials=pika.PlainCredentials("george", "root"))
    )
    channel = connection.channel()

    # fanout exchange → message can be consumed by multiple consumers
    channel.exchange_declare(exchange="device_data", exchange_type="fanout")

    print("Producer started. Generating values...")

    while True:
        value = random.uniform(MIN_VALUE, MAX_VALUE)
        timestamp = datetime.utcnow().isoformat()

        message = {
            "device_id": DEVICE_ID,
            "timestamp": timestamp,
            "consumption": value
        }

        channel.basic_publish(
            exchange="device_data",
            routing_key="",
            body=json.dumps(message)
        )

        print(f"Sent: {message}")
        time.sleep(INTERVAL_SECONDS)


if __name__ == "__main__":
    main()
