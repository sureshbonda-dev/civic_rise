# CivicRise API Gateway

The API Gateway is the single HTTP entry point for the website.

| Website path | Forwarded service |
| --- | --- |
| /api/auth/** | Login Service |
| /api/reports/** | Report Service |
| /api/notifications/** | Notification Service |

All three services now run in Docker Compose. The Gateway reaches them by their Compose service names.

From C:\CivicRise_app, start the services with:

    docker compose up -d --build report-service api-gateway
    docker compose logs --tail 30 report-service api-gateway

The website will call the Gateway at http://localhost:8080.
