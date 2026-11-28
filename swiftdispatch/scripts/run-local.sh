#!/usr/bin/env bash
# Runs every service as a plain Java process (no Docker), using in-memory H2 databases.
# One instance per service; use docker compose to see multi-replica load balancing.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .run

echo "Building..."
mvn -q -B package -DskipTests

start() { # module
  echo "Starting $1"
  nohup java -jar "$1/target/app.jar" > ".run/$1.log" 2>&1 &
  echo $! > ".run/$1.pid"
}

start eureka-server
echo "Waiting for Eureka on :8761"
until curl -fs http://localhost:8761/actuator/health > /dev/null; do sleep 2; done

for m in auth-service shipment-service tracking-service notification-service api-gateway; do start "$m"; done

echo "Waiting for the gateway on :8080"
until curl -fs http://localhost:8080/actuator/health > /dev/null; do sleep 2; done
echo
echo "Backend up. Logs in .run/. Now run the UI:  cd frontend && npm install && npm run dev"
echo "Stop everything with:  scripts/stop-local.sh"
