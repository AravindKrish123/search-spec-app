# SearchHub Catalog

A small React + Spring Boot product-prefix search app. The API performs filtering, sorting, exact counting, and pagination in MongoDB. Authentication, admin actions, and deployment are intentionally out of scope for this exercise.

## Run locally

Requirements: Java 8+, Maven 3.5+, Node.js 20+, npm, and Docker Desktop.

1. Start MongoDB: `docker compose up -d`
2. Start the API: `cd backend; mvn spring-boot:run`
3. In another terminal, start the UI: `cd frontend; npm install; npm run dev`
4. Open the Vite URL (normally `http://localhost:5173`).

The API listens on port 8080. The Vite development server proxies `/api` to it. On first startup, the API creates indexes and seeds 50,000 deterministic generated products plus the seven acceptance fixtures. The API rejects a partially populated database rather than silently mixing datasets.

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

For a local performance sample after starting MongoDB and the API, run `powershell -ExecutionPolicy Bypass -File .\scripts\benchmark.ps1`. It warms the endpoint, then reports p50, p95, and max for 60 sequential broad searches. Record machine details and inspect the query plan before treating timings as comparable. A real MongoDB run is required for explain-plan evidence; unit tests do not claim to prove database execution behavior.

## AI use and verification

AI assistance (Copilot in VS Code) was used to help implement and review the initial code. I inspected the generated changes and used the automated tests and build commands above to check the result. The benchmark and MongoDB query-plan check should be run on the target machine before making performance claims.
