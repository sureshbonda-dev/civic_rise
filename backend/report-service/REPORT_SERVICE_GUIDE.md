# CivicRise Report Service

This Spring Boot microservice owns civic report records. It uses MongoDB for durable report data and publishes report events to RabbitMQ for the later SLA and notification services.

## API routes

| Method | Route | Purpose |
|---|---|---|
| `POST` | `/api/reports` | Create a report |
| `GET` | `/api/reports` | List reports newest first |
| `GET` | `/api/reports/{id}` | Get one report |
| `PATCH` | `/api/reports/{id}/status` | Move a report to an allowed next status |
| `GET` | `/actuator/health` | Service health |

## Create report example

```json
{
  "reporterId": "demo-citizen-001",
  "title": "Large pothole on Main Road",
  "category": "POTHOLE",
  "description": "A deep pothole is blocking part of the road.",
  "latitude": 17.385,
  "longitude": 78.4867,
  "photoUrl": null
}
```

The `reporterId` field is temporary for local development. Replace it with identity from the Login Service token before deployment. The status route also needs admin authorization before it is exposed through the API Gateway.

## RabbitMQ events

The service publishes JSON messages to the durable `civicrise.events` topic exchange using `report.created` and `report.status.changed` routing keys. The SLA and Notification Services will bind their own queues later.

## Local connection defaults

The application expects MongoDB on `localhost:27017` and RabbitMQ on `localhost:5672`. These defaults are for local development. Set `MONGODB_URI`, `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, and `RABBITMQ_PASSWORD` as environment variables when running through Docker Compose.
