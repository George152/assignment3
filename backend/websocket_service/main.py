import asyncio
import os
import json
import threading
from typing import Dict, List
from fastapi import FastAPI, WebSocket, WebSocketDisconnect
import pika
from pika.exchange_type import ExchangeType

app = FastAPI()

# --- Configuration ---
RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "rabbitmq")
RABBITMQ_USER = os.getenv("RABBITMQ_DEFAULT_USER", "george")
RABBITMQ_PASS = os.getenv("RABBITMQ_DEFAULT_PASS", "root")

EXCHANGE_NAME = "message_exchange"
INPUT_QUEUE = "websocket_service_queue"

# --- WebSocket Manager ---
class ConnectionManager:
    def __init__(self):
        # device_id/user_id -> list of WebSockets
        self.active_connections: Dict[str, List[WebSocket]] = {}
        self.admin_connections: List[WebSocket] = []

    async def connect(self, websocket: WebSocket, client_id: str):
        await websocket.accept()
        if client_id == "admin":
             self.admin_connections.append(websocket)
        else:
            if client_id not in self.active_connections:
                self.active_connections[client_id] = []
            self.active_connections[client_id].append(websocket)

    def disconnect(self, websocket: WebSocket, client_id: str):
        if client_id == "admin":
            if websocket in self.admin_connections:
                self.admin_connections.remove(websocket)
        else:
            if client_id in self.active_connections:
                if websocket in self.active_connections[client_id]:
                    self.active_connections[client_id].remove(websocket)

    async def send_personal_message(self, message: str, client_id: str):
        if client_id in self.active_connections:
            for connection in self.active_connections[client_id][:]:
                try:
                    await connection.send_text(message)
                except Exception:
                    self.disconnect(connection, client_id)

    async def broadcast_to_admin(self, message: str):
        for connection in self.admin_connections[:]:
            try:
                await connection.send_text(message)
            except Exception:
                if connection in self.admin_connections:
                    self.admin_connections.remove(connection)

manager = ConnectionManager()

# --- RabbitMQ Consumer ---
def start_rabbitmq_consumer():
    credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
    parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials)
    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()

    channel.exchange_declare(exchange=EXCHANGE_NAME, exchange_type=ExchangeType.topic, durable=True)
    result = channel.queue_declare(queue=INPUT_QUEUE, exclusive=True)
    queue_name = result.method.queue

    # Bindings
    channel.queue_bind(exchange=EXCHANGE_NAME, queue=queue_name, routing_key="measurement.#")
    channel.queue_bind(exchange=EXCHANGE_NAME, queue=queue_name, routing_key="alert.#")
    channel.queue_bind(exchange=EXCHANGE_NAME, queue=queue_name, routing_key="chat.admin") 
    channel.queue_bind(exchange=EXCHANGE_NAME, queue=queue_name, routing_key="chat.response.#")
    channel.queue_bind(exchange=EXCHANGE_NAME, queue=queue_name, routing_key="chat.message.update") 

    def callback(ch, method, properties, body):
        message = json.loads(body)
        routing_key = method.routing_key
        print(f" [x] Received {routing_key}: {message}")

        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)

        if routing_key.startswith("measurement"):
             device_id = message.get("device_id")
             if device_id:
                 loop.run_until_complete(manager.send_personal_message(json.dumps(message), device_id))
                 loop.run_until_complete(manager.broadcast_to_admin(json.dumps(message)))

        elif routing_key.startswith("alert"):
             device_id = message.get("device_id")
             if device_id:
                 loop.run_until_complete(manager.send_personal_message(json.dumps(message), device_id))
             loop.run_until_complete(manager.broadcast_to_admin(json.dumps(message)))

        elif routing_key.startswith("chat.admin"):
             loop.run_until_complete(manager.broadcast_to_admin(json.dumps(message)))

        elif routing_key.startswith("chat.response"):
             recipient_id = message.get("recipient_id")
             if recipient_id:
                 loop.run_until_complete(manager.send_personal_message(json.dumps(message), recipient_id))
             loop.run_until_complete(manager.broadcast_to_admin(json.dumps(message)))

        loop.close()

    channel.basic_consume(queue=queue_name, on_message_callback=callback, auto_ack=True)
    channel.start_consuming()

@app.on_event("startup")
async def startup_event():
    t = threading.Thread(target=start_rabbitmq_consumer, daemon=True)
    t.start()

# --- RabbitMQ Helper ---
rabbit_connection = None
rabbit_channel = None

def get_rabbitmq_channel():
    global rabbit_connection, rabbit_channel
    if rabbit_connection and rabbit_connection.is_open and rabbit_channel and rabbit_channel.is_open:
        return rabbit_channel
    
    try:
        credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
        parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials, heartbeat=600, blocked_connection_timeout=300)
        rabbit_connection = pika.BlockingConnection(parameters)
        rabbit_channel = rabbit_connection.channel()
        rabbit_channel.exchange_declare(exchange=EXCHANGE_NAME, exchange_type=ExchangeType.topic, durable=True)
        return rabbit_channel
    except Exception as e:
        print(f" [!] RabbitMQ Connection Error: {e}")
        return None

def publish_message(routing_key, message):
    try:
        channel = get_rabbitmq_channel()
        if channel:
            channel.basic_publish(
                exchange=EXCHANGE_NAME, 
                routing_key=routing_key, 
                body=json.dumps(message),
                properties=pika.BasicProperties(
                    delivery_mode=2,  # make message persistent
                )
            )
            print(f" [>] Published to {routing_key}: {json.dumps(message)[:50]}...")
        else:
            print(f" [!] Failed to publish to {routing_key}: No channel")
    except Exception as e:
        print(f" [!] Publish Error: {e}")
        # Reset connection to force reconnect next time
        global rabbit_connection
        if rabbit_connection:
            try:
                rabbit_connection.close()
            except:
                pass
        rabbit_connection = None

# --- WebSocket Endpoint ---
@app.websocket("/ws/{client_id}")
async def websocket_endpoint(websocket: WebSocket, client_id: str):
    await manager.connect(websocket, client_id)
    try:
        while True:
            data = await websocket.receive_text()
            try: 
                message_data = json.loads(data)
                content = message_data.get("content")
                msg_type = message_data.get("type", "bot") 
                recipient_id = message_data.get("recipient_id") 
            except json.JSONDecodeError:
                content = data
                msg_type = "bot"
                recipient_id = None
            
            print(f" [WS] {client_id} -> {msg_type}: {content}")

            if client_id == "admin" and recipient_id:
                response_payload = {
                    "recipient_id": recipient_id,
                    "content": content,
                    "sender_id": "admin",
                    "timestamp": str(asyncio.get_event_loop().time())
                }
                await asyncio.to_thread(publish_message, "chat.response", response_payload)
                
            elif msg_type == "bot":
                msg_payload = {
                    "sender_id": client_id,
                    "content": content,
                    "timestamp": str(asyncio.get_event_loop().time())
                }
                await asyncio.to_thread(publish_message, "chat.bot", msg_payload)
            
            elif msg_type == "admin":
                msg_payload = {
                    "sender_id": client_id,
                    "content": content,
                    "timestamp": str(asyncio.get_event_loop().time()),
                    "type": "admin_request"
                }
                await asyncio.to_thread(publish_message, "chat.admin", msg_payload)
            
    except WebSocketDisconnect:
        manager.disconnect(websocket, client_id)
    except Exception as e:
        print(f" [WS] Error in loop: {e}")
        manager.disconnect(websocket, client_id)
