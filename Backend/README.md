# Backend environment setup

Each microservice reads a local `.env` file when it starts. In a service directory, copy `.env.example` to `.env` and replace the example values with that service's real credentials. The `.env` file is ignored by Git; do not commit it. For deployments, provide the same variables through the hosting platform's secret/environment-variable settings.

Use the same strong, randomly generated `JWT_SECRET` in `api-gatway`, `auth-service`, `inventory-servic`, and `product--service`. Configure the real database, Redis/Valkey, and Kafka connection values for each service that uses them.

Credentials previously stored in configuration should be considered compromised: rotate the database, Redis/Valkey, and Kafka credentials, and replace the JWT secret. Changing files alone does not remove secrets from existing Git history or revoke already-issued credentials/tokens.
