# online-shop — contractul API

Contractul dintre `online-shop-api` (port 8080), `online-shop-ai` (port 8081) și `online-shop-client`. JSON peste tot, erori ca `ProblemDetail`.

## Erori

```json
{"status": 409, "title": "Conflict", "detail": "Product with name 'X' already exists"}
```

La 400 de validare apare și `errors`: `{"name": "must not be blank"}`.

| Cod | Când |
|---|---|
| 400 | corp invalid |
| 401 | fără token sau token invalid; email sau parolă greșite la login |
| 403 | token valid, fără permisiunea cerută |
| 404 | resursa nu există (sau nu e a ta) |
| 409 | regulă de business încălcată |

## Autentificare

Token JWT în `Authorization: Bearer <token>`.

| Rută | Acces | Corp | Răspuns |
|---|---|---|---|
| `POST /api/auth/register` | public | `{email, password, fullName}` | 201 `AuthResponse` |
| `POST /api/auth/login` | public | `{email, password}` | 200 `AuthResponse` |
| `GET /api/users/me` | autentificat | — | 200 `UserResponse` |

```
AuthResponse  {token, user: UserResponse}
UserResponse  {id, email, fullName, role, authorities: [string]}
```

Tokenul: HS256, semnat cu `JWT_SECRET` (text simplu, minimum 32 de caractere, cheia = octeții UTF-8). Claim-uri: `sub` = email, `role`, `authorities` = listă de permisiuni, `exp`. `online-shop-ai` validează același token cu același secret.

`register` creează mereu `CUSTOMER`. Email deja folosit → 409. Parola: minimum 8 caractere.

| Rol | Permisiuni |
|---|---|
| `CUSTOMER` | `CART_MANAGE`, `ORDER_CREATE`, `ORDER_READ_OWN` |
| `ADMIN` | toate cele de mai sus + `PRODUCT_WRITE`, `CATEGORY_WRITE`, `ORDER_READ_ALL`, `ORDER_MANAGE` |

## Categorii

| Rută | Acces | Corp | Răspuns |
|---|---|---|---|
| `GET /api/categories` | public | — | 200 `[CategoryResponse]`, sortate după nume |
| `GET /api/categories/{id}` | public | — | 200 / 404 |
| `POST /api/categories` | `CATEGORY_WRITE` | `{name}` | 201 + `Location` / 409 nume duplicat |
| `PUT /api/categories/{id}` | `CATEGORY_WRITE` | `{name}` | 200 / 404 / 409 |
| `DELETE /api/categories/{id}` | `CATEGORY_WRITE` | — | 204 / 404 / 409 dacă are produse |

```
CategoryResponse  {id, name}
```

## Produse

| Rută | Acces | Corp | Răspuns |
|---|---|---|---|
| `GET /api/products` | public | — | 200 `PageResponse<ProductResponse>` |
| `GET /api/products/{id}` | public | — | 200 / 404 |
| `POST /api/products` | `PRODUCT_WRITE` | `ProductRequest` | 201 + `Location` / 409 / 404 categorie |
| `PUT /api/products/{id}` | `PRODUCT_WRITE` | `ProductRequest` | 200 / 404 / 409 |
| `DELETE /api/products/{id}` | `PRODUCT_WRITE` | — | 204 / 404 |

Parametri la listă: `categoryId`, `search` (în nume, fără diferență de majuscule), `page` (implicit 0), `size` (implicit 12, maximum 50), `sort` (`name`, `price`, `createdAt`; implicit `name`), `direction` (`asc` / `desc`; implicit `asc`).

```
ProductRequest   {name, description, price, stock, categoryId}
ProductResponse  {id, name, description, price, stock, createdAt, category: CategoryResponse}
PageResponse<T>  {content: [T], page, size, totalElements, totalPages}
```

## Coș

Toate rutele cer `CART_MANAGE`; coșul e al utilizatorului din token.

| Rută | Corp | Răspuns |
|---|---|---|
| `GET /api/cart` | — | 200 `CartResponse` (gol dacă nu există) |
| `POST /api/cart/items` | `{productId, quantity}` | 200 `CartResponse`; adună cantitatea dacă produsul e deja în coș / 404 produs |
| `PUT /api/cart/items/{productId}` | `{quantity}` | 200 `CartResponse` / 404 dacă produsul nu e în coș |
| `DELETE /api/cart/items/{productId}` | — | 204 / 404 |

```
CartResponse      {items: [CartItemResponse], total}
CartItemResponse  {productId, name, unitPrice, quantity, lineTotal}
```

`quantity` ≥ 1.

## Comenzi

| Rută | Acces | Corp | Răspuns |
|---|---|---|---|
| `POST /api/orders` | `ORDER_CREATE` | — | 201 + `Location` `OrderResponse` / 409 coș gol / 409 stoc insuficient |
| `GET /api/orders` | `ORDER_READ_OWN` | — | 200 `[OrderResponse]`, cele mai noi primele |
| `GET /api/orders/{id}` | `ORDER_READ_OWN` | — | 200 / 404 dacă nu e a ta |
| `GET /api/admin/orders` | `ORDER_READ_ALL` | — | 200 `PageResponse<OrderResponse>` (`page`, `size`, `status`) |
| `PATCH /api/admin/orders/{id}/status` | `ORDER_MANAGE` | `{status}` | 200 / 404 / 409 tranziție nepermisă |

```
OrderResponse      {id, status, total, createdAt, customerEmail, items: [OrderItemResponse]}
OrderItemResponse  {productId, productName, unitPrice, quantity, lineTotal}
```

`productId` e `null` dacă produsul a fost șters între timp; numele și prețul rămân cele de la plasare.

Plasarea comenzii, într-o singură tranzacție: scade stocul, copiază prețul și numele în `order_items`, golește coșul.

Stări: `NEW → PAID → SHIPPED`; `NEW → CANCELLED` și `PAID → CANCELLED` readuc stocul. Orice altă tranziție → 409.

## Asistent (`online-shop-ai`, port 8081)

| Rută | Acces | Corp | Răspuns |
|---|---|---|---|
| `POST /api/assistant/ask` | autentificat (același token) | `{question}` | 200 `{answer, sources: [{title, excerpt}]}` |
| `POST /api/assistant/index` | `PRODUCT_WRITE` | — | 200 `{documents, chunks}` |

Serverul MCP: `POST /mcp` (Streamable HTTP), cu același token în `Authorization`. Uneltele de catalog merg pentru oricine e autentificat; uneltele de comenzi cheamă API-ul cu tokenul apelantului, deci văd doar ce are el voie.
