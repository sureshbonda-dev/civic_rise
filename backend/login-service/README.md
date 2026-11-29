# CivicRise Login Service

Provides citizen registration, citizen/admin sign-in, BCrypt password hashing, JWT tokens, and a protected profile endpoint.

For local Docker setup, create `.env` from the project-root `.env.example` and follow the root [README](../../README.md). `CIVICRISE_JWT_SECRET` is required; the service has no fallback signing key. Keep `.env` and all real credentials out of Git.

Public registration always creates a CITIZEN. On first startup, the configured admin is created only if that email does not already exist in MongoDB. Changing `ADMIN_PASSWORD` does not update an existing account.

- Health: `GET http://localhost:8081/actuator/health`
- Register: `POST http://localhost:8081/api/auth/register`
- Login: `POST http://localhost:8081/api/auth/login`
- Profile: `GET http://localhost:8081/api/auth/me` with `Authorization: Bearer <accessToken>`

Tokens expire after 30 minutes by default. The API Gateway and downstream services validate the JWT signature and issuer before using its role claim.
