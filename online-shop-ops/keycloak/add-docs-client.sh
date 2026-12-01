#!/usr/bin/env bash
set -eo pipefail

cd "$(dirname "$0")/.."
if [ -f .env ]; then
  set -a
  . ./.env
  set +a
fi
: "${KEYCLOAK_ADMIN:?set KEYCLOAK_ADMIN in .env}"
: "${KEYCLOAK_ADMIN_PASSWORD:?set KEYCLOAK_ADMIN_PASSWORD in .env}"
: "${DOCS_CLIENT_SECRET:?set DOCS_CLIENT_SECRET in .env}"

REALM=online-shop
DOCS_CLIENT=online-shop-docs
SWAGGER_CLIENT=online-shop-swagger
KCADM=(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh)
export MSYS_NO_PATHCONV=1

"${KCADM[@]}" config credentials --server http://localhost:8180 --realm master \
  --user "$KEYCLOAK_ADMIN" --password "$KEYCLOAK_ADMIN_PASSWORD" >/dev/null \
  || { echo "cannot log in to Keycloak: is it running and are KEYCLOAK_ADMIN / KEYCLOAK_ADMIN_PASSWORD from .env the right ones?" >&2; exit 1; }

kc() { "${KCADM[@]}" "$@" | tr -d '\r'; }
id_of() { kc get "$1" -r "$REALM" -q "$2" --fields id --format csv --noquotes | head -n 1; }

DOCS_ID=$(id_of clients "clientId=$DOCS_CLIENT")
if [ -z "$DOCS_ID" ]; then
  kc create clients -r "$REALM" -s "clientId=$DOCS_CLIENT" -s "name=Online Shop API documentation (oauth2-proxy)" \
    -s enabled=true -s publicClient=false -s "secret=$DOCS_CLIENT_SECRET" \
    -s standardFlowEnabled=true -s directAccessGrantsEnabled=false \
    -s 'redirectUris=["http://localhost/oauth2/callback"]' \
    -s 'attributes."pkce.code.challenge.method"=S256' \
    -s 'attributes."post.logout.redirect.uris"=http://localhost/swagger-ui/index.html' >/dev/null
else
  kc update "clients/$DOCS_ID" -r "$REALM" -s "secret=$DOCS_CLIENT_SECRET" >/dev/null
fi

if [ -z "$(id_of clients "clientId=$SWAGGER_CLIENT")" ]; then
  kc create clients -r "$REALM" -s "clientId=$SWAGGER_CLIENT" -s "name=Online Shop Swagger UI" \
    -s enabled=true -s publicClient=true -s standardFlowEnabled=true -s directAccessGrantsEnabled=false \
    -s 'redirectUris=["http://localhost/swagger-ui/oauth2-redirect.html"]' -s 'webOrigins=["http://localhost"]' \
    -s 'attributes."pkce.code.challenge.method"=S256' >/dev/null
fi

echo "Documentation clients are in place in realm $REALM"
