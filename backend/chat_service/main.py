import os
import json
import threading
import time
from fastapi import FastAPI
import pika
from pika.exchange_type import ExchangeType
import random
import requests

app = FastAPI()

# --- Configuration ---
RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "rabbitmq")
RABBITMQ_USER = os.getenv("RABBITMQ_DEFAULT_USER", "george")
RABBITMQ_PASS = os.getenv("RABBITMQ_DEFAULT_PASS", "root")
LLM_API_URL = os.getenv("LLM_API_URL", "") 
LLM_API_KEY = os.getenv("LLM_API_KEY", "") 
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY", "")

EXCHANGE_NAME = "message_exchange"
INPUT_QUEUE = "chat_service_queue"

RULES = [
    {"keywords": ["hello", "hi", "greetings", "hey"], "response": "Hello! I am your AI Assistant."},
    {"keywords": ["price", "cost", "tariff", "rates"], "response": "The current energy price is $0.15 per kWh."},
    {"keywords": ["reset", "password", "forgot"], "response": "Please use the 'Forgot Password' link on the login page."},
    {"keywords": ["monitor", "chart", "graph"], "response": "Check the specific device page for live charts."},
    {"keywords": ["alert", "warning", "alarm"], "response": "Alerts are sent automatically for overconsumption."},
    {"keywords": ["add device", "new device"], "response": "Contact admin to add a new device."},
    {"keywords": ["delete", "remove", "trash"], "response": "Device removal requires admin approval."},
    {"keywords": ["peak", "hours", "time"], "response": "Peak hours are 18:00 - 22:00."},
    {"keywords": ["save", "energy", "tips"], "response": "Turn off devices when not in use!"},
    {"keywords": ["bye", "goodbye"], "response": "Goodbye!"}
]

def process_rule(content: str):
    if not content:
        return None
    content_lower = content.lower()
    for rule in RULES:
        if any(keyword in content_lower for keyword in rule["keywords"]):
            return rule["response"]
    return None

def get_llm_response(content: str):
    """
    Calls Google Gemini API if configured, or generic LLM if URL provided.
    """
    # 1. Google Gemini API
    if GEMINI_API_KEY:
        try:
            url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key={GEMINI_API_KEY}"
            payload = {
                "contents": [{
                    "parts": [{"text": content}]
                }]
            }
            headers = {"Content-Type": "application/json"}
            
            print(f" [Gemini] Calling API...")
            response = requests.post(url, json=payload, headers=headers, timeout=10)
            
            if response.status_code == 200:
                data = response.json()
                # Extract text from Gemini response structure
                try:
                    text_response = data["candidates"][0]["content"]["parts"][0]["text"]
                    return text_response
                except (KeyError, IndexError):
                    return "I received a response from Gemini but needed help parsing it."
            else:
                print(f" [Gemini] API Error: {response.status_code} - {response.text}")
                return "I'm having trouble connecting to Gemini right now."
        except Exception as e:
            print(f" [Gemini] Connection Exception: {e}")
            return "My AI service is currently unavailable."

    # 2. Generic LLM (Ollama / OpenAI)
    if LLM_API_URL:
        try:
            payload = {
                "model": "llama3.2", 
                "prompt": content,
                "stream": False
            }
            headers = {"Content-Type": "application/json"}
            if LLM_API_KEY:
                headers["Authorization"] = f"Bearer {LLM_API_KEY}"

            print(f" [LLM] Calling API: {LLM_API_URL}")
            response = requests.post(LLM_API_URL, json=payload, headers=headers, timeout=10)
            
            if response.status_code == 200:
                data = response.json()
                return data.get("response") or data.get("choices", [{}])[0].get("message", {}).get("content") or "I received your message but couldn't parse the API response."
            else:
                print(f" [LLM] API Error: {response.status_code} - {response.text}")
                return "I'm having trouble connecting to my brain right now."
        except Exception as e:
            print(f" [LLM] Connection Exception: {e}")
            return "My AI service is currently unavailable."
    
    # 3. Fallback Mock
    return f"I am a simulated AI. You said: '{content}'. Please configure GEMINI_API_KEY or LLM_API_URL."

def start_rabbitmq_consumer():
    credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASS)
    parameters = pika.ConnectionParameters(RABBITMQ_HOST, credentials=credentials)
    
    while True:
        try:
            connection = pika.BlockingConnection(parameters)
            channel = connection.channel()
            channel.exchange_declare(exchange=EXCHANGE_NAME, exchange_type=ExchangeType.topic, durable=True)
            result = channel.queue_declare(queue=INPUT_QUEUE, durable=True)
            queue_name = result.method.queue

            # Listen ONLY to bot messages
            channel.queue_bind(exchange=EXCHANGE_NAME, queue=queue_name, routing_key="chat.bot")

            def callback(ch, method, properties, body):
                try:
                    message = json.loads(body)
                    sender_id = message.get("sender_id")
                    content = message.get("content")
                    
                    print(f" [Bot] Received: {content} from {sender_id}")
                    
                    # 1. Rules
                    response_text = process_rule(content)
                    
                    # 2. LLM
                    if not response_text:
                        response_text = get_llm_response(content)
                    
                    # 3. Reply
                    response_payload = {
                        "recipient_id": sender_id,
                        "content": response_text,
                        "sender_id": "system_bot", # Distinct sender implementation
                        "timestamp": str(threading.get_ident())
                    }
                    
                    channel.basic_publish(
                         exchange=EXCHANGE_NAME,
                         routing_key="chat.response", # General response channel
                         body=json.dumps(response_payload)
                    )
                    print(f" [Bot] Replied: {response_text}")

                except Exception as e:
                    print(f"Error: {e}")

            print(" [*] ChatBot waiting for 'chat.bot' messages.")
            channel.basic_consume(queue=queue_name, on_message_callback=callback, auto_ack=True)
            channel.start_consuming()
            
        except Exception as e:
            print(f"Retrying connection... {e}")
            time.sleep(5)

@app.on_event("startup")
async def startup_event():
    t = threading.Thread(target=start_rabbitmq_consumer, daemon=True)
    t.start()
