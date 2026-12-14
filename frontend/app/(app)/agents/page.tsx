"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";

interface ToolSpec {
  name: string;
  description: string;
  required_permission: string;
  risk: string;
}

interface AgentView {
  id: string;
  name: string;
  description: string;
  tools: string[] | null;
  dry_run: boolean;
  enabled: boolean;
}

interface RunView {
  id: string;
  agent_id: string;
  status: string;
  answer?: string;
  error?: string;
}

interface ApprovalView {
  id: string;
  run_id: string;
  tool: string;
  args: Record<string, unknown>;
  status: string;
}

const RISK_LABEL: Record<string, string> = { read: "خواندن", write: "نوشتن", critical: "بحرانی" };

export default function AgentsPage() {
  const [agents, setAgents] = useState<AgentView[]>([]);
  const [tools, setTools] = useState<ToolSpec[]>([]);
  const [approvals, setApprovals] = useState<ApprovalView[]>([]);
  const [runs, setRuns] = useState<RunView[]>([]);
  const [selected, setSelected] = useState("");
  const [input, setInput] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [agentsBody, toolsBody, approvalsBody] = await Promise.all([
        api<{ agents: AgentView[] }>("/agents"),
        api<{ tools: ToolSpec[] }>("/agents/tools"),
        api<{ approvals: ApprovalView[] }>("/agents/approvals"),
      ]);
      setAgents(agentsBody.agents);
      setTools(toolsBody.tools);
      setApprovals(approvalsBody.approvals);
    } catch (exc) {
      setError((exc as Error).message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function runAgent(agentId: string) {
    setBusy(true);
    setError("");
    try {
      const run = await api<RunView>(`/agents/${agentId}/run`, {
        method: "POST",
        body: JSON.stringify({ input }),
      });
      setRuns((current) => [run, ...current]);
      setSelected(agentId);
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function decide(approvalId: string, approve: boolean) {
    setBusy(true);
    setError("");
    try {
      await api(`/agents/approvals/${approvalId}/${approve ? "approve" : "reject"}`, { method: "POST" });
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function kill(runId: string) {
    try {
      await api(`/agents/runs/${runId}/kill`, { method: "POST" });
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    }
  }

  return (
    <div>
      <div className="panel">
        <h2>ایجنت‌های هوشمند</h2>
        {error && <p className="error">{error}</p>}
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>نام</th><th>ابزارها</th><th>حالت</th><th>وضعیت</th><th>اجرای دستی</th></tr>
            </thead>
            <tbody>
              {agents.map((agent) => (
                <tr key={agent.id}>
                  <td>{agent.name}</td>
                  <td>{agent.tools ? agent.tools.join(", ") : "همه ابزارها"}</td>
                  <td>{agent.dry_run ? "آزمایشی" : "عادی"}</td>
                  <td>
                    <span className={`badge ${agent.enabled ? "" : "down"}`}>
                      {agent.enabled ? "فعال" : "غیرفعال"}
                    </span>
                  </td>
                  <td>
                    <button
                      className="btn secondary"
                      disabled={busy}
                      onClick={() => runAgent(agent.id)}
                    >
                      اجرا
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <label htmlFor="agent-input">ورودی ایجنت انتخاب‌شده</label>
        <input
          id="agent-input"
          value={input}
          onChange={(event) => setInput(event.target.value)}
          placeholder="مثلا: مشتری‌های من را لیست کن"
        />
      </div>

      <div className="panel">
        <h2>تاییدهای در انتظار (اقدامات بحرانی)</h2>
        {approvals.length === 0 && <p className="muted">موردی در انتظار تایید نیست</p>}
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>ابزار</th><th>ورودی</th><th>تصمیم</th></tr>
            </thead>
            <tbody>
              {approvals.map((approval) => (
                <tr key={approval.id}>
                  <td>{approval.tool}</td>
                  <td style={{ whiteSpace: "pre-wrap", maxWidth: 380 }}>{JSON.stringify(approval.args)}</td>
                  <td>
                    <div className="row-actions">
                      <button className="btn small" disabled={busy} onClick={() => decide(approval.id, true)}>تایید</button>
                      <button className="btn danger small" disabled={busy} onClick={() => decide(approval.id, false)}>رد</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="panel">
        <h2>اجرای اخیر</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>ایجنت</th><th>وضعیت</th><th>پاسخ/خطا</th><th>توقف</th></tr>
            </thead>
            <tbody>
              {runs.map((run) => (
                <tr key={run.id}>
                  <td>{run.agent_id}</td>
                  <td><span className={`badge ${run.status === "COMPLETED" ? "" : "pending"}`}>{run.status}</span></td>
                  <td style={{ maxWidth: 420, whiteSpace: "pre-wrap" }}>{run.answer || run.error || "-"}</td>
                  <td>
                    <button className="btn danger small" onClick={() => kill(run.id)}>توقف</button>
                  </td>
                </tr>
              ))}
              {runs.length === 0 && (
                <tr><td colSpan={4} className="muted">اجرایی ثبت نشده</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <div className="panel">
        <h2>کاتالوگ ابزارها</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>نام</th><th>شرح</th><th>مجوز لازم</th><th>سطح ریسک</th></tr>
            </thead>
            <tbody>
              {tools.map((tool) => (
                <tr key={tool.name}>
                  <td>{tool.name}</td>
                  <td>{tool.description}</td>
                  <td>{tool.required_permission}</td>
                  <td><span className={`badge ${tool.risk === "critical" ? "down" : ""}`}>{RISK_LABEL[tool.risk] || tool.risk}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
