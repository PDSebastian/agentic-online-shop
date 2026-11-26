# online-shop

Magazin online complet: API Spring Boot, serviciu AI (server MCP + asistent RAG) și client React.

| Folder | Ce e | Port |
|---|---|---|
| `online-shop-api/` | Spring Boot 4.1, Java 21, MySQL, Flyway, JWT | 8080 |
| `online-shop-ai/` | Spring AI: server MCP + asistent RAG pe pgvector, Claude | 8081 |
| `online-shop-client/` | React + Vite + TypeScript + Tailwind + shadcn | 5173 |
| `online-shop-ops/` | docker compose cu tot sistemul | — |
| `online-shop-docs/` | contractul API, features, documentele asistentului | — |

## Pornire

```bash
cd online-shop-ops
cp .env.example .env
docker compose up -d --build
```

Înlocuiești valorile `<…>` din `.env` înainte de pornire. `ANTHROPIC_API_KEY` poate rămâne goală: magazinul și serverul MCP merg, doar asistentul răspunde cu 503.

Verificare: http://localhost:5173 (client), http://localhost:8080/swagger-ui.html (API; documentul exportat stă în `online-shop-docs/openapi.yaml`), http://localhost:8081/actuator/health (AI). Adminul e cel din `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

## Testele

```bash
cd online-shop-api && mvn verify
cd online-shop-ai && mvn verify
cd online-shop-client && npm ci && npm run lint && npm run build && npx playwright test
```

Testele de integrare (`*IT`) pornesc MySQL și pgvector în Docker, prin Testcontainers. Playwright pornește clientul pe portul 5174, ca să nu se bată cu cel din compose.

## Schema bazelor de date

MySQL: doar prin migrările Flyway din `online-shop-api/src/main/resources/db/migration/` (Hibernate doar validează). Excepție: tabelul de vectori din pgvector îl creează Spring AI la pornire (`initialize-schema: true`), fiindcă forma lui ține de biblioteca de vector store, nu de domeniul magazinului.

## Serverul MCP în Claude Code

```bash
export SHOP_TOKEN=$(curl -s -H 'Content-Type: application/json' \
  -d '{"email":"<email>","password":"<parola>"}' http://localhost:8080/api/auth/login | jq -r .token)
claude
```

`.mcp.json` din rădăcină înregistrează serverul `online-shop`; uneltele văd doar ce are voie utilizatorul din token. Proba fără Claude: `SHOP_EMAIL=<email> SHOP_PASSWORD=<parola> bash online-shop-ops/probe-mcp.sh`.

Harta features-urilor, cu commit-urile fiecăruia: `online-shop-docs/FEATURES.md`.
