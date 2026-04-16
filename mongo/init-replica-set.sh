#!/usr/bin/env bash
set -euo pipefail

wait_for_mongo() {
  local host="$1"
  until mongosh --host "$host" --quiet --eval "db.adminCommand({ ping: 1 }).ok" >/dev/null 2>&1; do
    sleep 2
  done
}

wait_for_mongo "mongodb-primary:27017"
wait_for_mongo "mongodb-secondary-1:27017"
wait_for_mongo "mongodb-secondary-2:27017"

mongosh --host "mongodb-primary:27017" /scripts/init-replica-set.js
