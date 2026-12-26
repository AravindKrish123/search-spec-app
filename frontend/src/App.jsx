import { useEffect, useRef, useState } from "react";

const PAGE_SIZE = 20;

function emptyResults(page = 0) {
  return { items: [], page, size: PAGE_SIZE, total: 0, totalPages: 0 };
}

export default function App() {
  const [input, setInput] = useState("");
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("");
  const [page, setPage] = useState(0);
  const [results, setResults] = useState(emptyResults());
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const latestRequest = useRef(0);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setQuery(input.trim());
      setPage(0);
    }, 300);
    return () => window.clearTimeout(timer);
  }, [input]);

  useEffect(() => {
    const controller = new AbortController();
    const requestId = ++latestRequest.current;
    const params = new URLSearchParams({
      q: query,
      page: String(page),
      size: String(PAGE_SIZE),
    });
    if (category) params.set("category", category);

    setLoading(true);
    setError("");

    fetch(`/api/products/search?${params}`, { signal: controller.signal })
      .then(async (response) => {
        if (!response.ok) {
          const body = await response.json().catch(() => null);
          throw new Error(body?.error || "Search failed. Please try again.");
        }
        return response.json();
      })
      .then((data) => {
        if (requestId === latestRequest.current) setResults(data);
      })
      .catch((requestError) => {
        if (requestError.name !== "AbortError" && requestId === latestRequest.current) {
          setError(requestError.message);
          setResults(emptyResults(page));
        }
      })
      .finally(() => {
        if (requestId === latestRequest.current) setLoading(false);
      });

    return () => controller.abort();
  }, [query, category, page]);

  function updateInput(event) {
    setInput(event.target.value);
  }

  function updateCategory(event) {
    setCategory(event.target.value);
    setPage(0);
  }

  const firstItem = results.total === 0 ? 0 : page * PAGE_SIZE + 1;
  const lastItem = Math.min((page + 1) * PAGE_SIZE, results.total);

  return (
    <main className="container catalog-shell py-4 py-md-5">
      <header className="mb-4">
        <p className="eyebrow mb-2">INVENTORY · CATALOG</p>
        <h1 className="h2 mb-2">Find a product</h1>
        <p className="text-secondary mb-0">
          Search active products by the beginning of their name.
        </p>
      </header>

      <section className="search-panel card border-0 shadow-sm mb-4" aria-label="Product search">
        <div className="card-body p-3 p-md-4">
          <div className="row g-3 align-items-end">
            <div className="col-12 col-md-8">
              <label className="form-label fw-semibold" htmlFor="product-query">
                Product name starts with
              </label>
              <input
                id="product-query"
                className="form-control form-control-lg"
                type="search"
                maxLength={100}
                value={input}
                onChange={updateInput}
                placeholder="Try Alpha or A+B"
                autoComplete="off"
              />
            </div>
            <div className="col-12 col-md-4">
              <label className="form-label fw-semibold" htmlFor="product-category">
                Category
              </label>
              <select
                id="product-category"
                className="form-select form-select-lg"
                value={category}
                onChange={updateCategory}
              >
                <option value="">All categories</option>
                <option value="TOOLS">Tools</option>
                <option value="OFFICE">Office</option>
                <option value="ELECTRONICS">Electronics</option>
              </select>
            </div>
          </div>
        </div>
      </section>

      <section aria-label="Search results">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
          <h2 className="h5 mb-0">Results</h2>
          <span className="text-secondary small" aria-live="polite">
            {loading ? "Searching…" : `${results.total.toLocaleString()} products`}
          </span>
        </div>

        {error && (
          <div className="alert alert-danger" role="alert">
            {error}
          </div>
        )}

        {!error && !loading && results.total === 0 && (
          <div className="empty-state card border-0">
            <div className="card-body text-center py-5">
              <h3 className="h6">No products found</h3>
              <p className="text-secondary mb-0">Try a different name or category.</p>
            </div>
          </div>
        )}

        {results.items.length > 0 && (
          <div className="table-responsive results-card card border-0 shadow-sm">
            <table className="table table-hover align-middle mb-0">
              <caption className="visually-hidden">Matching catalog products</caption>
              <thead>
                <tr>
                  <th scope="col">Product</th>
                  <th scope="col">Category</th>
                  <th scope="col" className="text-end">Price</th>
                </tr>
              </thead>
              <tbody>
                {results.items.map((product) => (
                  <tr key={product.id}>
                    <th scope="row" className="fw-medium">{product.name}</th>
                    <td><span className="category-pill">{product.category}</span></td>
                    <td className="text-end">
                      {(product.priceCents / 100).toLocaleString("en-US", {
                        style: "currency",
                        currency: "USD",
                      })}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <nav className="d-flex justify-content-between align-items-center gap-3 mt-3" aria-label="Result pages">
          <span className="small text-secondary">
            {results.total > 0 ? `${firstItem}–${lastItem} of ${results.total.toLocaleString()}` : " "}
          </span>
          <div className="btn-group" role="group" aria-label="Pagination">
            <button
              className="btn btn-outline-secondary"
              type="button"
              onClick={() => setPage((current) => Math.max(0, current - 1))}
              disabled={loading || page === 0}
            >
              Previous
            </button>
            <button
              className="btn btn-outline-secondary"
              type="button"
              onClick={() => setPage((current) => current + 1)}
              disabled={loading || page + 1 >= results.totalPages}
            >
              Next
            </button>
          </div>
        </nav>
      </section>
    </main>
  );
}
