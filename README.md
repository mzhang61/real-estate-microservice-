## Real Estate Microservices Platform

This project demonstrates a cloud-ready **Spring Boot microservices architecture** for an estate platform.  
It integrates multiple modern patterns and technologies to ensure **security, scalability, and resilience**.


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
  Critical update/delete operations use **Redisson locks** to avoid race conditions across replicas.

- **Service Discovery (Eureka)**  
  Each microservice registers with **Netflix Eureka**, enabling dynamic service discovery.

- **API Gateway**  
  All external requests go through **Spring Cloud Gateway**,  
  routing `/api/auth/**`, `/api/users/**`, `/api/listings/**` to the correct service.

- **Observability with Actuator + Prometheus/Grafana**  
  Each service exposes **health checks** and **metrics** via Spring Boot Actuator,  
  which can be scraped by Prometheus and visualized in Grafana.