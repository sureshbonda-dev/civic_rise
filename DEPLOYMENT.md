# CivicRise deployment guide

The production setup is a Docker Compose deployment for a Linux cloud VM with a public static IP. It keeps the application services and RabbitMQ private, serves the website through Caddy, and uses an authenticated external MongoDB connection. The current local Compose file remains for development. This production file targets a Linux VM or host that can run Docker Compose; hosted platforms with their own ingress may require platform-specific service definitions.

## Before deployment

1. Create a Linux VM that can run Docker Compose. Configure its firewall to allow inbound TCP ports 80 and 443 (and UDP 443 for HTTP/3). Restrict SSH access to your own IP. Do not expose the application service, RabbitMQ, Redis, or database ports.
2. Create a MongoDB Atlas cluster or another managed MongoDB service. Create a separate database user with `readWrite` access for each database: `civicrise_users`, `civicrise_reports`, `civicrise_notifications`, and `civicrise_sla`. Allow only the VM's static egress IP in the database network rules. Copy the authenticated connection URI for each database into the matching environment variable. Percent-encode special characters in URI usernames and passwords.
3. Configure automated database backups in the database provider and verify that you can restore a backup. If your chosen plan does not provide backups, schedule encrypted `mongodump` archives to storage outside the VM.
4. In GoDaddy DNS, point the root domain's A record to the VM's public IP. Point `www` to the root domain with a CNAME. Allow DNS to propagate before starting Caddy.
5. Copy `.env.production.example` to `.env.production`. Set a random JWT secret of at least 32 bytes, a strong admin password, strong RabbitMQ credentials, all four database URIs, the exact HTTPS domain, and the matching CORS origins. Prefer the cloud platform's private environment-variable/secret settings. On a plain VM, keep `.env.production` readable only by the deployment account (for example, `chmod 600 .env.production`); it is ignored by Git.

## Start the production stack

From the project root, run:

```bash
docker compose --env-file .env.production -f compose.production.yaml config --quiet
docker compose --env-file .env.production -f compose.production.yaml up --build -d
```

Open `https://yourdomain.com`. Caddy obtains and renews TLS certificates automatically after DNS resolves to the VM and ports 80/443 are reachable. The Nginx frontend routes `/api` to the internal API Gateway. Only Caddy publishes host ports; backend services and RabbitMQ have no public port mappings.

Check service status and logs:

```bash
docker compose --env-file .env.production -f compose.production.yaml ps
docker compose --env-file .env.production -f compose.production.yaml logs --tail 100
```

The first login-service startup seeds an administrator only when the configured admin email does not already exist. Changing `ADMIN_PASSWORD` later does not reset an existing account; use an authenticated admin password-change workflow before adding one.

Redis is optional and currently unused by the application. The production file starts it only when you explicitly enable the `cache` profile; it has no public port.

## Scope and remaining operational work

This configuration is intended for a course project or demonstration deployment. Before using it for a real municipal service, add operational monitoring, login throttling, a tested restore procedure, an account recovery process, and an email delivery provider if citizens must receive email.
