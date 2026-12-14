import { describe, expect, it, vi, beforeEach, afterEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import LoginForm from "@/components/LoginForm";

const { pushMock } = vi.hoisted(() => ({ pushMock: vi.fn() }));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: pushMock }),
}));

describe("LoginForm", () => {
  const originalFetch = globalThis.fetch;

  beforeEach(() => {
    vi.restoreAllMocks();
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
  });

  function mockApi(responder: (path: string) => { status: number; body: unknown }) {
    globalThis.fetch = vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input);
      const path = url.replace(/^https?:\/\/[^/]+\/api\/v1/, "");
      const result = responder(path);
      return new Response(JSON.stringify(result.body), { status: result.status });
    }) as unknown as typeof fetch;
  }

  it("rejects an invalid phone before calling the API", async () => {
    mockApi(() => ({ status: 500, body: {} }));
    render(<LoginForm />);
    fireEvent.change(screen.getByLabelText("شماره موبایل"), { target: { value: "12345" } });
    fireEvent.click(screen.getByText("دریافت کد پیامکی"));
    expect(await screen.findByText("شماره موبایل باید ۱۱ رقم و با ۰۹ شروع شود")).toBeTruthy();
  });

  it("moves to the code stage after a valid phone", async () => {
    mockApi((path) => (path === "/auth/login" ? { status: 200, body: { sent: true } } : { status: 404, body: {} }));
    render(<LoginForm />);
    fireEvent.change(screen.getByLabelText("شماره موبایل"), { target: { value: "09123456789" } });
    fireEvent.click(screen.getByText("دریافت کد پیامکی"));
    expect(await screen.findByLabelText("کد تایید")).toBeTruthy();
    expect(await screen.findByText("کد تایید پیامک شد")).toBeTruthy();
  });

  it("rejects a non-6-digit code", async () => {
    mockApi((path) => (path === "/auth/login" ? { status: 200, body: { sent: true } } : { status: 404, body: {} }));
    render(<LoginForm />);
    fireEvent.change(screen.getByLabelText("شماره موبایل"), { target: { value: "09123456789" } });
    fireEvent.click(screen.getByText("دریافت کد پیامکی"));
    fireEvent.change(await screen.findByLabelText("کد تایید"), { target: { value: "12" } });
    fireEvent.click(screen.getByText("ورود"));
    expect(await screen.findByText("کد تایید ۶ رقم است")).toBeTruthy();
  });

  it("logs in with a valid code and saves tokens", async () => {
    const store: Record<string, string> = {};
    vi.spyOn(Storage.prototype, "setItem").mockImplementation((key, value) => {
      store[key] = String(value);
    });
    mockApi((path) => {
      if (path === "/auth/login") return { status: 200, body: { sent: true } };
      if (path === "/auth/verify") {
        return { status: 200, body: { accessToken: "acc", refreshToken: "ref", tokenType: "Bearer", expiresIn: 900 } };
      }
      return { status: 404, body: {} };
    });
    render(<LoginForm />);
    fireEvent.change(screen.getByLabelText("شماره موبایل"), { target: { value: "09123456789" } });
    fireEvent.click(screen.getByText("دریافت کد پیامکی"));
    fireEvent.change(await screen.findByLabelText("کد تایید"), { target: { value: "123456" } });
    fireEvent.click(screen.getByText("ورود"));
    await waitFor(() => expect(pushMock).toHaveBeenCalledWith("/dashboard"));
    expect(store["erp.accessToken"]).toBe("acc");
    vi.restoreAllMocks();
  });
});
