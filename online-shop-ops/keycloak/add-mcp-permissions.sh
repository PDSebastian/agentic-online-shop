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

REALM=online-shop
MCP_CLIENT=online-shop-mcp
CUSTOMER_TOOLS=(products.search products.read categories.list orders.read-own)
ADMIN_TOOLS=("${CUSTOMER_TOOLS[@]}" orders.read)
KCADM=(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh)
export MSYS_NO_PATHCONV=1

"${KCADM[@]}" config credentials --server http://localhost:8180 --realm master \
  --user "$KEYCLOAK_ADMIN" --password "$KEYCLOAK_ADMIN_PASSWORD" >/dev/null \
  || { echo "cannot log in to Keycloak: is it running and are KEYCLOAK_ADMIN / KEYCLOAK_ADMIN_PASSWORD from .env the right ones?" >&2; exit 1; }

kc() { "${KCADM[@]}" "$@" | tr -d '\r'; }
id_of() { kc get "$1" -r "$REALM" -q "$2" --fields id --format csv --noquotes | head -n 1; }
scope_id() { kc get client-scopes -r "$REALM" --fields id,name --format csv --noquotes | awk -F, -v name="$1" '$2==name{print $1}'; }
has_id() { kc get "$1" -r "$REALM" --fields id --format csv --noquotes | grep -qx "$2"; }
mapper_id() { kc get "client-scopes/$1/protocol-mappers/models" -r "$REALM" --fields id,name --format csv --noquotes | awk -F, -v name="$2" '$2==name{print $1}'; }

MCP_ID=$(id_of clients "clientId=$MCP_CLIENT")
if [ -z "$MCP_ID" ]; then
  kc create clients -r "$REALM" -s "clientId=$MCP_CLIENT" -s "name=Online Shop MCP server" -s enabled=true -s bearerOnly=true >/dev/null
  MCP_ID=$(id_of clients "clientId=$MCP_CLIENT")
fi

EXISTING_ROLES=$(kc get "clients/$MCP_ID/roles" -r "$REALM" --fields name --format csv --noquotes)
for tool in "${ADMIN_TOOLS[@]}"; do
  grep -qx "$tool" <<<"$EXISTING_ROLES" || kc create "clients/$MCP_ID/roles" -r "$REALM" -s "name=$tool"
done
kc add-roles -r "$REALM" --rname CUSTOMER --cclientid "$MCP_CLIENT" $(printf -- '--rolename %s ' "${CUSTOMER_TOOLS[@]}")
kc add-roles -r "$REALM" --rname ADMIN --cclientid "$MCP_CLIENT" $(printf -- '--rolename %s ' "${ADMIN_TOOLS[@]}")

SCOPE_ID=$(scope_id mcp)
if [ -z "$SCOPE_ID" ]; then
  kc create client-scopes -r "$REALM" -s name=mcp -s protocol=openid-connect \
    -s 'description=Access to the online-shop MCP server' \
    -s 'attributes."include.in.token.scope"=true' -s 'attributes."display.on.consent.screen"=true' \
    -s 'attributes."consent.screen.text"=Use the online-shop MCP tools' >/dev/null
  SCOPE_ID=$(scope_id mcp)
  kc create "client-scopes/$SCOPE_ID/protocol-mappers/models" -r "$REALM" \
    -s 'name=online-shop-mcp audience' -s protocol=openid-connect -s protocolMapper=oidc-audience-mapper \
    -s "config.\"included.client.audience\"=$MCP_CLIENT" -s 'config."id.token.claim"=false' \
    -s 'config."access.token.claim"=true' -s 'config."introspection.token.claim"=true' >/dev/null
  kc create "client-scopes/$SCOPE_ID/protocol-mappers/models" -r "$REALM" \
    -s 'name=online-shop-mcp roles' -s protocol=openid-connect -s protocolMapper=oidc-usermodel-client-role-mapper \
    -s "config.\"usermodel.clientRoleMapping.clientId\"=$MCP_CLIENT" \
    -s 'config."claim.name"=resource_access.${client_id}.roles' -s 'config."jsonType.label"=String' \
    -s 'config."multivalued"=true' -s 'config."id.token.claim"=false' \
    -s 'config."access.token.claim"=true' -s 'config."introspection.token.claim"=true' >/dev/null
fi

has_id default-optional-client-scopes "$SCOPE_ID" || kc update "default-optional-client-scopes/$SCOPE_ID" -r "$REALM"

ROLES_SCOPE_ID=$(scope_id roles)
CLIENT_ROLES_MAPPER=$(mapper_id "$ROLES_SCOPE_ID" "client roles")
if [ -n "$CLIENT_ROLES_MAPPER" ]; then
  kc update "client-scopes/$ROLES_SCOPE_ID/protocol-mappers/models/$CLIENT_ROLES_MAPPER" -r "$REALM" \
    -s 'config."usermodel.clientRoleMapping.clientId"=account'
fi
AUDIENCE_RESOLVE_MAPPER=$(mapper_id "$ROLES_SCOPE_ID" "audience resolve")
if [ -n "$AUDIENCE_RESOLVE_MAPPER" ]; then
  kc delete "client-scopes/$ROLES_SCOPE_ID/protocol-mappers/models/$AUDIENCE_RESOLVE_MAPPER" -r "$REALM"
  kc create "client-scopes/$ROLES_SCOPE_ID/protocol-mappers/models" -r "$REALM" \
    -s 'name=account audience' -s protocol=openid-connect -s protocolMapper=oidc-audience-mapper \
    -s 'config."included.client.audience"=account' -s 'config."id.token.claim"=false' \
    -s 'config."access.token.claim"=true' -s 'config."introspection.token.claim"=true' >/dev/null
fi

for client in online-shop-cli online-shop-client; do
  CLIENT_ID=$(id_of clients "clientId=$client")
  if [ -n "$CLIENT_ID" ] && ! has_id "clients/$CLIENT_ID/optional-client-scopes" "$SCOPE_ID"; then
    kc update "clients/$CLIENT_ID/optional-client-scopes/$SCOPE_ID" -r "$REALM"
  fi
done

if [ -z "$(id_of clients "clientId=online-shop-mcp-client")" ]; then
  kc create clients -r "$REALM" -s clientId=online-shop-mcp-client -s "name=Online Shop MCP applications" \
    -s enabled=true -s publicClient=true -s standardFlowEnabled=true -s directAccessGrantsEnabled=false \
    -s 'redirectUris=["http://localhost/*","http://127.0.0.1/*"]' \
    -s 'attributes."pkce.code.challenge.method"=S256' >/dev/null
fi
MCP_APP_ID=$(id_of clients "clientId=online-shop-mcp-client")
has_id "clients/$MCP_APP_ID/optional-client-scopes" "$SCOPE_ID" || kc update "clients/$MCP_APP_ID/optional-client-scopes/$SCOPE_ID" -r "$REALM"

echo "MCP permissions are in place in realm $REALM"
