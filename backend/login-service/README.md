# CivicRise Login Service
Offers citizen registration, citizen/admin sign-in, BCrypt password hashing, signed JWT tokens, and a protected profile endpoint.

From C:\CivicRise_app in PowerShell, set demo admin credentials and a private token secret, then start the service:
    $env:ADMIN_NAME = "CivicRise Administrator"
    $env:ADMIN_EMAIL = "admin@civicrise.local"
    $env:ADMIN_PASSWORD = "Choose-A-Strong-Local-Password"
    $env:CIVICRISE_JWT_SECRET = "Use-A-Different-Secret-With-At-Least-32-Characters"
    docker compose up -d --build login-service

Public registration always creates a CITIZEN. The configured admin is created only if that email is not already in MongoDB.

Health: GET http://localhost:8081/actuator/health
Register: POST http://localhost:8081/api/auth/register
JSON: {"fullName":"Demo Citizen","email":"citizen@example.com","password":"Citizen-Password-123"}
Login: POST http://localhost:8081/api/auth/login
JSON: {"email":"citizen@example.com","password":"Citizen-Password-123"}
Profile: GET http://localhost:8081/api/auth/me with Authorization: Bearer <accessToken>

Tokens expire after 30 minutes by default. The fallback key in application.properties is local-development-only. Configure a private CIVICRISE_JWT_SECRET for deployment. The Gateway and other services must validate this token before relying on its role claim.
