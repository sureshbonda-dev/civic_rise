# CivicRise

CivicRise is a citizen-driven civic issue reporting platform. Citizens can submit geotagged reports with photos, follow issue status, and confirm or reopen a resolution. Administrators can review reports, group nearby reports of the same category, and manage resolution workflows. Background services handle notifications and SLA escalation.

## Architecture

- **Frontend:** React and Vite, served by Nginx
- **API Gateway:** Spring Boot routes browser API requests to backend services
- **Login Service:** registration, login, JWTs, and user profiles
- **Report Service:** report submission, images, nearby-report grouping, and resolution actions
- **Notification Service:** in-app notifications
- **SLA Service:** deadline tracking and escalation events
- **Storage and messaging:** MongoDB and RabbitMQ; Redis is included in the local Compose setup
- **Containers:** Docker Compose

## Run locally on Windows

1. Copy `.env.example` to `.env`.
2. Replace every `CHANGE_ME` value in `.env`. Use a random JWT secret of at least 32 bytes. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` if you want the service to seed an administrator account on an empty database.
3. From this folder, run:

   ```powershell
   docker compose up --build -d
   ```

4. Open the website at `http://localhost:5173`.

The local API Gateway is at `http://localhost:8080`. API documentation is available at:

- Login: `http://localhost:8081/swagger-ui/index.html`
- Reports: `http://localhost:8085/swagger-ui/index.html`
- Notifications: `http://localhost:8084/swagger-ui/index.html`

Use `docker compose logs -f` to follow service logs and `docker compose down` to stop the containers. The database and message broker data are stored in named Docker volumes.

## Configuration and deployment

`.env` is for local secrets and is excluded from Git. Do not commit real credentials or reuse the example values. The checked-in Compose configuration is for local development: it binds ports to localhost and uses local MongoDB. A public deployment needs a cloud-specific configuration with managed credentials, private database and broker access, HTTPS, and the final website domain in the allowed-origin settings.

Notifications are currently in-app; email delivery needs SMTP configuration.


For the cloud VM setup, DNS, HTTPS, and database requirements, see [DEPLOYMENT.md](DEPLOYMENT.md).
