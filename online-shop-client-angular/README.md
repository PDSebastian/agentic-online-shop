# online-shop-client-angular

Clientul Angular 22 al magazinului: catalog, formular produs, login și register, coș și comenzi, asistent. Autentificare prin Keycloak (redirect, PKCE), stare cu signals, Tailwind 4.

## Comenzi

| Comandă | Ce face |
|---|---|
| `npm ci` | instalează dependențele |
| `npm start` | dev server pe http://localhost:4200 |
| `npm run build` | build de producție în `dist/online-shop-client-angular/browser` |
| `npm run lint` | ESLint (TypeScript + șabloane Angular) |
| `npm test` | teste unitare (Vitest) |
| `npx playwright test` | teste e2e pe portul 4201, cu API-ul mock-uit și fără Keycloak |

Cere Node `^22.22.3`, `^24.15` sau `>=26`.

## Configurare

Adresele stau într-un singur loc, `public/config.json`, citit la pornire (se poate schimba fără rebuild):

```json
{ "apiUrl": "http://localhost", "aiUrl": "http://localhost",
  "keycloakUrl": "http://localhost", "realm": "online-shop", "clientId": "online-shop-client" }
```

Api, ai și Keycloak stau în spatele aceluiași nginx (portul 80), deci cele trei adrese coincid, fără slash la final; căile (`/api/assistant/`, `/api/`, `/realms/`) le alege nginx.

## Porturi

| Port | Ce |
|---|---|
| 4200 | `npm start` și containerul (`4200:80`) |
| 4201 | serverul pornit de Playwright |
| 80 | nginx din `online-shop-ops`: `/api/` (API), `/api/assistant/` (AI), `/realms/` (Keycloak: realm `online-shop`; client public `online-shop-client`, redirect-uri `http://localhost:4200/*` și `http://localhost:4201/*`) |

## Structură

```
src/app/
  core/     config, api (interceptori, ApiError), auth (AuthService, Keycloak, gardă)
  shared/   ui (butoane, carduri, tabel, dialog), layout, format
  features/ products, cart, orders, assistant, auth  (<feature>.types.ts, <feature>.api.ts, pagini)
```

## Autentificarea în teste

`ng serve --configuration e2e` înlocuiește `core/auth/auth.providers.ts` cu `auth.providers.e2e.ts`, care pune `FakeAuthService` în loc de Keycloak. Build-ul de producție nu conține serviciul fals. Testul își pornește sesiunea cu `sessionStorage['e2e-session']`; `login()` și `register()` duc la URL-urile Keycloak, interceptate de test.

## Docker

```bash
docker build -t agentic-online-shop-client-angular:2.1.0 .
docker run --rm -p 4200:80 agentic-online-shop-client-angular:2.1.0
```
