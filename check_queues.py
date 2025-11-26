import requests
import json
import os

try:
    response = requests.get('http://localhost:15672/api/queues', auth=('george', 'root'))
    if response.status_code == 200:
        queues = response.json()
        print(f"Found {len(queues)} queues:")
        for q in queues:
            print(f"Queue: {q.get('name')}, Consumers: {q.get('consumers')}, Messages: {q.get('messages')}, Ready: {q.get('messages_ready')}, Unacked: {q.get('messages_unacknowledged')}")
    else:
        print(f"Failed to get queues. Status: {response.status_code}, Body: {response.text}")
except Exception as e:
    print(f"Error: {e}")
