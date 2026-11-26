# online-shop — features

Fiecare feature are commit-urile lui, în ordinea în care s-a construit: `git show <hash>` arată exact ce s-a scris.

## F1 — `Product` CRUD

Tiparul de endpoint de la A la Z, pe un singur domeniu.

| Pas | Commit |
|---|---|
| migrare Flyway, entitate, repository | `dba80c1` |
| servicii command / query + teste unit | `7d8ddc7` |
| controller + `GlobalExceptionHandler` (`ProblemDetail`) + teste `@WebMvcTest` | `3be7d84` |
| teste de integrare pe MySQL din Testcontainers | `382220a` |

Fișiere: `online-shop-api/src/main/java/ro/mycode/onlineshop/products/`, `system/`, `db/migration/V1__create_products.sql`.

## F2 — `Category` + căutare paginată

Același tipar a doua oară, plus relație, filtre și paginare în repository.

| Pas | Commit |
|---|---|
| migrare, servicii, căutare paginată pe produse | `af120a9` |
| controller | `fa2861d` |
| teste de integrare | `c91fe80` |

## F3 — login și permisiuni

| Pas | Commit |
|---|---|
| utilizatori, roluri, permisiuni, `GET /api/users/me` | `deff11d` |
| filtru JWT, securitate stateless, CORS, admin inițial | `6834631` |
| register și login | `6a006ae` |
| teste de integrare cu login real (401 / 403 / 201) | `74f6ad7` |

## F4 — coș și comenzi

| Pas | Commit |
|---|---|
| coș | `beb30ce` |
| plasare comandă (tranzacție, stoc), stări, listare admin | `6cf0417` |
| catalog de pornire (V5) | `2f39179` |
| teste de integrare pe fluxul complet | `a1bb017` |

## F5 — server MCP (`online-shop-ai`)

| Pas | Commit |
|---|---|
| serviciul nou, securitate JWT comună cu API-ul | `ff624bb` |
| clientul HTTP spre API | `4d0d973` |
| uneltele MCP | `661d300` |

## F6 — asistent RAG (`online-shop-ai`)

| Pas | Commit |
|---|---|
| documentele magazinului (`online-shop-docs/knowledge/`) | `acb4bea` |
| indexare pgvector, căutare, răspuns prin Claude | `6a6fed6` |
| imaginea Docker | `7494334` |
| prefixele E5, documente de produs în română, răspuns în text simplu | `cb64cbc` |

## U1–U5 — clientul React

Fiecare ecran stă în `online-shop-client/src/features/<feature>/`, cu aceeași formă: `types.ts` · `api.ts` · pagini.

| Ecran | Commit |
|---|---|
| schelet, `lib/api.ts`, componentele shadcn | `8591f0b` |
| U3 login + register, layout | `be401a0` |
| U1 catalog + U2 formular produs | `412666b` |
| U4 coș + comenzi | `8f52d61` |
| U5 asistent | `55a1d57` |
| teste Playwright | `1a2a039` |
| imaginea nginx | `c7fc797` |

## Ops

| Pas | Commit |
|---|---|
| compose: mysql + api | `e80f3b0` |
| variabilele de securitate și CORS pentru api | `a7810a6` |
| compose: pgvector, ai, client | `76aed66` |
| CI GitHub Actions (api, ai, client) | `ea861a9` |

## Reparații după verificarea cap-coadă

| Ce | Commit |
|---|---|
| secretele JWT și admin doar din env, fără valori implicite | `9642335` |
| fără utilizatorul generat de Spring Security în ambele servicii | `0dabc49` |
| erorile uneltelor MCP raportate o singură dată | `c5666c0` |
| aceeași cheie CORS și același mesaj 401 în ambele servicii | `4fca0eb` |
| 400 curat la parametri invalizi | `d652ede` |
| clientul: produse șterse în comenzi, Playwright pe portul lui | `42abb06` |
| documentul OpenAPI (titlu, versiune, Bearer) + exportul YAML public | `dbbb2ae` |
| `online-shop-docs/openapi.yaml` exportat din API | `eefeb90` |
