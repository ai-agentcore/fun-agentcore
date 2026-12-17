#!/usr/bin/env bash
# Disposable DB + backend. The old and new manually running instances are untouched.
set -euo pipefail
module_dir=$(cd "$(dirname "$0")" && pwd)
repo_dir=$(cd "$module_dir/.." && pwd)
run_dir=$(mktemp -d "${TMPDIR:-/tmp}/funagent-api-e2e.XXXXXX")
java_command=java
if [[ -n "${JAVA_HOME:-}" ]]; then java_command="$JAVA_HOME/bin/java"; fi
db_container=""
server_pid=""
finish() {
  if [[ -n "$server_pid" ]]; then kill "$server_pid" 2>/dev/null || true; wait "$server_pid" 2>/dev/null || true; fi
  if [[ -n "$db_container" ]]; then docker rm -f "$db_container" >/dev/null 2>&1 || true; fi
  echo "E2E logs and isolated build: $run_dir"
}
trap finish EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
mkdir -p "$run_dir/funagent-server"
cp "$repo_dir/pom.xml" "$run_dir/pom.xml"
cp "$repo_dir/funagent-server/pom.xml" "$run_dir/funagent-server/pom.xml"
cp -R "$repo_dir/funagent-server/src" "$run_dir/funagent-server/"
echo "Building the backend in a temporary directory..."
mvn -q -f "$run_dir/funagent-server/pom.xml" package -DskipTests -DskipFrontend=true -DskipCli=true >"$run_dir/build.log" 2>&1 || { echo "Build failed; see $run_dir/build.log"; exit 1; }
db_container=$(docker run -d --rm -p 127.0.0.1::3306 \
  -e MARIADB_ROOT_PASSWORD=e2e-db-root -e MARIADB_DATABASE=funagent_e2e \
  -e MARIADB_USER=funagent_e2e -e MARIADB_PASSWORD=e2e-db-password mariadb:10.11)
db_port=$(docker port "$db_container" 3306/tcp | awk -F: '{print $NF}')
for ((attempt=0; attempt<60; attempt++)); do
  if docker exec "$db_container" mariadb-admin ping -uroot -pe2e-db-root --silent >/dev/null 2>&1; then break; fi
  sleep 1
done
docker exec "$db_container" mariadb-admin ping -uroot -pe2e-db-root --silent >/dev/null
export FUNAGENT_ADMIN_USERNAME=admin
export FUNAGENT_ADMIN_PASSWORD='E2e-admin-123!'
# Port 0 lets the OS choose a free port; parse only the port number from startup logs.
(
  cd "$run_dir"
  export DB_HOST=127.0.0.1 DB_PORT="$db_port" DB_NAME=funagent_e2e DB_USERNAME=funagent_e2e DB_PASSWORD=e2e-db-password
  export ADMIN_NAME="$FUNAGENT_ADMIN_USERNAME" ADMIN_SECRET="$FUNAGENT_ADMIN_PASSWORD"
  export SERVER_PORT=0 JWT_SECRET=funagent-e2e-isolated-secret JWT_EXPIRATION=24h REGION_ID=cn-hangzhou
  exec "$java_command" -jar "$run_dir/funagent-server/target/funagent-server-1.0-SNAPSHOT.jar"
) >"$run_dir/backend.log" 2>&1 &
server_pid=$!
server_port=""
server_ready=false
for ((attempt=0; attempt<90; attempt++)); do
  if ! kill -0 "$server_pid" 2>/dev/null; then echo "Backend exited; see $run_dir/backend.log"; exit 1; fi
  server_port=$(sed -nE 's/.*Tomcat started on port\(s\): ([0-9]+).*/\1/p' "$run_dir/backend.log" | tail -1)
  if [[ -n "$server_port" ]] && curl -fsS --max-time 2 "http://127.0.0.1:$server_port/health" >/dev/null 2>&1; then server_ready=true; break; fi
  sleep 1
done
[[ "$server_ready" == true ]] || { echo "Backend readiness timed out"; exit 1; }
export FUNAGENT_BASE_URL="http://127.0.0.1:$server_port"
echo "Running API E2E against the disposable backend..."
cd "$repo_dir"
mvn -pl funagent-e2e-cases -Pe2e verify "$@"
if [[ "${FUNAGENT_E2E_CLI:-false}" == true ]]; then
  echo "Running CLI integration against the same disposable backend..."
  (
    cd "$repo_dir/funagent-cli"
    FUNAGENT_CLI_E2E_BASE_URL="$FUNAGENT_BASE_URL" \
      FUNAGENT_CLI_E2E_ADMIN="$FUNAGENT_ADMIN_USERNAME" \
      FUNAGENT_CLI_E2E_PASSWORD="$FUNAGENT_ADMIN_PASSWORD" \
      FUNAGENT_CLI_E2E_CLOUD=false \
      go test -tags integration ./cmd -run '^TestLiveCLI$' -count=1 -v
  )
fi
# Kept separate: this case installs dummy credentials and must never precede cloud reads.
mvn -pl funagent-e2e-cases -Pe2e-isolated-settings verify "$@"
