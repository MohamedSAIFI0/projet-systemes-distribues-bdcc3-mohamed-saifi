# Deployment Guide

## Prerequisites

- Java Development Kit.
- Maven.
- Docker and Docker Compose.
- Access to the project source code.

## Infrastructure

The project uses Kafka and Keycloak for messaging and identity management.

## Deployment Steps

1. Clone the project repository.
2. Configure the required environment variables.
3. Start the infrastructure services using the provided Docker configuration.
4. Build the Spring Boot services.
5. Start the discovery service.
6. Start the API Gateway.
7. Start the remaining microservices.
8. Verify service availability.

## Verification

Check the health and availability of the deployed services before using the application.

**Note:** Refer to the actual project configuration files for service ports, environment variables and startup commands.
