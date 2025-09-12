## Real Estate Microservices Platform

This project demonstrates a cloud-ready **Spring Boot microservices architecture** for an estate platform.  
It integrates multiple modern patterns and technologies to ensure **security, scalability, and resilience**.

---

### Key Features

- **Bearer Token Authentication Across Services**  
  All requests use **JWT Bearer tokens** signed by the `auth-service`.  
  Other services (`user-service`, `listing-service`, etc.) verify the same token to ensure cross-service security.

- **Service-to-Service Communication (Feign)**  
  Microservices call each other using **Spring Cloud OpenFeign**,  
  e.g. `user-service` calling `auth-service` for user deletion.

- **Event-Driven Communication (Kafka)**  
  User/account events are published to **Apache Kafka** (e.g. `user-deleted` topic),  
  allowing other services to react asynchronously for **eventual consistency**.

- **Caching with Redis**  
  Frequently accessed data (e.g. listing details) is cached in **Redis** for high performance.

- **Distributed Locking with Redis**  
  Critical update/delete operations use **Redisson locks** to avoid race conditions across replicas,  
  ensuring **data integrity** in a distributed environment.

- **Service Discovery (Eureka)**  
  Each microservice registers with **Netflix Eureka**, enabling dynamic service discovery.

- **API Gateway**  
  All external requests go through **Spring Cloud Gateway**,  
  routing `/api/auth/**`, `/api/users/**`, `/api/listings/**` to the correct service.

- **Observability with Actuator + Prometheus/Grafana**  
  Each service exposes **health checks** and **metrics** via Spring Boot Actuator,  
  which can be scraped by Prometheus and visualized in Grafana.

- **Containerization with Docker**  
  Each microservice is packaged as a **Docker image**,  
  enabling consistent builds and easy deployment across environments.

- **Orchestration with Kubernetes**  
  The platform runs on **Kubernetes**, with:
  - **Pods & Deployments** for scaling services
  - **Services (ClusterIP/NodePort/Ingress)** for networking and exposure
  - **ConfigMaps & Secrets** for configuration management
  - **Rolling updates & self-healing** for resilience

---

### Architecture Diagram

flowchart TD
    Client((Client)) --> Gateway[API Gateway]
    Gateway --> AuthService[Auth Service]
    Gateway --> UserService[User Service]
    Gateway --> ListingService[Listing Service]

    subgraph Infra[Infrastructure]
        Eureka[(Eureka Service Discovery)]
        Kafka[(Kafka Broker)]
        Redis[(Redis Cache / Lock)]
        MySQL[(MySQL Databases)]
    end

    AuthService --> MySQL
    UserService --> MySQL
    ListingService --> MySQL

    UserService -->|Feign| AuthService
    ListingService -->|Cache & Lock| Redis
    UserService -->|Events| Kafka
    AuthService -->|Events| Kafka
    ListingService -->|Events| Kafka

    AuthService <--> Eureka
    UserService <--> Eureka
    ListingService <--> Eureka
    Gateway <--> Eureka