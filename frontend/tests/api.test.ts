import { describe, expect, it } from "vitest";
import { ApiError, api } from "@/lib/api";

describe("api client", () => {
  const originalFetch = globalThis.fetch;

  afterEach(() => {
    globalThis.fetch = originalFetch;
    vi.restoreAllMocks();
  });

  it("sends the bearer token when present", async () => {
    let seenAuth = "";
    globalThis.fetch = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      seenAuth = new Headers(init?.headers).get("Authorization") || "";
      return new Response(JSON.stringify({ ok: true }), { status: 200 });
    }) as unknown as typeof fetch;
    vi.spyOn(Storage.prototype, "getItem").mockReturnValue("tok-1");
    await api("/things");
    expect(seenAuth).toBe("Bearer tok-1");
    vi.restoreAllMocks();
  });

  it("surfaces the shared error message", async () => {
    globalThis.fetch = vi.fn(async () =>
      new Response(JSON.stringify({ error: { code: "NOT_FOUND", message: "یافت نشد" } }), { status: 404 }),
    ) as unknown as typeof fetch;
    vi.spyOn(Storage.prototype, "getItem").mockReturnValue(null);
    await expect(api("/things")).rejects.toMatchObject({ status: 404, message: "یافت نشد" });
    vi.restoreAllMocks();
  });

  it("retries once after refreshing the token on 401", async () => {
    let calls = 0;
    globalThis.fetch = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      calls += 1;
      const auth = new Headers(init?.headers).get("Authorization") || "";
      const path = String(input);
      if (path.includes("/auth/refresh")) {
        return new Response(JSON.stringify({ accessToken: "new", refreshToken: "r2" }), { status: 200 });
      }
      if (auth === "Bearer new") {
        return new Response(JSON.stringify({ ok: true }), { status: 200 });
      }
      return new Response("{}", { status: 401 });
    }) as unknown as typeof fetch;
    let stored = "old";
    vi.spyOn(Storage.prototype, "getItem").mockImplementation((key) =>
      key === "erp.refreshToken" ? "old-ref" : stored,
    );
    vi.spyOn(Storage.prototype, "setItem").mockImplementation((key, value) => {
      if (key === "erp.accessToken") stored = String(value);
    });
    const result = await api("/things");
    expect(result).toEqual({ ok: true });
    expect(calls).toBeGreaterThanOrEqual(3);
    vi.restoreAllMocks();
  });

  it("throws ApiError type", () => {
    expect(new ApiError(500, "x").status).toBe(500);
  });
});
