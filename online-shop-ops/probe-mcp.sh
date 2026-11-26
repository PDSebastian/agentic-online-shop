#!/usr/bin/env bash
set -e
API_URL=${SHOP_API_URL:-http://localhost:8080}
MCP_URL=${MCP_URL:-http://localhost:8081/mcp}
: "${SHOP_EMAIL:?set SHOP_EMAIL to a registered user}"
: "${SHOP_PASSWORD:?set SHOP_PASSWORD to the password of that user}"

TOKEN=$(curl -sf -H 'Content-Type: application/json' -X POST "$API_URL/api/auth/login" \
  -d "{\"email\":\"$SHOP_EMAIL\",\"password\":\"$SHOP_PASSWORD\"}" | jq -r .token) \
  || { echo "login failed at $API_URL: is the api running and the user registered?" >&2; exit 1; }

H=(-s -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' -H "Authorization: Bearer $TOKEN")
HDR=$(mktemp)

curl "${H[@]}" -D "$HDR" -o /dev/null -X POST "$MCP_URL" \
  -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"probe-mcp","version":"0.1"}}}' \
  || { echo "cannot reach $MCP_URL: is online-shop-ai running?" >&2; exit 1; }
SID=$(grep -i '^mcp-session-id' "$HDR" | awk '{print $2}' | tr -d '\r')
if [ -z "$SID" ]; then
  echo "no Mcp-Session-Id from $MCP_URL (HTTP $(grep -m1 '^HTTP' "$HDR" | awk '{print $2}'))" >&2
  exit 1
fi
S=(-H "Mcp-Session-Id: $SID")

curl "${H[@]}" "${S[@]}" -o /dev/null -X POST "$MCP_URL" \
  -d '{"jsonrpc":"2.0","method":"notifications/initialized"}'

curl "${H[@]}" "${S[@]}" -X POST "$MCP_URL" -d '{"jsonrpc":"2.0","id":2,"method":"tools/list"}' \
  | sed 's/^data://' | grep '^{' | tail -1 | jq -r '.result.tools[].name'
