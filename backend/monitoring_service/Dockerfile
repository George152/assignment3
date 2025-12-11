FROM python:3.9-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

# Expose port for FastAPI
EXPOSE 8084

# Command to run the application
# We will run main.py which will start both the API and the Consumer thread
CMD ["python", "main.py"]
