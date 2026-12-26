# SearchHub Catalog

A small React + Spring Boot product-prefix search app. The API performs filtering, sorting, exact counting, and pagination in MongoDB. Authentication, admin actions, and deployment are intentionally out of scope for this exercise.

## Run locally

Requirements: JDK 8+ (a JRE alone is not enough), Maven 3.5+, Node.js 20+, npm, and Docker Desktop.

1. Start MongoDB: `docker compose up -d`
2. Start the API: `cd backend; mvn spring-boot:run`
3. In another terminal, start the UI: `cd frontend; npm install; npm run dev`
4. Open the Vite URL (normally `http://localhost:5173`).

The API listens on port 8080. The Vite development server proxies `/api` to it. On first startup, the API creates indexes and seeds 50,000 deterministic generated products plus the seven acceptance fixtures. Wait until `Started SearchHubApplication` appears in the backend terminal before opening the UI; the API starts accepting HTTP requests while the initial seed is still running. The API rejects a partially populated database rather than silently mixing datasets.

Example request:

```text
GET http://localhost:8080/api/products/search?q=alpha&category=TOOLS&page=0&size=2
```

`docker compose down -v` removes the local MongoDB data and allows a clean reseed.

## Search and index choices

Search trims and lowercases the query with `Locale.ROOT`, then translates a literal prefix into a MongoDB string range. This avoids treating user input as a regular expression and allows the database to use the `nameKey` index. Every query includes `active=true`, applies the optional exact category, sorts by `nameKey` and `_id`, and applies a bounded MongoDB skip/limit. An exact count is run before pagination.

The indexes are `{active, nameKey, _id}` for broad/name-prefix search and `{active, category, nameKey, _id}` for category-filtered search. The category-first index reflects equality predicates before the sort key. Exact count and deep `skip` pagination are deliberate trade-offs for the specified response contract and page cap; cursor pagination could reduce deep-page work but would change the API.

## Checks

```text
cd backend
mvn test

cd ../frontend
npm test
npm run build
```

For a local performance sample after starting MongoDB and the API, run `powershell -ExecutionPolicy Bypass -File .\scripts\benchmark.ps1`. It warms the endpoint, then reports p50, p95, and max for 60 sequential broad searches.

### Local measurement

Measured 2026-12-26 on Windows, Intel Core i3-1115G4 @ 3.00 GHz, 7.8 GB RAM, MongoDB 7.0.50, and the 50,007-document seed:

| Requests | p50 | p95 | max |
| --- | ---: | ---: | ---: |
| 60 (after 5 warmups) | 50.4 ms | 76.7 ms | 107.6 ms |

These are warmed, sequential local HTTP timings and include the exact-count query. They are diagnostic, not a hardware-independent performance guarantee.

MongoDB `explain("executionStats")` evidence:

- Broad active-page query chose `active_name_id`; it examined 20 keys and 20 documents to return 20 sorted results (3 ms in that explain run).
- Exact count used `COUNT_SCAN` on `active_name_id`; it examined 42,864 keys for 42,863 active products and fetched no documents (118 ms in that explain run). Exact totals are a deliberate cost of the response contract.
- `alpha` + `TOOLS`, page size 2, chose `active_category_name_id`; it examined 2 keys and 2 documents (6 ms in that explain run).

Explain timings are single-run diagnostics and can differ from the warmed HTTP sample.

## AI use and verification

AI assistance (Copilot in VS Code) was used to help implement and review the initial code. I inspected the generated changes and used the automated tests and build commands above to check the result. The benchmark and MongoDB query-plan check should be run on the target machine before making performance claims.
