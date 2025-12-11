import pika
import json
import random
import time
import threading
import math
import os
from datetime import datetime, timedelta
from flask import Flask, request, jsonify

app = Flask(__name__)

# Configuration
RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_USER = os.getenv("RABBITMQ_DEFAULT_USER", "george")
RABBITMQ_PASS = os.getenv("RABBITMQ_DEFAULT_PASS", "root")
EXCHANGE_NAME = "device_data"

active_simulations = {}  # device_id -> boolean (stop flag)


class Sensor:
    def __init__(self, device_id):
        self.device_id = device_id
        self.base_load = random.uniform(10, 50)
        self.noise_level = 5

    def generate_value(self, timestamp=None):
        # Realistic pattern:
        # - Base load
        # - Time of day factor (higher in evening, lower at night)
        # - Random noise

        if timestamp:
            hour = timestamp.hour
        else:
            hour = datetime.now().hour

        # Simple time of day factor: Sinusoidal wave peaking at 20:00 (8 PM)
        # Peak at 20:00 -> (hour - 14) * (2*pi / 24) = pi/2
        # Trough at 08:00 -> (hour - 14) * (2*pi / 24) = -pi/2

        time_factor = math.sin((hour - 14) * (2 * math.pi / 24))

        # Shift to 0..1 range roughly (sin is -1..1) -> +1 / 2 -> 0..1
        # But we want a multiplier. Let's say max load is 2x base load.

        multiplier = 1 + (time_factor + 1) / 2  # Range 1.0 .. 2.0

        value = self.base_load * multiplier

        # Add noise
        noise = random.uniform(-self.noise_level, self.noise_level)
        value += noise

        return max(0, value)  # Ensure non-negative


def simulate_device(device_id, channel=None):
    connection = None
    try:
        if channel is None:
            credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
            parameters = pika.ConnectionParameters(
                RABBITMQ_HOST, credentials=credentials)
            connection = pika.BlockingConnection(parameters)
            channel = connection.channel()

            # Ensure exchange exists
            channel.exchange_declare(
                exchange=EXCHANGE_NAME, exchange_type="fanout")

        print(f"Started simulation for {device_id}")

        sensor = Sensor(device_id)

        # Initialize simulated time to now (or a fixed start time if preferred)
        simulated_time = datetime.utcnow()

        while active_simulations.get(device_id):
            value = sensor.generate_value(simulated_time)

            # Use simulated time
            timestamp = simulated_time.isoformat()

            message = {
                "device_id": device_id,
                "timestamp": timestamp,
                "consumption": value
            }

            channel.basic_publish(
                exchange=EXCHANGE_NAME,
                routing_key="",
                body=json.dumps(message),
                properties=pika.BasicProperties(
                    delivery_mode=2,  # make message persistent
                )
            )
            print(f"Sent for {device_id}: {message}")

            # Advance simulated time by 10 minutes
            simulated_time += timedelta(minutes=10)

            # Sleep for a short duration to simulate time passing faster than real-time
            # 1 second real time = 10 minutes simulated time
            time.sleep(1)

    except Exception as e:
        print(f"Error in simulation for {device_id}: {e}")
    finally:
        if connection and connection.is_open:
            connection.close()
        print(f"Stopped simulation for {device_id}")


@app.route('/start', methods=['POST'])
def start_simulation():
    data = request.json
    device_id = data.get('device_id')
    if not device_id:
        return jsonify({"error": "device_id is required"}), 400

    if active_simulations.get(device_id):
        return jsonify({"message": "Simulation already running for this device"}), 200

    active_simulations[device_id] = True
    thread = threading.Thread(target=simulate_device,
                              args=(device_id,))
    thread.start()

    return jsonify({"message": f"Simulation started for {device_id}"}), 200


@app.route('/stop', methods=['POST'])
def stop_simulation():
    data = request.json
    device_id = data.get('device_id')
    if not device_id:
        return jsonify({"error": "device_id is required"}), 400

    if not active_simulations.get(device_id):
        return jsonify({"message": "Simulation not running for this device"}), 200

    active_simulations[device_id] = False
    return jsonify({"message": f"Simulation stopped for {device_id}"}), 200


def sync_device(device_id):
    try:
        credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
        parameters = pika.ConnectionParameters(
            RABBITMQ_HOST, credentials=credentials)
        connection = pika.BlockingConnection(parameters)
        channel = connection.channel()
        channel.exchange_declare(
            exchange="sync_exchange", exchange_type='fanout')

        message = {
            "action": "CREATE",
            "id": device_id,
            "maxHourlyConsumption": 100.0,
            "userId": None
        }

        channel.basic_publish(
            exchange="sync_exchange",
            routing_key="",
            body=json.dumps(message),
            properties=pika.BasicProperties(
                delivery_mode=2,  # make message persistent
            )
        )
        print(f"Auto-synced device {device_id}")
        connection.close()
    except Exception as e:
        print(f"Failed to auto-sync device {device_id}: {e}")


if __name__ == '__main__':
    # Auto-start simulations for devices in devices.json
    try:
        with open("generator/devices.json", "r") as f:
            data = json.load(f)
            for device_id in data.get("device_ids", []):
                sync_device(device_id)
                if not active_simulations.get(device_id):
                    active_simulations[device_id] = True
                    thread = threading.Thread(
                        target=simulate_device, args=(device_id,), daemon=True)
                    thread.start()
                    print(f"Auto-started simulation for {device_id}")
    except FileNotFoundError:
        print("devices.json not found, skipping auto-start")
    except Exception as e:
        print(f"Error during auto-start: {e}")

    app.run(host='0.0.0.0', port=5000)
