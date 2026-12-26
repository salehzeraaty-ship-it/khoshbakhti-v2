#!/bin/sh
set -eu
cd "$(dirname "$0")"
if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required. Install Docker Engine and the Compose plugin first." >&2
  exit 1
fi
if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose plugin is required." >&2
  exit 1
fi
if [ ! -f .env ]; then cp .env.example .env; fi
set_value() {
  key="$1"; value="$2"
  if grep -q "^${key}=" .env; then
    sed -i "s|^${key}=.*|${key}=${value}|" .env
  else
    printf '%s=%s\n' "$key" "$value" >> .env
  fi
}
new_secret() { openssl rand -hex 32; }
DB_PASSWORD="$(grep '^DB_PASSWORD=' .env | cut -d= -f2- || true)"
case "$DB_PASSWORD" in ''|REPLACE_*|CHANGE_ME) DB_PASSWORD="$(new_secret)";; esac
set_value DB_PASSWORD "$DB_PASSWORD"
set_value DATABASE_URL "postgres://happywork:${DB_PASSWORD}@db:5432/happywork"
for key in JWT_SECRET OTP_SECRET ADMIN_BOOTSTRAP_TOKEN; do
  value="$(grep "^${key}=" .env | cut -d= -f2- || true)"
  case "$value" in ''|REPLACE_*|CHANGE_ME) value="$(new_secret)";; esac
  set_value "$key" "$value"
done
docker compose up -d --build
echo "Waiting for HappyWork API health check..."
i=0
while [ "$i" -lt 30 ]; do
  if docker compose exec -T api node -e "fetch('http://127.0.0.1:8080/health').then(r=>process.exit(r.ok?0:1)).catch(()=>process.exit(1))" >/dev/null 2>&1; then
    echo "HappyWork API and PostgreSQL are healthy."
    echo "Health endpoint: http://127.0.0.1:8080/health"
    echo "Keep backend/.env private; it contains server secrets."
    exit 0
  fi
  i=$((i+1)); sleep 2
done
echo "Startup did not become healthy. Inspect: docker compose logs --tail=100 db api" >&2
exit 1
