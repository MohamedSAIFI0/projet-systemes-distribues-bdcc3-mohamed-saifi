# eBanking System Architecture

## Overview

The eBanking application follows a microservices architecture. Each service is responsible for a specific business functionality.

## Main Components

- **API Gateway:** Central entry point for client requests.
- **Discovery Service:** Handles service registration and discovery.
- **Customer Service:** Manages customer information.
- **eBank Service:** Handles banking operations.
- **Credit Service:** Manages credit-related operations.
- **Chatbot Service:** Provides conversational assistance using an LLM.
- **Notification Service:** Processes notification events.
- **Audit Service:** Handles audit events.

## Communication

- REST APIs for synchronous communication.
- Apache Kafka for asynchronous event exchange.
- MCP for exposing tools to AI-based components.

## Security

Keycloak is used for authentication and authorization.

## Resilience

Resilience4j provides fault-tolerance mechanisms.
