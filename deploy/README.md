# Deploy on an owner-controlled Linux server

Prerequisites: Docker Engine with Compose v2, a domain pointing to the server, ports 80/443 open, and persistent volumes/backups. No deployment has been performed. This is a single-host configuration, not an audited public production deployment.

From this directory, create `.env` from `.env.example` (chmod 600); fill in the real domain, a strong random DB password (`openssl rand -hex 32`) and a persistent JWT signing secret (`openssl rand -base64 32`). Do not commit them. Changing the JWT secret invalidates active access tokens. Do not reuse the development password.

```sh
docker compose --env-file .env config --quiet
docker compose --env-file .env up -d --build
docker compose ps
docker compose logs --tail=100 backend proxy
```

Caddy obtains HTTPS certificates when public DNS and firewall are correctly configured. Spring Boot and PostgreSQL are not published to the host. Verify TLS and an authenticated request before configuring the app with `https://YOUR_DOMAIN/api/v1`.

For a private deployment, restrict access to intended users. Before public exposure add rate limiting, registration abuse prevention, monitoring, retention/privacy controls and a tested recovery plan. Ensure the server is updated.

Backup regularly (encrypt and store off-host):

```sh
umask 077
docker compose exec -T postgres pg_dump -U taxelea -d taxelea -Fc > taxelea-backup.dump
```

Test restoration to a separate database. Preserve data volumes; never run `docker compose down -v` unless intentionally destroying all data. Update images deliberately and rerun integration tests before upgrades.
