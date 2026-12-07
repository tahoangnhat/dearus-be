#!/bin/sh
set -eu

# Render exposes its managed PostgreSQL connection as a postgresql:// URL.
# Spring's PostgreSQL driver expects the equivalent jdbc:postgresql:// URL.
if [ -z "${DB_URL:-}" ] && [ -n "${DATABASE_URL:-}" ]; then
  export DB_URL="jdbc:${DATABASE_URL}"
fi

exec java -XX:MaxRAMPercentage=70 -jar /app/app.jar
