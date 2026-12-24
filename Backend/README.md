# Backend environment setup

Each microservice reads a local `.env` file when it starts. In a service directory, copy `.env.example` to `.env` and replace the example values with that service's real credentials. The `.env` file is ignored by Git; do not commit it. For deployments, provide the same variables through the hosting platform's secret/environment-variable settings.

Use the same strong, randomly generated `JWT_SECRET` in `api-gatway`, `auth-service`, `inventory-servic`, and `product--service`. Configure the real database, Redis/Valkey, and Kafka connection values for each service that uses them.

Credentials previously stored in configuration should be considered compromised: rotate the database, Redis/Valkey, and Kafka credentials, and replace the JWT secret. Changing files alone does not remove secrets from existing Git history or revoke already-issued credentials/tokens.

## Local Actuator dashboard

Open `http://localhost:8080/actuator-dashboard.html` while the gateway and services are running. The page checks health and available metrics for all eight services on startup and every 15 seconds; choose a metric and press **Read** to view its current measurements. No JWT is needed.

Actuator exposes only health and metrics on loopback management ports `9080`-`9087`. CORS permits only the local dashboard origins (`http://localhost:8080` and `http://127.0.0.1:8080`), plus the opaque `null` origin for direct `file://` access. This is for local development only: keep management addresses bound to `127.0.0.1` and do not expose these ports publicly. For deployment, use a protected monitoring backend rather than allowing a `null` origin.
