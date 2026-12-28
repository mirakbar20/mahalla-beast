import { useCallback, useEffect, useState } from "react";
import { Badge, Banner } from "../components/Badge";
import { Modal } from "../components/Modal";
import { errorMessage, formatDateTime, loc } from "../lib/format";
import { supabase } from "../lib/supabase";
import { SuspiciousPanel } from "./SuspiciousPanel";
import type { DistrictRow, ProfileLite, ReportRow, SubmissionRow, TaskRow } from "../lib/types";

interface PendingItem {
  submission: SubmissionRow;
  userName: string;
  taskTitle: string;
  taskXp: number;
  taskCoins: number;
  signedUrl: string | null;
  signedError: string | null;
}

interface ReportItem {
  report: ReportRow;
  reporterName: string;
  /** Null when it is not a person or a district, or when it is gone. */
  targetName: string | null;
}

/** The app sends these words; anything else is shown as it came. */
const REASONS: Record<string, string> = {
  name: "Оскорбительное или неверное имя",
  cheating: "Нечестная игра",
  spam: "Спам или реклама",
  other: "Другое",
};

const TARGETS: Record<string, string> = {
  profile: "Житель",
  district: "Махалля",
  submission: "Заявка",
  diary_entry: "Запись дневника",
};

export function Moderation() {
  const [items, setItems] = useState<PendingItem[]>([]);
  const [reports, setReports] = useState<ReportItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [rejectTarget, setRejectTarget] = useState<PendingItem | null>(null);
  const [rejectReason, setRejectReason] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const { data: subsData, error: subsError } = await supabase
        .from("task_submissions")
        .select("id, user_id, task_id, verification_type, proof_url, created_at")
        .eq("status", "pending")
        .order("created_at", { ascending: false })
        .limit(100);
      if (subsError) throw subsError;
      const subs = (subsData ?? []) as SubmissionRow[];

      const userIds = [...new Set(subs.map((item) => item.user_id))];
      const taskIds = [...new Set(subs.map((item) => item.task_id))];

      const profileMap = new Map<string, ProfileLite>();
      if (userIds.length > 0) {
        const { data, error } = await supabase
          .from("profiles")
          .select("id, username, display_name")
          .in("id", userIds);
        if (error) throw error;
        for (const profile of (data ?? []) as ProfileLite[]) profileMap.set(profile.id, profile);
      }

      const taskMap = new Map<string, Pick<TaskRow, "id" | "title" | "xp_reward" | "coin_reward">>();
      if (taskIds.length > 0) {
        const { data, error } = await supabase
          .from("tasks")
          .select("id, title, xp_reward, coin_reward")
          .in("id", taskIds);
        if (error) throw error;
        for (const task of (data ?? []) as Array<Pick<TaskRow, "id" | "title" | "xp_reward" | "coin_reward">>) {
          taskMap.set(task.id, task);
        }
      }

      const signedUrls = new Map<string, { url: string | null; error: string | null }>();
      await Promise.all(
        subs
          .filter((item) => item.proof_url)
          .map(async (item) => {
            const { data, error } = await supabase.storage
              .from("task-proofs")
              .createSignedUrl(item.proof_url as string, 3600);
            if (error || !data) {
              signedUrls.set(item.id, { url: null, error: errorMessage(error) || "Не удалось создать ссылку" });
            } else {
              signedUrls.set(item.id, { url: data.signedUrl, error: null });
            }
          }),
      );

      setItems(
        subs.map((submission) => {
          const profile = profileMap.get(submission.user_id);
          const task = taskMap.get(submission.task_id);
          const signed = signedUrls.get(submission.id);
          return {
            submission,
            userName: profile?.display_name || profile?.username || "Житель",
            taskTitle: loc(task?.title) || "Задание",
            taskXp: task?.xp_reward ?? 0,
            taskCoins: task?.coin_reward ?? 0,
            signedUrl: signed?.url ?? null,
            signedError: signed?.error ?? null,
          };
        }),
      );

      const { data: reportData, error: reportError } = await supabase
        .from("moderation_reports")
        .select("id, reporter_id, target_type, target_id, reason, details, created_at")
        .eq("status", "open")
        .order("created_at", { ascending: false })
        .limit(100);
      if (reportError) throw reportError;
      const rawReports = (reportData ?? []) as ReportRow[];
      const targetsOf = (type: string) => rawReports.filter((report) => report.target_type === type).map((report) => report.target_id);
      const reporterIds = [...new Set([...rawReports.map((report) => report.reporter_id), ...targetsOf("profile")])];
      const reporterMap = new Map<string, string>();
      if (reporterIds.length > 0) {
        const { data } = await supabase
          .from("profiles")
          .select("id, username, display_name")
          .in("id", reporterIds);
        for (const profile of (data ?? []) as ProfileLite[]) {
          reporterMap.set(profile.id, profile.display_name || profile.username || "Житель");
        }
      }
      const districtIds = [...new Set(targetsOf("district"))];
      const districtMap = new Map<string, string>();
      if (districtIds.length > 0) {
        const { data } = await supabase.from("districts").select("id, names").in("id", districtIds);
        for (const district of (data ?? []) as Array<Pick<DistrictRow, "id" | "names">>) {
          districtMap.set(district.id, loc(district.names));
        }
      }
      setReports(
        rawReports.map((report) => ({
          report,
          reporterName: reporterMap.get(report.reporter_id) || "Житель",
          targetName:
            (report.target_type === "profile" ? reporterMap.get(report.target_id) : districtMap.get(report.target_id)) ?? null,
        })),
      );
    } catch (loadError) {
      setError(errorMessage(loadError));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function approve(item: PendingItem) {
    setBusyId(item.submission.id);
    setError(null);
    setNotice(null);
    const { error: rpcError } = await supabase.rpc("review_submission", {
      p_submission_id: item.submission.id,
      p_decision: "approve",
    });
    if (rpcError) {
      setError(errorMessage(rpcError));
    } else {
      setNotice(`Заявка «${item.taskTitle}» подтверждена, награды начислены.`);
      await load();
    }
    setBusyId(null);
  }

  async function rejectTargetSubmit() {
    if (!rejectTarget) return;
    const target = rejectTarget;
    setBusyId(target.submission.id);
    setError(null);
    setNotice(null);
    const { error: rpcError } = await supabase.rpc("review_submission", {
      p_submission_id: target.submission.id,
      p_decision: "reject",
      p_reason: rejectReason.trim() || "Не подтверждено",
    });
    if (rpcError) {
      setError(errorMessage(rpcError));
    } else {
      setNotice(`Заявка «${target.taskTitle}» отклонена.`);
      setRejectTarget(null);
      setRejectReason("");
      await load();
    }
    setBusyId(null);
  }

  async function resolveReport(item: ReportItem, status: "resolved" | "dismissed") {
    setBusyId(item.report.id);
    setError(null);
    setNotice(null);
    const { error: rpcError } = await supabase.rpc("admin_resolve_report", {
      p_report_id: item.report.id,
      p_status: status,
      p_action: "reviewed",
      p_notes: null,
    });
    if (rpcError) {
      setError(errorMessage(rpcError));
    } else {
      setNotice(status === "resolved" ? "Жалоба отмечена как решённая." : "Жалоба отклонена.");
      await load();
    }
    setBusyId(null);
  }

  return (
    <div className="stack-lg">
      <div className="page-head">
        <div>
          <div className="eyebrow">Модерация</div>
          <h1>Заявки и жалобы</h1>
          <p className="muted">Фото-подтверждения открываются по временным ссылкам (1 час).</p>
        </div>
        <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
          {loading ? "Обновляем…" : "Обновить"}
        </button>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      <section className="panel">
        <div className="panel-head">
          <h2>Заявки на проверке {items.length > 0 ? `(${items.length})` : ""}</h2>
        </div>
        {loading && items.length === 0 ? (
          <p className="muted">Загружаем очередь…</p>
        ) : items.length === 0 ? (
          <p className="muted">Очередь модерации пуста — все заявки обработаны.</p>
        ) : (
          <div className="stack">
            {items.map((item) => (
              <article key={item.submission.id} className="mod-card">
                <div className="proof-box">
                  {item.signedUrl ? (
                    <a href={item.signedUrl} target="_blank" rel="noreferrer" title="Открыть оригинал">
                      <img src={item.signedUrl} alt="Фото-подтверждение" className="proof-img" />
                    </a>
                  ) : (
                    <div className="proof-empty">
                      {item.signedError ? `Ошибка: ${item.signedError}` : item.submission.proof_url ? "Нет доступа" : "Без фото"}
                    </div>
                  )}
                </div>
                <div className="mod-body">
                  <div className="row-title">{item.taskTitle}</div>
                  <div className="row-sub">
                    {item.userName} · {formatDateTime(item.submission.created_at)}
                  </div>
                  <div className="mod-tags">
                    <Badge tone="info">{item.submission.verification_type}</Badge>
                    <Badge tone="ok">+{item.taskXp} XP</Badge>
                    <Badge tone="warn">+{item.taskCoins} монет</Badge>
                  </div>
                  {item.submission.proof_url ? (
                    <div className="proof-path" title={item.submission.proof_url}>
                      {item.submission.proof_url}
                    </div>
                  ) : null}
                </div>
                <div className="mod-actions">
                  <button
                    type="button"
                    className="btn btn-primary"
                    disabled={busyId === item.submission.id}
                    onClick={() => void approve(item)}
                  >
                    {busyId === item.submission.id ? "…" : "Подтвердить"}
                  </button>
                  <button
                    type="button"
                    className="btn btn-danger"
                    disabled={busyId === item.submission.id}
                    onClick={() => {
                      setRejectTarget(item);
                      setRejectReason("");
                    }}
                  >
                    Отклонить
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      <section className="panel">
        <div className="panel-head">
          <h2>Жалобы {reports.length > 0 ? `(${reports.length})` : ""}</h2>
        </div>
        {reports.length === 0 ? (
          <p className="muted">Открытых жалоб нет.</p>
        ) : (
          <div className="stack">
            {reports.map((item) => (
              <article key={item.report.id} className="report-card">
                <div className="mod-body">
                  <div className="row-title">
                    {TARGETS[item.report.target_type] ?? item.report.target_type}
                    {item.targetName ? ` «${item.targetName}»` : ""}: {REASONS[item.report.reason] ?? item.report.reason}
                  </div>
                  <div className="row-sub">
                    От: {item.reporterName} · {formatDateTime(item.report.created_at)}
                  </div>
                  {item.report.details && item.report.details !== item.targetName ? (
                    <p className="report-details">На момент жалобы: {item.report.details}</p>
                  ) : null}
                  <div className="proof-path">{item.report.target_id}</div>
                </div>
                <div className="mod-actions">
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={busyId === item.report.id}
                    onClick={() => void resolveReport(item, "resolved")}
                  >
                    Решено
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost"
                    disabled={busyId === item.report.id}
                    onClick={() => void resolveReport(item, "dismissed")}
                  >
                    Отклонить
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      <SuspiciousPanel />

      {rejectTarget ? (
        <Modal
          title="Отклонить заявку"
          onClose={() => setRejectTarget(null)}
          footer={
            <>
              <button type="button" className="btn btn-ghost" onClick={() => setRejectTarget(null)}>
                Отмена
              </button>
              <button
                type="button"
                className="btn btn-danger"
                disabled={busyId === rejectTarget.submission.id}
                onClick={() => void rejectTargetSubmit()}
              >
                {busyId === rejectTarget.submission.id ? "Отправляем…" : "Отклонить"}
              </button>
            </>
          }
        >
          <p className="muted">
            Заявка: <strong>{rejectTarget.taskTitle}</strong> · {rejectTarget.userName}
          </p>
          <div className="field">
            <label htmlFor="reject-reason">Причина (увидит житель)</label>
            <textarea
              id="reject-reason"
              rows={3}
              value={rejectReason}
              onChange={(event) => setRejectReason(event.target.value)}
              placeholder="Например: на фото не видно выполненного задания"
            />
          </div>
        </Modal>
      ) : null}
    </div>
  );
}
