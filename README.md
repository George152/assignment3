⚡ Energy Management System (Distributed Systems - Assignment 2) ⚡

This project implements an Energy Management System as required for the Distributed Systems course. It allows authenticated users to monitor and manage smart energy metering devices through a web interface. The system follows a microservices architecture, with containerized services orchestrated via Docker Compose and Traefik as the reverse proxy/API gateway.

📋 Contents

- [Architecture Overview](#️-architecture-overview)
- [Features](#-features)
- [Technologies Used](#️-technologies-used)
- [Prerequisites](#-prerequisites)
- [Configuration](#️-configuration)
- [Getting Started](#-getting-started)
- [Project Structure](#-project-structure)
- [API Documentation (Swagger UI)](#-api-documentation-swagger-ui)

🏛️ Architecture Overview
The system consists of several loosely coupled microservices:

- **Frontend (Web Client):** A React-based single-page application providing the user interface. It manages user interactions and enforces role-based access control.

- **Traefik (API Gateway & Reverse Proxy):** The single entry point for all incoming requests. It routes traffic to the appropriate backend service or the frontend.

- **Authentication Service:** Handles user registration and login, storing credentials securely and issuing JWT tokens.

- **User Management Service:** Provides CRUD operations for user profiles (like name and role).

- **Device Management Service:** Provides CRUD operations for smart energy metering devices and handles their assignment to users.

- **Monitoring Service:** A Python-based service that consumes energy consumption data from RabbitMQ, processes it, stores it in its own database, and pushes real-time updates to the frontend via WebSockets.

- **Message Broker (RabbitMQ):** Facilitates asynchronous communication between the Device Simulator and the Monitoring Service.

- **Databases:** Each backend service has its own dedicated PostgreSQL database for data persistence.

(For a visual representation, see the Deployment Diagram provided separately)

✨ Features

- **Role-Based Access Control:**

  - **Administrator:** Full CRUD operations on Users and Devices, including assigning devices to users.

  - **Client:** View devices assigned to their account and monitor their energy consumption in real-time.

- **Real-time Monitoring:** View live energy consumption charts updated via WebSockets.

- **Device Simulation:** A Python script simulates smart meter data and sends it to the system.

- **JWT Authentication:** Secure login mechanism via the Authentication Service.

- **Microservices Architecture:** Independent, scalable services for better maintainability.

- **Containerized Deployment:** Easily deployable using Docker and Docker Compose.

- **Centralized Request Routing:** Traefik manages incoming traffic efficiently.

🛠️ Technologies Used

- **Frontend:** React (Vite)
- **Backend Microservices:** Java 25 with Spring Boot 3 (Auth, User, Device), Python (Monitoring)
- **Message Broker:** RabbitMQ
- **Databases:** PostgreSQL
- **API Gateway/Reverse Proxy:** Traefik
- **Containerization:** Docker & Docker Compose
- **Database ORM:** Spring Data JPA (Hibernate), SQLAlchemy (Python)
- **Frontend HTTP Client:** Axios
- **Real-time Communication:** WebSockets

📋 Prerequisites

- Docker installed (Docker Desktop for Windows/Mac includes Docker Compose).
- Git (for cloning the repository).
- Python 3.x (for running the simulator locally, though it can also be containerized).

⚙️ Configuration
The system is configured using environment variables set in the `docker-compose.yml` file. For a standard run, you do not need to modify these.

| Purpose     | Env Var                 | Service            | Default Value                                     |
| :---------- | :---------------------- | :----------------- | :------------------------------------------------ |
| DB User     | `POSTGRES_USER`         | All DBs            | `postgres`                                        |
| DB Password | `POSTGRES_PASSWORD`     | All DBs            | `root`                                            |
| DB Name     | `POSTGRES_DB`           | All DBs            | `auth_db`, `user_management`, `device_management`, `monitoring_db` |
| JWT Secret  | `JWT_SECRET`            | Auth, User, Device | (Passed from environment)                         |
| Service URL | `SPRING_DATASOURCE_URL` | Java Services      | `jdbc:postgresql://<db-container>:5432/<db_name>` |
| RabbitMQ    | `RABBITMQ_HOST`         | Monitoring         | `rabbitmq`                                        |

🚀 Getting Started

1.  **Clone the Repository:**

    ```bash
    git clone <your-repository-url>
    cd <repository-folder-name>
    ```

2.  **Create Environment File:**
    Create a `.env` file in the root directory of the project and add a secret key for JWT token generation.

    ```env
    JWT_SECRET=your-super-secret-key-that-is-long-and-secure
    ```

3.  **Build and Run Services:**
    This command will build the Docker images for all services and start the containers.

    ```bash
    docker-compose up --build -d
    ```

    - `--build`: Forces rebuilding of images. Useful after code changes.
    - `-d`: Runs containers in detached mode (in the background).

    _Note: You do not need to create the databases manually. Docker Compose will automatically create the PostgreSQL containers and databases based on the environment variables._

4.  **Access the Application:**

    - The **Frontend Application** is accessible at: http://localhost
    - The **Traefik Dashboard** (for monitoring routes) is available at: http://localhost:8080

5.  **Default Admin User:**

    The system does not create a default user. The first user must be registered via the frontend's Register/Login page.

    **IMPORTANT:** The first user registered is automatically assigned the `ADMINISTRATOR` role. Subsequent users will be `CLIENT` by default.

6.  **Running the Device Simulator:**
    To generate data for the devices, you need to run the simulator script. Ensure you have Python installed.

    ```bash
    # Navigate to the generator directory (or root if script is there)
    # Install dependencies if needed (e.g., pika)
    pip install pika

    # Run the simulator
    python generator/simulator.py
    ```
    *Note: Ensure the simulator is configured to connect to the RabbitMQ port exposed by Docker (localhost:5672).*

7.  **Stopping the Application:**
    To stop all running containers:

    ```bash
    docker-compose down
    ```

    To stop and remove all data (databases will be reset):

    ```bash
    docker-compose down -v
    ```

📁 Project Structure

```
.
├── auth/                             # Authentication microservice (Spring Boot)
├── ds2025_spring_example_device/     # Device Management microservice (Spring Boot)
├── ds2025_spring_example_user/       # User Management microservice (Spring Boot)
├── monitoring_service_python/        # Monitoring microservice (Python)
├── frontend/
│   └── energy_management/            # Frontend application (React)
├── generator/                        # Device Data Simulator (Python)
├── dynamic/                          # Traefik dynamic configuration
├── logs/                             # Log files
├── docker-compose.yml                # Main Docker Compose file
├── traefik.yml                       # Traefik static configuration
└── README.md
```

📚 API Documentation (Swagger UI)
Each Spring Boot backend service provides automatic interactive API documentation. Access them via the following paths (routed by Traefik):

- **Auth Service:** http://localhost:8083/auth/swagger-ui/index.html

- **User Service:** http://localhost:8081/users/swagger-ui/index.html

- **Device Service:** http://localhost:8082/devices/swagger-ui/index.html
