# online-shop

Magazin online complet: API Spring Boot, serviciu AI (server MCP + asistent RAG) și un client: Angular.

| Folder | Ce e | Port |
|---|---|---|
| `online-shop-api/` | Spring Boot 4.1, Java 21, MySQL, Flyway, resource server Keycloak | 8080 (în rețeaua compose) |
| `online-shop-ai/` | Spring AI: server MCP + asistent RAG pe pgvector, Claude | 8081 (în rețeaua compose) |
| `online-shop-client-angular/` | Angular (standalone + signals) | 4200 |
| `online-shop-ops/` | docker compose cu tot sistemul (nginx, Keycloak, monitorizare) și realm-ul importat; un compose doar cu infrastructura, pentru `api` și `ai` din IDE; o suprapunere pentru un server cu HTTPS | 80 (443 pe server) |
| `online-shop-docs/` | contractul API, features, documentele asistentului | — |

## La tine pe calculator

Aici pornești magazinul pe calculatorul tău (Windows, Git Bash), te joci cu el ca să înțelegi ce face, pui asistentul pe cheia ta Anthropic și legi Claude Code la serverul MCP.

### Ce îți trebuie

- **Docker Desktop**, pornit, cu Compose v2.24 sau mai nou: `docker compose version`.
- **Cel puțin 4 GB RAM pentru Docker.** Pe Windows cu WSL 2, în `C:\Users\<tu>\.wslconfig`:

  ```ini
  [wsl2]
  memory=6GB
  ```

  apoi `wsl --shutdown` și repornești Docker Desktop.
- **Git Bash**: toate comenzile de mai jos se dau din Git Bash (are `openssl`, de care are nevoie scriptul de pornire).
- **Portul 80 liber**: `netstat -ano | findstr :80` în cmd nu trebuie să arate `LISTENING` pe `0.0.0.0:80`. Dacă îl ține IIS sau alt server, îl oprești.

### Pornirea

```bash
git clone git@github.com:PDSebastian/agentic-online-shop.git
cd agentic-online-shop/online-shop-ops
bash init-env.sh
docker compose up -d --wait
```

Dacă ai deja clona: `git pull` în ea, în loc de `git clone`.

- `init-env.sh` creează `.env` și generează singur parolele și secretele. Nu-l rulezi a doua oară peste un `.env` existent: scriptul refuză, iar parolele vechi sunt deja în bazele de date.
- `ANTHROPIC_API_KEY` din `.env` e goală la început: magazinul, documentația și serverul MCP merg, doar asistentul răspunde `503`. Cheia ta o pui mai jos, la „Asistentul”.
- Prima pornire durează câteva minute: se descarcă imaginile, iar serviciul `ai` descarcă modelul de embeddings. `--wait` se termină când merge http://localhost.
- `docker compose ps` → coloana `STATUS` arată `healthy` la `api`, `ai` și `keycloak`.

Contul de administrator:

```bash
bash create-admin.sh <email> <parola> "<Nume Prenume>"
```

### Ce vezi

| Adresa | Ce e | Cu ce cont |
|---|---|---|
| http://localhost:4200 | magazinul, clientul Angular: produse, căutare, coș, comenzi, partea de administrare | un cont nou, creat din pagina de login („Register”), sau contul de admin |
| http://localhost/swagger-ui.html | documentația API-ului | doar admin |
| http://localhost/grafana/ | monitorizarea: cereri, erori, latență, loguri | doar admin |
| http://localhost/admin/ | consola Keycloak | `KEYCLOAK_ADMIN` / `KEYCLOAK_ADMIN_PASSWORD` din `.env` |
| http://localhost/ | lista căilor publicate de nginx | — |

### Turul

1. **Ca un client.** Pe http://localhost:4200 îți faci un cont, cauți un produs, îl pui în coș, plasezi comanda și o vezi în „Comenzile mele”.
2. **Ca administrator.** Ieși, intri cu contul de admin: adaugi un produs, îl editezi, îl găsești filtrând pe categorie.
3. **API-ul.** Pe http://localhost/swagger-ui.html (cu contul de admin) încerci `GET /api/products`; fără login aceeași rută din browser merge, `GET /api/orders` dă `401`.
4. **O singură poartă.** `docker compose ps`: doar `nginx` publică porturi (80 și 4200); bazele și serviciile nu se văd din afară.
5. **Urma unei cereri.**

   ```bash
   curl -si http://localhost/api/products | grep -i x-request-id
   docker compose logs api | grep <id-ul primit>
   ```

   Același id apare în răspuns și în log.
