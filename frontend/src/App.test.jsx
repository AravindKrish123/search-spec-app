import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import App from "./App.jsx";

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("catalog search", () => {
  it("debounces name input and resets pagination when the query changes", async () => {
    const fetchMock = vi.fn(async (url) => {
      const requestUrl = new URL(url, "http://localhost");
      const page = Number(requestUrl.searchParams.get("page"));
      return {
        ok: true,
        json: async () => ({
          items: [{ id: `item-${page}`, name: "Alpha Drill", category: "TOOLS", priceCents: 10000 }],
          page,
          size: 20,
          total: 41,
          totalPages: 3,
        }),
      };
    });
    vi.stubGlobal("fetch", fetchMock);

    render(<App />);
    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(1));

    fireEvent.click(await screen.findByRole("button", { name: "Next" }));
    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(2));
    expect(fetchMock.mock.calls[1][0]).toContain("page=1");

    fireEvent.change(screen.getByLabelText("Product name starts with"), {
      target: { value: "alp" },
    });
    expect(fetchMock).toHaveBeenCalledTimes(2);

    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(3), { timeout: 1000 });
    expect(fetchMock.mock.calls[2][0]).toContain("q=alp");
    expect(fetchMock.mock.calls[2][0]).toContain("page=0");
  });
});
