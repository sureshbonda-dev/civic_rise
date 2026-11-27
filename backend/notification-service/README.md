# CivicRise Notification Service
Consumes report-created, report-status-changed, and report-escalated RabbitMQ events. It stores in-app notifications in MongoDB and exposes the signed-in user's notification list, unread count, and mark-read endpoint.
No paid notification API is required. Email delivery can be added later with SMTP configuration.
From C:\CivicRise_app: docker compose up -d --build notification-service
Health: http://localhost:8084/actuator/health
GET /api/notifications and GET /api/notifications/unread-count require Authorization: Bearer token.
