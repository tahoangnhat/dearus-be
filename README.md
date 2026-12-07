# DearUs Backend

Spring Boot REST API for DearUs. Uses Java 17, PostgreSQL, Spring Data JPA and Flyway.

## Deploy to Render

This repository is the Render Blueprint repository. In Render, create a Blueprint from `tahoangnhat/dearus-be` and select its root `render.yaml`.

Deploy the frontend to Vercel first. During the Render Blueprint setup, enter the production Vercel origin for both `FRONTEND_ORIGIN` and `FRONTEND_URL` (for example `https://dearus-fe.vercel.app`, with no trailing slash), plus the admin email and a password of at least 12 characters. The service name is `dearus-api`; the frontend proxy expects `https://dearus-api.onrender.com`.

The Blueprint creates a paid Render PostgreSQL instance and a paid web service with a 1 GB persistent disk for uploaded photos. Render Free PostgreSQL expires after 30 days, and Free web services do not support persistent disks, so the Free plan cannot safely retain DearUs data long term.

After deployment, check `https://dearus-api.onrender.com/actuator/health`. To enable PayOS, add `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, and `PAYOS_CHECKSUM_KEY` in the Render service settings and register `https://dearus-api.onrender.com/api/payments/payos/webhook` as the HTTPS webhook.

## Run locally

Requirements: Java 17+, Maven, and PostgreSQL 17+.

Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`, then run:

```powershell
mvn spring-boot:run
```

The API listens on port 8080 by default. Flyway applies the schema migrations at startup.

## Main configuration

`FRONTEND_ORIGIN` and `FRONTEND_URL` must be the exact public Vercel origin. Set `SECURE_COOKIE=true` in production. Uploaded images are stored under `UPLOAD_DIR`; the Render Blueprint mounts persistent storage at `/app/data/uploads`.

See [REQUIREMENTS.md](https://github.com/tahoangnhat/dearus-fe/blob/main/REQUIREMENTS.md) for the product requirements.
