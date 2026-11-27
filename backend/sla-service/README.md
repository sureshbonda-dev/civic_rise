# CivicRise SLA Service
Consumes report-created and report-status-changed events from RabbitMQ, stores deadline records in MongoDB, checks overdue items every minute, and publishes report.escalated events.
Resolution targets: pothole 72h; streetlight 48h; waste/drainage 24h; other 120h. Escalations: Department Supervisor at the deadline, Municipal Officer 24h later, and City Commissioner 24h after that.
Start from C:\CivicRise_app: docker compose up -d --build sla-service
Health: http://localhost:8083/actuator/health
MongoDB database/collection: civicrise_sla.report_slas
RabbitMQ output routing key: report.escalated
