# online-shop-client-vue

Clientul Vue 3 al magazinului: aceleași ecrane, rute și texte ca `online-shop-client` (React) și `online-shop-client-angular`. Autentificare prin Keycloak (redirect, PKCE), stare prin composables, Tailwind 4, fără bibliotecă de UI.

## Comenzi

| Comandă | Ce face |
|---|---|
| `npm ci` | instalează dependențele |
| `npm run dev` | dev server pe http://localhost:5174 |
| `npm run build` | type-check (`vue-tsc`) și build de producție în `dist/` |
| `npm run lint` | ESLint (TypeScript + Vue) |
| `npm run type-check` | doar `vue-tsc -b` |
| `npm test` | teste unitare (Vitest) |
| `npx playwright test` | teste e2e pe portul 5176, cu API-ul mock-uit și fără Keycloak |

Cere Node `^22.18` sau `>=24.11`.

## Configurare

Adresele stau într-un singur loc, `public/config.json`, citit la pornire înainte de montarea aplicației (se poate schimba fără rebuild). Dacă fișierul lipsește sau îi lipsește o cheie, aplicația arată „Aplicația nu a putut porni” cu motivul.

```json
{ "apiUrl": "http://localhost", "aiUrl": "http://localhost",
  "keycloakUrl": "http://localhost", "realm": "online-shop", "clientId": "online-shop-client" }
```

Api, ai și Keycloak stau în spatele aceluiași nginx (portul 80), deci cele trei adrese coincid, fără slash la final; căile (`/api/assistant/`, `/api/`, `/realms/`) le alege nginx.

## Porturi

| Port | Ce |
|---|---|
| 5174 | `npm run dev` și containerul (`5174:80`); nu rulează amândouă deodată |
| 5176 | serverul pornit de Playwright |
| 80 | nginx din `online-shop-ops`: `/api/` (API), `/api/assistant/` (AI), `/realms/` (Keycloak: realm `online-shop`; client public `online-shop-client`, redirect-uri `http://localhost:5174/*`) |

## Structură

```
src/
  core/     config (config.json), api (fetch, ApiError), auth (use-auth, auth-client Keycloak, gardă)
  shared/   ui (butoane, carduri, tabel, dialog), layout, format
  features/ products, cart, orders, assistant, auth  (<feature>.types.ts, <feature>.api.ts, pagini .vue)
```

## Autentificarea în teste

`vite --mode e2e` înlocuiește `core/auth/auth-client.ts` cu `auth-client.e2e.ts` (alias în `vite.config.ts`), care nu folosește Keycloak. Build-ul de producție nu conține clientul fals. Testul își pornește sesiunea cu `sessionStorage['e2e-session']`; `login()` și `register()` duc la URL-urile Keycloak, interceptate de test.

## Docker

```bash
docker build -t agentic-online-shop-client-vue:2.0.0 .
docker run --rm -p 5174:80 agentic-online-shop-client-vue:2.0.0
```
