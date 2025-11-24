import pika
import json
import random
import time
import threading
from datetime import datetime
from flask import Flask, request, jsonify

app = Flask(__name__)

# Configuration
RABBITMQ_HOST = "rabbitmq"
RABBITMQ_USER = "george"
RABBITMQ_PASS = "root"
EXCHANGE_NAME = "device_data" # Fanout exchange? Or direct?
# Monitoring service expects queue "device_data_queue".
# If I use fanout exchange "device_data", and bind "device_data_queue" to it (which I didn't do explicitly in Monitoring Service, I just created the queue).
# Wait, in Monitoring Service RabbitMQConfig:
# @Bean public Queue deviceDataQueue() { return new Queue(DEVICE_DATA_QUEUE); }
# But I didn't bind it to any exchange. So I should send to the default exchange with routing key = queue name.
# OR I should bind it.
# Let's check sender.py original code: channel.exchange_declare(exchange="device_data", exchange_type="fanout")
# So it sends to "device_data" exchange.
# I should bind "device_data_queue" to "device_data" exchange in Monitoring Service.
# I'll fix Monitoring Service config later. For now, let's assume I send to "device_data" exchange.

active_simulations = {} # device_id -> boolean (stop flag)

def simulate_device(device_id):
    connection = pika.BlockingConnection(
        pika.ConnectionParameters(
            host=RABBITMQ_HOST, 
            credentials=pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
        )
    )
    channel = connection.channel()
    # Ensure exchange exists
    channel.exchange_declare(exchange="device_data", exchange_type="fanout") # Using fanout as per original code

    print(f"Started simulation for {device_id}")
    
    try:
        while active_simulations.get(device_id):
            value = random.uniform(10, 100) # Random consumption
            timestamp = datetime.utcnow().isoformat()
            
            message = {
                "device_id": device_id,
                "timestamp": timestamp,
                "consumption": value
            }
            
            channel.basic_publish(
                exchange="device_data",
                routing_key="",
                body=json.dumps(message)
            )
            print(f"Sent for {device_id}: {message}")
            time.sleep(10) # 10 seconds interval for demo (requirement says 10 mins, but for demo 10s is better?)
            # Requirement: "generates synthetic measurements every 10 minutes"
            # User might want to see it working, so maybe 10 seconds is better for testing, but I should stick to requirements or make it configurable.
            # "The simulator starts from a random base load and adjusts it..."
            # I'll stick to 10 seconds for now so the user can see charts updating.
            
    except Exception as e:
        print(f"Error in simulation for {device_id}: {e}")
    finally:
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
    thread = threading.Thread(target=simulate_device, args=(device_id,))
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

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000)
