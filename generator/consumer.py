import pika
import json


def main():
    connection = pika.BlockingConnection(
        pika.ConnectionParameters(
            host="localhost", credentials=pika.PlainCredentials("george", "root"))
    )
    channel = connection.channel()

    channel.exchange_declare(exchange="device_data", exchange_type="fanout")

    # Create a temporary queue for each consumer
    result = channel.queue_declare(queue="", exclusive=True)
    queue_name = result.method.queue

    channel.queue_bind(exchange="device_data", queue=queue_name)

    print("Consumer waiting for messages...")

    def callback(ch, method, properties, body):
        message = json.loads(body.decode())
        print(f"Received: {message}")

    channel.basic_consume(
        queue=queue_name,
        on_message_callback=callback,
        auto_ack=True
    )

    channel.start_consuming()


if __name__ == "__main__":
    main()
