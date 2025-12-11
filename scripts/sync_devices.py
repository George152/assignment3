import pika
import json
import os

RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_USER = os.getenv("RABBITMQ_DEFAULT_USER", "george")
RABBITMQ_PASS = os.getenv("RABBITMQ_DEFAULT_PASS", "root")
SYNC_EXCHANGE = "sync_exchange"

def sync_device(device_id, user_id=None, max_consumption=100.0):
    credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
    parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials)
    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()

    channel.exchange_declare(exchange=SYNC_EXCHANGE, exchange_type='fanout')

    message = {
        "action": "CREATE",
        "id": device_id,
        "maxHourlyConsumption": max_consumption,
        "userId": user_id
    }

    channel.basic_publish(
        exchange=SYNC_EXCHANGE,
        routing_key="",
        body=json.dumps(message)
    )
    print(f"Sent Sync for {device_id}: {message}")
    connection.close()

if __name__ == "__main__":
    # Load devices from json
    try:
        # Try finding devices.json in simulator folder relative to this script
        base_dir = os.path.dirname(os.path.abspath(__file__))
        devices_path = os.path.join(base_dir, "..", "simulator", "devices.json")
        with open(devices_path, "r") as f:
            data = json.load(f)
            for device_id in data.get("device_ids", []):
                sync_device(device_id)
    except FileNotFoundError:
        print("devices.json not found, syncing default test device")
        sync_device("cad2637a-4468-41fb-ba7b-b9d94bbd3c4f")
