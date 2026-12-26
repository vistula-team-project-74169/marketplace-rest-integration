# Vistula Marketplace – Cross-Application REST API Integration

| | |
|---|---|
| **Student ID** | **74169** |
| **Partner's student ID** | **73599** |
| **My deployed application** | https://marketplace-rest-integration.onrender.com |
| **Partner's deployed application** | https://vistula-marketplace-rest-integration.onrender.com |
| **Partner's GitHub repository** | https://github.com/vistula-team-project-73599/vistula-marketplace-rest-integration |
| **My GitHub repository** | https://github.com/vistula-team-project-74169/marketplace-rest-integration |

---

## 1. Description

**Vistula Marketplace** is an online shop that sells **its own products** and also shows the products of an
**external supplier**: my partner's application.

- **Our products**: stored in **my own database** with full CRUD (create, read, update, delete), available
  in the web interface and through a REST API.
- **External supplier products**: fetched **by my backend** from **my partner's REST API** and shown in a
  separate, differently coloured section of the page. My application never accesses the partner's database.
- The integration works in **both directions**: my partner's application calls my `GET /api/products` in the
  same way.
- **Resilience:** if the partner API is down, slow or returns invalid data, the page still loads.
  The local section keeps working, the partner section shows a red *"Partner unavailable"* message,
  and the last successfully received partner data is shown, greyed out, with its timestamp.
- **Before a partner is connected** (`PARTNER_BASE_URL` not set), the partner section shows a neutral grey
  *"No partner connected yet"* message and everything else works. Connecting a partner later only needs
  the environment variable: no code change or rebuild.
- **No recursion:** `GET /api/products` returns **only local data** and never calls the partner,
  so the two applications cannot call each other in a loop.

### Technologies

| Part | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4 (Web MVC, Data JPA, Validation, Actuator) |
| Web interface | Thymeleaf (server-side HTML) + CSS |
| REST client | Spring `RestClient` with connect/read timeouts |
| Database | PostgreSQL in production (Supabase, free tier); H2 file database locally |
| Build | Maven (wrapper included, no installation needed) |
| Hosting | Render (free web service, Docker) |
| Tests | JUnit 5, MockMvc, plus a test that starts two real instances |

---

## 2. Architecture

```mermaid
flowchart LR
    subgraph A["Application A: Vistula Marketplace (student 74169)"]
        UA["Web interface<br/>Our products | External supplier products"]
        BA["Spring Boot backend<br/>/api/products (local only)<br/>PartnerApiClient"]
        DA[("PostgreSQL A<br/>products")]
        UA --> BA
        BA <--> DA
    end

    subgraph B["Application B: partner application (student 73599)"]
        UB["Web interface<br/>Own products | External supplier products"]
        BB["Partner backend<br/>/api/products (local only)<br/>REST client"]
        DB[("Database B<br/>products")]
        UB --> BB
        BB <--> DB
    end

    BA -- "HTTP GET /api/products (JSON)" --> BB
    BB -- "HTTP GET /api/products (JSON)" --> BA
```

<details>
<summary>Same diagram as text (if Mermaid is not rendered)</summary>

```
 Browser ──► ┌──────────── Application A (74169) ────────────┐        ┌──────────── Application B (partner) ──────────┐ ◄── Browser
             │ Web UI: Our products | External products      │        │ Web UI: Own products | External products      │
             │ Spring Boot backend                           │  GET   │ Partner backend                               │
             │   /api/products  (local data only)  ◄─────────┼────────┼── REST client                                │
             │   PartnerApiClient ───────────────────────────┼───────►│   /api/products  (local data only)            │
             └───────────────┬───────────────────────────────┘  GET   └───────────────┬───────────────────────────────┘
                             │ JPA                                                    │
                     ┌───────▼───────┐                                        ┌───────▼───────┐
                     │ PostgreSQL A  │   no direct access between databases    │  Database B   │
                     └───────────────┘                                        └───────────────┘
```
</details>

### Request flow (home page)

