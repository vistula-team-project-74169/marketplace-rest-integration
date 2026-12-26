# API contract between Application A (74169) and Application B (partner)

Send this file to your partner. Both applications implement the **same endpoint** and the **same JSON**,
so each one can read the other's products.

## Endpoint every application must expose

```
GET {BASE_URL}/api/products
Accept: application/json
```

- Response: `200 OK`, `Content-Type: application/json`, body = **JSON array** of products.
- Returns **only the application's own products** from its own database.
  It must **not** include products fetched from the partner (this prevents an endless loop between the apps).
- No authentication is required (read-only public data).
- Should answer within a few seconds. The caller uses a 5 s connect timeout and a 10 s read timeout.

## Product object

| Field | JSON type | Required | Rules |
|---|---|---|---|
| `id` | number | yes | ID in the owner's database |
| `name` | string | yes | 1–100 characters |
| `description` | string / null | no | ≤ 1000 characters |
| `category` | string / null | no | ≤ 50 characters |
| `price` | number | yes | ≥ 0, max 2 decimal places (use a number, not a string) |
| `currency` | string | yes | 3-letter ISO code, e.g. `"PLN"` |
| `stock` | integer | yes | ≥ 0 |
| `updatedAt` | string / null | no | ISO-8601 UTC, e.g. `"2026-12-21T18:04:26Z"` |

Field names are **camelCase**. Unknown extra fields must be ignored by the consumer.

## Example response

```json
[
  {
    "id": 1,
    "name": "Wireless Mouse",
    "description": "Ergonomic 2.4 GHz mouse with silent clicks",
    "category": "Electronics",
    "price": 79.99,
    "currency": "PLN",
    "stock": 25,
    "updatedAt": "2026-12-21T18:04:26Z"
  }
]
```

An empty shop returns `[]`.

## Rules for the consuming side

1. Call the partner from the **backend**, never directly from the browser.
2. Use timeouts and catch every error (connection refused, timeout, HTTP 4xx/5xx, invalid JSON).
   On error, show a clear message; the local part of the page must keep working.
3. Display partner products in a **separate section**, clearly labelled as external data.
4. Never write to the partner's database or call its write endpoints as part of the integration.

## Deployed URLs

| | Application A | Application B |
|---|---|---|
| Student ID | 74169 | 73599 |
| Base URL | https://marketplace-rest-integration.onrender.com | https://vistula-marketplace-rest-integration.onrender.com |
| Products endpoint | `/api/products` | `/api/products` |
| Repository | https://github.com/vistula-team-project-74169/marketplace-rest-integration | https://github.com/vistula-team-project-73599/vistula-marketplace-rest-integration |
