import { useCallback, useEffect, useState } from "react";
import { Badge, Banner } from "../components/Badge";
import { errorMessage, formatDateTime, loc } from "../lib/format";
import { supabase } from "../lib/supabase";
import type { AdminOverview } from "../lib/types";

interface DashboardProps {
  onOpenModeration: () => void;
}

export function Dashboard({ onOpenModeration }: DashboardProps) {
  const [data, setData] = useState<AdminOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const { data, error: rpcError } = await supabase.rpc("get_admin_overview");
    if (rpcError) {
      setError(errorMessage(rpcError));
    } else {
      setData(data as AdminOverview);
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  if (loading && !data) {
    return <div className="panel muted">Загружаем сводку…</div>;
  }

  return (
    <div className="stack-lg">
      <div className="page-head">
        <div>
          <div className="eyebrow">Сводка</div>
          <h1>Состояние проекта</h1>
          <p className="muted">
            {data ? `Данные на ${formatDateTime(data.generated_at)}` : "Нет данных"}
          </p>
        </div>
        <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
          {loading ? "Обновляем…" : "Обновить"}
        </button>
      </div>

      {error ? <Banner tone="error">{error}</Banner> : null}

      {data ? (
        <>
          <div className="stat-grid">
            <StatCard label="Профили" value={data.counts.profiles} />
            <StatCard label="Махалли" value={data.counts.districts} />
            <StatCard label="Звери" value={data.counts.beasts} />
            <StatCard label="Задания (активные)" value={data.counts.active_tasks} />
            <StatCard label="События (активные)" value={data.counts.active_events} />
            <StatCard label="Заявки на проверке" value={data.counts.pending_submissions} tone="warn" />
            <StatCard label="Открытые жалобы" value={data.counts.open_reports} tone="danger" />
          </div>

          <div className="two-col">
            <section className="panel">
              <div className="panel-head">
                <h2>Заявки на проверке</h2>
                <button type="button" className="btn btn-ghost btn-small" onClick={onOpenModeration}>
                  Все заявки
                </button>
              </div>
              {data.pending_submissions.length === 0 ? (
                <p className="muted">Очередь модерации пуста.</p>
              ) : (
                <ul className="list">
                  {data.pending_submissions.slice(0, 6).map((item) => (
                    <li key={item.id} className="list-row">
                      <div>
                        <div className="row-title">{loc(item.task_title) || "Задание"}</div>
                        <div className="row-sub">
                          {item.user_name ?? "Пользователь"} · {formatDateTime(item.created_at)}
                        </div>
                      </div>
                      <Badge tone="warn">{item.verification_type}</Badge>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="panel">
              <div className="panel-head">
                <h2>Свежие жалобы</h2>
                <button type="button" className="btn btn-ghost btn-small" onClick={onOpenModeration}>
                  К жалобам
                </button>
              </div>
              {data.recent_reports.length === 0 ? (
                <p className="muted">Жалоб нет.</p>
              ) : (
                <ul className="list">
                  {data.recent_reports.slice(0, 6).map((report) => (
                    <li key={report.id} className="list-row">
                      <div>
                        <div className="row-title">{report.reason}</div>
                        <div className="row-sub">
                          {report.reporter_name ?? "Житель"} · {report.target_type} ·{" "}
                          {formatDateTime(report.created_at)}
                        </div>
                      </div>
                      <Badge tone={report.status === "open" ? "danger" : "ok"}>{report.status}</Badge>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>

          <section className="panel">
            <div className="panel-head">
              <h2>Топ махаллей по опыту</h2>
            </div>
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Махалля</th>
                    <th>Жителей</th>
                    <th>Уровень</th>
                    <th>Опыт</th>
                    <th>Зверь</th>
                  </tr>
                </thead>
                <tbody>
                  {data.top_districts.map((district, index) => (
                    <tr key={district.id}>
                      <td className="mono">{index + 1}</td>
                      <td>{district.title}</td>
                      <td className="mono">{district.members}</td>
                      <td className="mono">{district.level}</td>
                      <td className="mono">{district.total_xp}</td>
                      <td>
                        <Badge tone={district.has_beast ? "ok" : "neutral"}>
                          {district.has_beast ? "вылупился" : "яйцо"}
                        </Badge>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      ) : null}
    </div>
  );
}

function StatCard({ label, value, tone = "neutral" }: { label: string; value: number; tone?: "neutral" | "warn" | "danger" }) {
  return (
    <div className={`stat-card stat-${tone}`}>
      <div className="stat-value">{value}</div>
      <div className="stat-label">{label}</div>
    </div>
  );
}