1. The browser opens `GET /` on my application.
2. My backend reads **my products** from **my database**.
3. My backend calls `GET {PARTNER_BASE_URL}/api/products` with timeouts (5 s connect, 10 s read).
4. On success the partner products are shown and kept in memory as the "last good copy".
   On failure the error is caught, and the page shows the status message plus the last good copy, if there is one.
5. The page is rendered with two clearly separated sections: blue = local, orange = partner.

---

## 3. Screenshots

> The first two screenshots show the two deployed applications connected to each other.
> The last two come from the local demo (section 6), where the partner can be switched off.

**My deployed application: local products and my partner's products**

![Local and external data](docs/screenshots/01-app-a-local-and-external.png)

**My partner's deployed application (73599) showing my products as its external data**

![Partner view](docs/screenshots/02-app-b-partner-view.png)

**Partner API unavailable: local features keep working, the last copy of the partner data is shown greyed out**

![Partner down](docs/screenshots/03-app-a-partner-down.png)

**Before a partner is configured**

![No partner yet](docs/screenshots/00-no-partner-yet.png)

---

## 4. REST API documentation

Base URL: `https://marketplace-rest-integration.onrender.com` (locally `http://localhost:8080`).
All bodies are JSON (`Content-Type: application/json`). Ready-made requests: [`api-requests.http`](api-requests.http).

| Method | Endpoint | Description | Success | Errors |
|---|---|---|---|---|
| GET | `/api/products` | **Local** products only (the endpoint the partner consumes) | 200 | |
| GET | `/api/products?name=mouse` | Filter by name (case-insensitive, partial) | 200 | |
| GET | `/api/products/{id}` | One product | 200 | 404, 400 |
| POST | `/api/products` | Create a product | 201 + `Location` | 400 |
| PUT | `/api/products/{id}` | Update a product | 200 | 400, 404 |
| DELETE | `/api/products/{id}` | Delete a product | 204 | 404 |
| GET | `/api/external-products` | What my backend currently receives from the partner (diagnostics) | 200 | |
| GET | `/api/info` | Student ID, application name, partner configuration | 200 | |
| GET | `/actuator/health` | Health check used by the hosting platform | 200 | |

### Shared JSON contract: Product

This is the format both applications agreed to expose on `GET /api/products` (details in [docs/API-CONTRACT.md](docs/API-CONTRACT.md)):

| Field | Type | Required | Notes |
|---|---|---|---|
| `id` | number | yes | ID in the owner's database |
| `name` | string | yes | max 100 characters |
| `description` | string or null | no | max 1000 characters |
| `category` | string or null | no | max 50 characters |
| `price` | number | yes | ≥ 0, 2 decimal places |
| `currency` | string | yes | ISO 4217 code, e.g. `PLN` |
| `stock` | integer | yes | ≥ 0 |
| `updatedAt` | string or null | no | ISO-8601 UTC timestamp |

### Examples

**GET /api/products** → `200 OK`

```bash
curl https://marketplace-rest-integration.onrender.com/api/products
```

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
    "updatedAt": "2026-12-21T18:04:26.861639Z"
  },
  {
    "id": 2,
    "name": "Mechanical Keyboard",
    "description": "Tenkeyless keyboard with brown switches",
    "category": "Electronics",
    "price": 349.00,
    "currency": "PLN",
    "stock": 10,
    "updatedAt": "2026-12-21T18:04:27.040912Z"
  }
]
```

**GET /api/products/1** → `200 OK`

```json
{ "id": 1, "name": "Wireless Mouse", "description": "Ergonomic 2.4 GHz mouse with silent clicks",
  "category": "Electronics", "price": 79.99, "currency": "PLN", "stock": 25, "updatedAt": "2026-12-21T18:04:26.861639Z" }
```

**POST /api/products** → `201 Created`, header `Location: /api/products/6`

```bash
curl -i -X POST https://marketplace-rest-integration.onrender.com/api/products \
     -H "Content-Type: application/json" \
     -d '{"name":"Webcam HD","description":"1080p webcam","category":"Electronics","price":189.99,"currency":"PLN","stock":12}'
```

```json
{ "id": 6, "name": "Webcam HD", "description": "1080p webcam", "category": "Electronics",
  "price": 189.99, "currency": "PLN", "stock": 12, "updatedAt": "2026-12-21T18:10:02.114Z" }
