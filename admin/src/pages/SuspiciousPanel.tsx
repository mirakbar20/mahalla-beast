import { useCallback, useEffect, useState } from "react";
import { Badge, Banner } from "../components/Badge";
import { errorMessage, formatDateTime } from "../lib/format";
import { supabase } from "../lib/supabase";
import type { SuspectRow } from "../lib/types";

const PERIODS = [
  { days: 1, label: "Сутки" },
  { days: 7, label: "7 дней" },
  { days: 30, label: "30 дней" },
];

const SIGNALS: Record<string, (amount: number) => string> = {
  burst: (amount) => `Пять заданий за две минуты, раз: ${amount}`,
  rejected: (amount) => `Отклонено заявок: ${amount}`,
  xp_jump: (amount) => `${amount} XP за день, намного больше обычного`,
  reports: (amount) => `Жалоб от разных жителей: ${amount}`,
  purchases: (amount) => `Непринятых покупок: ${amount}`,
};

/** People worth a look. The server only collects reasons, a person decides. */
export function SuspiciousPanel() {
  const [rows, setRows] = useState<SuspectRow[]>([]);
  const [days, setDays] = useState(7);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const { data, error: rpcError } = await supabase.rpc("admin_suspicious_activity", { p_days: days });
    if (rpcError) setError(errorMessage(rpcError));
    else setRows((data ?? []) as SuspectRow[]);
    setLoading(false);
  }, [days]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Подозрительная активность {rows.length > 0 ? `(${rows.length})` : ""}</h2>
          <p className="muted">Это повод посмотреть, а не доказательство.</p>
        </div>
        <div className="head-actions">
          {PERIODS.map((period) => (
            <button
              key={period.days}
              type="button"
              className={`subtab ${days === period.days ? "active" : ""}`}
              aria-pressed={days === period.days}
              onClick={() => setDays(period.days)}
            >
              {period.label}
            </button>
          ))}
        </div>
      </div>

      {error ? <Banner tone="error">{error}</Banner> : null}

      {rows.length === 0 && !error ? (
        <p className="muted">{loading ? "Проверяем…" : "За это время ничего подозрительного."}</p>
      ) : (
        <div className="stack">
          {rows.map((row) => (
            <article key={row.user_id} className="report-card">
              <div className="mod-body">
                <div className="row-title">{row.name || "Житель"}</div>
                <div className="row-sub">
                  {row.mahalla || "Без махалли"} · {formatDateTime(row.last_at)}
                </div>
                <div className="chip-row">
                  {row.signals.map((signal) => (
                    <Badge key={signal.code} tone="warn">
                      {SIGNALS[signal.code]?.(signal.amount) ?? signal.code}
                    </Badge>
                  ))}
                </div>
                <div className="proof-path">{row.user_id}</div>
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}
