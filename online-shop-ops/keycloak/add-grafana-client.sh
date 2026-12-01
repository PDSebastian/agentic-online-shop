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
: "${GRAFANA_CLIENT_SECRET:?set GRAFANA_CLIENT_SECRET in .env}"

REALM=online-shop
GRAFANA_CLIENT=online-shop-grafana
KCADM=(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh)
export MSYS_NO_PATHCONV=1

"${KCADM[@]}" config credentials --server http://localhost:8180 --realm master \
  --user "$KEYCLOAK_ADMIN" --password "$KEYCLOAK_ADMIN_PASSWORD" >/dev/null \
  || { echo "cannot log in to Keycloak: is it running and are KEYCLOAK_ADMIN / KEYCLOAK_ADMIN_PASSWORD from .env the right ones?" >&2; exit 1; }

kc() { "${KCADM[@]}" "$@" | tr -d '\r'; }
id_of() { kc get "$1" -r "$REALM" -q "$2" --fields id --format csv --noquotes | head -n 1; }

GRAFANA_ID=$(id_of clients "clientId=$GRAFANA_CLIENT")
if [ -z "$GRAFANA_ID" ]; then
  kc create clients -r "$REALM" -s "clientId=$GRAFANA_CLIENT" -s "name=Online Shop Grafana" \
    -s enabled=true -s publicClient=false -s "secret=$GRAFANA_CLIENT_SECRET" \
    -s standardFlowEnabled=true -s directAccessGrantsEnabled=false \
    -s 'redirectUris=["http://localhost/grafana/login/generic_oauth"]' \
    -s 'attributes."pkce.code.challenge.method"=S256' \
    -s 'attributes."post.logout.redirect.uris"=http://localhost/grafana/' >/dev/null
  GRAFANA_ID=$(id_of clients "clientId=$GRAFANA_CLIENT")
else
  kc update "clients/$GRAFANA_ID" -r "$REALM" -s "secret=$GRAFANA_CLIENT_SECRET" >/dev/null
fi

ROLES_MAPPER=$(kc get "clients/$GRAFANA_ID/protocol-mappers/models" -r "$REALM" --fields name --format csv --noquotes | grep -x 'realm roles' || true)
if [ -z "$ROLES_MAPPER" ]; then
  kc create "clients/$GRAFANA_ID/protocol-mappers/models" -r "$REALM" \
    -s 'name=realm roles' -s protocol=openid-connect -s protocolMapper=oidc-usermodel-realm-role-mapper \
    -s 'config."claim.name"=realm_access.roles' -s 'config."jsonType.label"=String' \
    -s 'config."multivalued"=true' -s 'config."id.token.claim"=true' \
    -s 'config."access.token.claim"=true' -s 'config."userinfo.token.claim"=true' \
    -s 'config."introspection.token.claim"=true' >/dev/null
fi

echo "Grafana client is in place in realm $REALM"