```

**PUT /api/products/1** → `200 OK` (same body as POST, returns the updated product)

**DELETE /api/products/5** → `204 No Content`

**Validation error** → `400 Bad Request`

```json
{
  "timestamp": "2026-12-21T18:11:40.513Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {
    "name": "Name is required",
    "price": "Price cannot be negative",
    "currency": "Currency must be a 3-letter ISO code, e.g. PLN",
    "stock": "Stock cannot be negative"
  }
}
```

**Not found** → `404 Not Found`

```json
{ "timestamp": "2026-12-21T18:12:03.020Z", "status": 404, "error": "Not Found", "message": "Product with id 999 not found" }
```

**GET /api/external-products** → `200 OK` (partner online)

```json
{
  "available": true,
  "stale": false,
  "products": [
    { "id": "1", "name": "USB-C Charger 65W", "description": "Fast charger for laptops and phones",
      "category": "Electronics", "price": 129.99, "currency": "PLN", "stock": 25 }
  ],
  "message": "Loaded 1 products from the partner API.",
  "source": "https://vistula-marketplace-rest-integration.onrender.com/api/products",
  "fetchedAt": "2026-12-21T18:05:04.692855900Z"
}
```

**GET /api/external-products**: partner offline (still `200 OK`, the outage is reported in the body)

```json
{
  "available": false,
  "stale": true,
  "products": [ "... last good copy ..." ],
  "message": "Partner API is unreachable or did not answer in time. Showing the last copy received.",
  "source": "https://vistula-marketplace-rest-integration.onrender.com/api/products",
  "fetchedAt": "2026-12-21T18:05:04.692855900Z"
}
```

**GET /api/info** → `200 OK`

```json
{
  "studentId": "74169",
  "application": "Vistula Marketplace",
  "version": "1.0.0",
  "productsEndpoint": "/api/products",
  "partner": { "studentId": "73599", "name": "Vistula Marketplace 73599", "baseUrl": "https://vistula-marketplace-rest-integration.onrender.com" }
}
```

---

## 5. Configuration

All settings are in `src/main/resources/application.properties` and can be overridden by environment variables:

| Property | Environment variable | Meaning |
|---|---|---|
| `partner.base-url` | `PARTNER_BASE_URL` | Base URL of the partner backend |
| `partner.products-path` | `PARTNER_PRODUCTS_PATH` | Partner endpoint, default `/api/products` |
| `partner.student-id` | `PARTNER_STUDENT_ID` | Shown in the UI |
| `partner.name` | `PARTNER_NAME` | Shown in the UI |
| `partner.app-url` / `partner.github-url` | `PARTNER_APP_URL` / `PARTNER_GITHUB_URL` | Footer links |
| `partner.connect-timeout` / `partner.read-timeout` | `PARTNER_CONNECT_TIMEOUT` / `PARTNER_READ_TIMEOUT` | Default `5s` / `10s` |
| `spring.datasource.*` | `SPRING_DATASOURCE_URL`, `..._USERNAME`, `..._PASSWORD` | Database |

The partner JSON reader is tolerant: it also accepts an object wrapping the array
(`{"products": [...]}`, `data`, `content`, `items`) and common alternative field names
(`title`, `quantity`, `stockQuantity`, ...), so small differences in the partner's format do not break the page.

---

## 6. Running locally

**Requirements:** JDK 21 or newer. Maven is **not** needed (the wrapper `mvnw` downloads it).

### IntelliJ IDEA

1. *File → Open…* → select the project folder (the one containing `pom.xml`) → *Open as Project*.
   Wait until Maven finishes importing.
2. *File → Project Structure → SDK*: choose JDK 21+.
3. In the run configuration drop-down (top right) choose one of:
   - **App A (8080)**: my application → http://localhost:8080
   - **App B - partner demo (8081)**: a second copy of the app acting as a local "partner"
   - **Both apps (A + B)**: starts both, so you can test both directions of the integration on one machine
4. Stop *App B* and refresh http://localhost:8080 to see how an unavailable partner is handled.

### Command line

```bash
./mvnw spring-boot:run                                              # App A on :8080 (Windows: mvnw.cmd ...)
./mvnw spring-boot:run -Dspring-boot.run.profiles=partner-demo      # App B on :8081 (second terminal)
```

Point the app at the real partner instead of the local demo:

```bash
PARTNER_BASE_URL=https://vistula-marketplace-rest-integration.onrender.com ./mvnw spring-boot:run
```

PowerShell: `$env:PARTNER_BASE_URL="https://vistula-marketplace-rest-integration.onrender.com"; .\mvnw.cmd spring-boot:run`

| URL | What |
|---|---|
| http://localhost:8080 | Web interface |
| http://localhost:8080/api/products | REST API |
| http://localhost:8080/h2-console | Local DB console (JDBC URL `jdbc:h2:file:./data/marketplace-8080`, user `sa`, no password) |

The local database is the file `./data/marketplace-8080.mv.db`. Delete the `data` folder to reset it to the sample products.

### Tests

```bash
./mvnw test
```

- `ProductRestControllerTests`: CRUD, validation (400), not found (404), and the page/API while the partner is unreachable
- `NoPartnerConfiguredTests`: the app runs normally before any partner URL is set
- `PartnerJsonParsingTests`: tolerant parsing of the partner's JSON
- `TwoApplicationsIntegrationTests`: starts **two real instances** on random ports, checks both directions over HTTP,
  then stops one and checks that the other keeps working and shows the cached data

---

## 7. Deployment (Render + Supabase, both free)

1. **Database:** create a free project at https://supabase.com and copy the **Session pooler** details
   (JDBC form: `jdbc:postgresql://<host>/<db>?sslmode=require`, user, password).
   The username must include the project reference (`postgres.<project-ref>`), otherwise the pooler answers
   `no tenant identifier provided`. Supabase pauses free projects after about a week without activity.
