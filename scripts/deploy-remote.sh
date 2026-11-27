#!/bin/bash
# Se ejecuta EN la EC2 (via SSM). Uso: deploy-remote.sh <servicio> <registry> <region>
set -eu
export HOME=/root
SERVICE="$1"; REGISTRY="$2"; REGION="$3"
DIR=/opt/booknet

mkdir -p "$DIR"
cp /tmp/compose.yml "$DIR/docker-compose.yml"
cd "$DIR"

[ -f .env ] || { echo "ERROR: falta $DIR/.env"; exit 1; }

aws ecr get-login-password --region "$REGION" | docker login --username AWS --password-stdin "$REGISTRY"

# Primera vez: borra el contenedor viejo creado con 'docker run' (no es de compose)
if docker inspect "$SERVICE" >/dev/null 2>&1; then
  PROJECT="$(docker inspect -f '{{index .Config.Labels "com.docker.compose.project"}}' "$SERVICE")"
  if [ -z "$PROJECT" ]; then docker rm -f "$SERVICE"; fi
fi

docker compose pull "$SERVICE"
docker compose up -d "$SERVICE"

# Espera a que Spring diga "Started ..." (si no, falla el deploy)
for i in $(seq 1 24); do
  if docker logs "$SERVICE" 2>&1 | grep -q "Started "; then
    echo "OK: $SERVICE levanto correctamente"
    docker image prune -f >/dev/null 2>&1 || true
    exit 0
  fi
  sleep 5
done

echo "ERROR: $SERVICE no levanto. Ultimos logs:"
docker logs --tail 50 "$SERVICE" 2>&1
exit 1
