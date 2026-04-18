#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

DEFAULT_CONTAINERS=(
  "crackhash-mongodb-primary"
  "crackhash-mongodb-secondary-1"
  "crackhash-mongodb-secondary-2"
)

CONTAINER_NAME="${MONGO_CONTAINER_NAME:-}"
MONGO_URI="${MONGO_URI:-mongodb://mongodb-primary:27017,mongodb-secondary-1:27017,mongodb-secondary-2:27017/admin?replicaSet=rs0&readPreference=primaryPreferred}"

if ! command -v docker >/dev/null 2>&1; then
  echo "docker is required" >&2
  exit 1
fi

if [[ -z "${CONTAINER_NAME}" ]]; then
  for candidate in "${DEFAULT_CONTAINERS[@]}"; do
    if [[ "$(docker inspect -f '{{.State.Running}}' "${candidate}" 2>/dev/null || true)" == "true" ]]; then
      CONTAINER_NAME="${candidate}"
      break
    fi
  done
fi

if [[ -z "${CONTAINER_NAME}" ]]; then
  echo "No running MongoDB container found. Expected one of: ${DEFAULT_CONTAINERS[*]}" >&2
  exit 1
fi

if ! docker inspect "${CONTAINER_NAME}" >/dev/null 2>&1; then
  echo "MongoDB container not found: ${CONTAINER_NAME}" >&2
  echo "Expected a running docker-compose stack in ${PROJECT_ROOT}" >&2
  exit 1
fi

docker exec "${CONTAINER_NAME}" mongosh "${MONGO_URI}" --quiet --eval '
const status = rs.status();
const members = status.members.map(member => ({
  name: member.name,
  stateStr: member.stateStr,
  health: member.health,
  uptime: member.uptime,
  self: Boolean(member.self),
}));
const primary = members.find(member => member.stateStr === "PRIMARY");

print(`Replica set: ${status.set}`);
print(`Primary: ${primary ? primary.name : "n/a"}`);
print("");
print("Members:");
for (const member of members) {
  const marker = member.self ? "*" : " ";
  print(`${marker} ${member.name}`);
  print(`    state: ${member.stateStr}`);
  print(`    health: ${member.health}`);
  print(`    uptime: ${member.uptime}s`);
}
' "$@"