2. **App:** https://render.com → *New → Blueprint* → select this repository (`render.yaml` is detected),
   or *New → Web Service → Docker*. Set the environment variables:
   `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.
   To connect the partner, add `PARTNER_BASE_URL`, `PARTNER_STUDENT_ID`, `PARTNER_NAME`,
   `PARTNER_APP_URL`, `PARTNER_GITHUB_URL`. Render restarts the app and the partner section goes live.
3. Tables are created automatically on the first start and filled with sample products.
4. Check `https://<your-app>.onrender.com/actuator/health` → `{"status":"UP"}`.

> **Free-tier note:** a free Render service sleeps after 15 minutes without traffic, and the first request then takes
> ~30–60 s. If the partner is asleep, my page shows *"Partner unavailable"* (and the cached data, if any);
> a refresh a moment later shows live data. A free uptime monitor (e.g. UptimeRobot pinging `/actuator/health`
> every 10 minutes) keeps both apps awake during grading.

---

## 8. Project structure

```
src/main/java/com/vistula/marketplace/
├── MarketplaceApplication.java        # main class
├── AppProperties.java                 # app.* settings
├── product/                           # local products (own database)
│   ├── Product.java                   #   JPA entity
│   ├── ProductRepository.java
│   ├── ProductService.java            #   CRUD logic
│   ├── ProductRequest.java            #   input + validation rules
│   ├── ProductResponse.java           #   JSON output (API contract)
│   ├── ProductNotFoundException.java
│   └── DataSeeder.java                #   sample data on first start
├── external/                          # partner integration
│   ├── PartnerProperties.java         #   partner.* settings
│   ├── PartnerApiClient.java          #   HTTP call, timeouts, fallback, cache, tolerant JSON
│   ├── ExternalProduct.java
│   └── ExternalProductsResult.java
├── api/                               # REST API
│   ├── ProductRestController.java     #   /api/products
│   ├── ExternalProductRestController.java  # /api/external-products
│   ├── InfoController.java            #   /api/info
│   ├── ApiExceptionHandler.java       #   JSON errors
│   └── CorsConfig.java
└── web/ProductPageController.java     # HTML pages
src/main/resources/
├── application.properties             # default (local) config
├── application-partner-demo.properties# second local instance (port 8081)
├── application-prod.properties        # production profile
├── templates/                         # Thymeleaf pages
└── static/css/style.css
```
