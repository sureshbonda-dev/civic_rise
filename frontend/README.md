# CivicRise Frontend

React and Vite website for the Citizen and Admin portals.

## Run locally

Start the backend using Docker Compose from C:\CivicRise_app, then run these commands in a second PowerShell window:

    cd C:\CivicRise_app\frontend
    npm install
    npm run dev

Open http://localhost:5173. During local development, Vite forwards /api requests to the API Gateway on port 8080.

## Run in Docker

From C:\CivicRise_app:

    docker compose up -d --build frontend
    docker compose logs --tail 20 frontend

Open http://localhost:5173. Nginx serves the built website and forwards /api requests to the Gateway over the Compose network.

The current UI supports account sign-in/registration, report submission with browser geolocation, report status tracking, admin status updates, and in-app notifications. Category assistance currently uses local keyword suggestions. Photo storage and an ML inference service are future integrations.
