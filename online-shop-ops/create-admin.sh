#!/usr/bin/env bash
set -e

if [ "$#" -ne 3 ]; then
  echo "usage: create-admin.sh <email> <password> <full name>" >&2
  exit 1
fi

EMAIL=$1
PASSWORD=$2
FULL_NAME=$3
FIRST_NAME=${FULL_NAME%% *}
LAST_NAME=${FULL_NAME#* }
if [ "$LAST_NAME" = "$FULL_NAME" ]; then
  LAST_NAME=$FIRST_NAME
fi

cd "$(dirname "$0")"
if [ -f .env ]; then
  set -a
  . ./.env
  set +a
fi
: "${KEYCLOAK_ADMIN:?set KEYCLOAK_ADMIN in .env}"
: "${KEYCLOAK_ADMIN_PASSWORD:?set KEYCLOAK_ADMIN_PASSWORD in .env}"

REALM=online-shop
KCADM=(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh)
export MSYS_NO_PATHCONV=1

"${KCADM[@]}" config credentials --server http://localhost:8180 --realm master \
  --user "$KEYCLOAK_ADMIN" --password "$KEYCLOAK_ADMIN_PASSWORD" >/dev/null \
  || { echo "cannot log in to Keycloak: is it running and are KEYCLOAK_ADMIN / KEYCLOAK_ADMIN_PASSWORD from .env the right ones?" >&2; exit 1; }

USER_ID=$("${KCADM[@]}" get users -r "$REALM" -q "email=$EMAIL" -q exact=true --fields id --format csv --noquotes | tr -d '\r' | head -n 1)

if [ -z "$USER_ID" ]; then
  "${KCADM[@]}" create users -r "$REALM" \
    -s "username=$EMAIL" -s "email=$EMAIL" -s emailVerified=true -s enabled=true \
    -s "firstName=$FIRST_NAME" -s "lastName=$LAST_NAME" >/dev/null
  USER_ID=$("${KCADM[@]}" get users -r "$REALM" -q "email=$EMAIL" -q exact=true --fields id --format csv --noquotes | tr -d '\r' | head -n 1)
  echo "created user $EMAIL"
else
  "${KCADM[@]}" update "users/$USER_ID" -r "$REALM" \
    -s emailVerified=true -s enabled=true \
    -s "firstName=$FIRST_NAME" -s "lastName=$LAST_NAME" >/dev/null
  echo "user $EMAIL already exists, updated"
fi

"${KCADM[@]}" set-password -r "$REALM" --userid "$USER_ID" --new-password "$PASSWORD"
"${KCADM[@]}" add-roles -r "$REALM" --uid "$USER_ID" --rolename ADMIN
echo "$EMAIL has the ADMIN role"