6. **Monitorizarea.** Pe http://localhost/grafana/ (admin), dashboard-ul „Online Shop - servicii”: cererile pe care tocmai le-ai făcut, latența, logurile.
7. **De unde vin uneltele tale.** `online-shop-docs/FEATURES.md` dă commit-ul din spatele fiecărui feature. Alegi unul și îl citești:

   ```bash
   cd ..
   git show --stat <commit>
   ```

   De aici își scoate agentul skill-urile, în pașii din fișa ta (`agentic-docs/PASI.md`).

### Asistentul, cu cheia ta

Asistentul răspunde la întrebări despre magazin (RAG pe documentele din `online-shop-docs/`, plus uneltele MCP). Fiecare întrebare e un apel plătit din cheia ta Anthropic.

1. În `online-shop-ops/.env`:

   ```
   ANTHROPIC_API_KEY=<cheia ta>
   ANTHROPIC_MODEL=claude-haiku-5-5
   ```

   `claude-haiku-5-5` e cel mai ieftin; implicit e `claude-opus-5-5`, mult mai scump. `.env` nu intră niciodată în git.
2. Repornești doar serviciul `ai`, ca să citească `.env` din nou:

   ```bash
   docker compose up -d --wait ai
   ```

3. Pe http://localhost:4200, logat, „Asistent”: întrebi „ce monitoare aveți?” sau „ce politică de retur aveți?”.

nginx lasă cel mult 20 de întrebări pe minut de la aceeași adresă (plus o rafală de 10); peste ele primești `429`.

### Magazinul în Claude Code (MCP)

Serverul MCP al magazinului dă lui Claude cinci unelte: `search_products`, `get_product`, `list_categories`, `list_my_orders` și `get_order` (ultima doar pentru admin). Claude le folosește cu contul tău din magazin.

1. Din rădăcina acestui repo (unde stă `.mcp.json`) pornești `claude`. La prima pornire confirmi serverul `online-shop` din `.mcp.json`.
2. În `claude`: `/mcp` → `online-shop` → autentificare. Se deschide pagina de login a magazinului; intri cu contul tău (client sau admin), iar browserul te întoarce în Claude Code (portul 8765 trebuie să fie liber).
3. Întrebi: „ce categorii are magazinul?”, „caută un monitor de 27 de inch”, „ce comenzi am?”. Pe ecran apare unealta chemată (de exemplu `online-shop - search_products`).
4. Cu contul de admin merge și „arată-mi comanda 1”; cu un cont de client, `get_order` nici nu apare în listă (`/mcp` arată uneltele permise).

Fără browser, cu un token luat de mână (expiră după 15 minute):

```bash
export SHOP_TOKEN=$(curl -s -d grant_type=password -d client_id=online-shop-cli -d scope=mcp \
  --data-urlencode "username=<email>" --data-urlencode "password=<parola>" \
  http://localhost/realms/online-shop/protocol/openid-connect/token | jq -r .access_token)
claude mcp add --transport http --header "Authorization: Bearer $SHOP_TOKEN" online-shop-token http://localhost/mcp
```

Proba fără Claude: `SHOP_EMAIL=<email> SHOP_PASSWORD=<parola> bash online-shop-ops/probe-mcp.sh` afișează uneltele pe care le are contul.

### Oprire

```bash
docker compose down
```

păstrează datele pentru data viitoare (pornești din nou cu `docker compose up -d --wait`). `docker compose down -v` șterge și datele; după el, `create-admin.sh` se rulează din nou.

### Dacă ceva nu merge

| Ce vezi | Ce faci |
|---|---|
| `Bind for 0.0.0.0:80 failed: port is already allocated` | portul 80 e ocupat; vezi „Ce îți trebuie” |
| `ai` sau `api` repornește întruna (`docker compose ps` → `Restarting`) | prea puțină memorie pentru Docker; mărești `memory` în `.wslconfig` |
| `.env already exists, not overwriting it` | e normal la a doua rulare; nu-l ștergi, pornești direct cu `docker compose up -d --wait` |
| `--wait` se termină cu `unhealthy` | `docker compose logs <serviciu> --tail 50` și trimiți ieșirea profesorului |
| asistentul răspunde `503` | cheia Anthropic e goală sau `ai` n-a fost repornit după ce ai pus-o (`docker compose up -d --wait ai`) |
| asistentul răspunde `429` | ai trecut de 20 de întrebări pe minut; aștepți un minut |
| `/mcp` în Claude Code dă `401` sau nu se autentifică | portul 8765 e ocupat, sau tokenul de mână n-a fost luat cu `scope=mcp` ori a expirat |
