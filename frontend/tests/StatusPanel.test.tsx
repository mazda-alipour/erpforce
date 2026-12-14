import { describe, expect, it, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import StatusPanel from "@/components/StatusPanel";

const SERVICES = [
  { name: "auth", status: "UP", latency_ms: 12, checked_at: 1700000000, detail: null },
  { name: "trade", status: "DOWN", latency_ms: 0, checked_at: 1700000000, detail: "HTTP 500" },
];

describe("StatusPanel", () => {
  const originalFetch = globalThis.fetch;

  afterEach(() => {
    globalThis.fetch = originalFetch;
    vi.restoreAllMocks();
  });

  it("renders per-service health with persian labels and badges", async () => {
    globalThis.fetch = vi.fn(async () =>
      new Response(JSON.stringify({ status: "DEGRADED", services: SERVICES }), { status: 200 }),
    ) as unknown as typeof fetch;
    render(<StatusPanel autoRefresh={false} />);
    expect(await screen.findByText("احراز هویت")).toBeTruthy();
    expect(screen.getByText("بازرگانی")).toBeTruthy();
    expect(screen.getByText("مختل")).toBeTruthy();
    expect(screen.getAllByText("غیرفعال").length).toBe(1);
  });

  it("shows an error when the API is unreachable", async () => {
    globalThis.fetch = vi.fn(async () => {
      throw new Error("network down");
    }) as unknown as typeof fetch;
    render(<StatusPanel autoRefresh={false} />);
    expect(await screen.findByText(/network down/)).toBeTruthy();
  });
});
