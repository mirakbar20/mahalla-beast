import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Badge, Banner } from "../../components/Badge";
import { LocalizedInputs } from "../../components/LocalizedInputs";
import { Modal } from "../../components/Modal";
import { errorMessage, formatDateTime, fromLocalInput, loc, toLocalInput } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { EventRow, LocalizedText } from "../../lib/types";

interface EventForm {
  code: string;
  type: string;
  title: LocalizedText;
  description: LocalizedText;
  starts_at: string;
  ends_at: string;
  goal_target: string;
  reward_xp: string;
  reward_coins: string;
  is_active: boolean;
  guest_allowed: boolean;
}

const emptyForm: EventForm = {
  code: "",
  type: "weekly",
  title: { ru: "", uz: "", en: "" },
  description: { ru: "", uz: "", en: "" },
  starts_at: "",
  ends_at: "",
  goal_target: "200",
  reward_xp: "50",
  reward_coins: "30",
  is_active: true,
  guest_allowed: false,
};

function rowToForm(row: EventRow): EventForm {
  return {
    code: row.code,
    type: row.type,
    title: { ru: row.title?.ru ?? "", uz: row.title?.uz ?? "", en: row.title?.en ?? "" },
    description: { ru: row.description?.ru ?? "", uz: row.description?.uz ?? "", en: row.description?.en ?? "" },
    starts_at: toLocalInput(row.starts_at),
    ends_at: toLocalInput(row.ends_at),
    goal_target: String(row.goal_target ?? 1),
    reward_xp: String(row.reward?.xp ?? 0),
    reward_coins: String(row.reward?.coins ?? 0),
    is_active: row.is_active,
    guest_allowed: row.guest_allowed ?? false,
  };
}

export function EventsPanel() {
  const [rows, setRows] = useState<EventRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<EventForm>(emptyForm);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const { data, error: loadError } = await supabase
      .from("events")
      .select("*")
      .order("starts_at", { ascending: false });
    if (loadError) setError(errorMessage(loadError));
    else setRows((data ?? []) as EventRow[]);
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function openCreate() {
    const now = new Date();
    const inAWeek = new Date(now.getTime() + 7 * 24 * 3600 * 1000);
    setForm({
      ...emptyForm,
      starts_at: toLocalInput(now.toISOString()),
      ends_at: toLocalInput(inAWeek.toISOString()),
    });
    setEditingId(null);
    setCreating(true);
    setFormError(null);
  }

  function openEdit(row: EventRow) {
    setForm(rowToForm(row));
    setEditingId(row.id);
    setCreating(false);
    setFormError(null);
  }

  function closeModal() {
    setCreating(false);
    setEditingId(null);
    setFormError(null);
  }

  async function save(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setFormError(null);
    const { error: rpcError } = await supabase.rpc("admin_upsert_event", {
      p_id: editingId,
      p_code: form.code.trim(),
      p_type: form.type,
      p_title: form.title,
      p_description: form.description,
      p_starts_at: fromLocalInput(form.starts_at),
      p_ends_at: fromLocalInput(form.ends_at),
      p_goal_type: "xp",
      p_goal_target: Math.max(1, Number(form.goal_target) || 1),
      p_reward: { xp: Math.max(0, Number(form.reward_xp) || 0), coins: Math.max(0, Number(form.reward_coins) || 0) },
      p_conditions: null,
      p_is_active: form.is_active,
      p_guest_allowed: form.guest_allowed,
    });
    if (rpcError) {
      setFormError(errorMessage(rpcError));
      setSaving(false);
      return;
    }
    setSaving(false);
    closeModal();
    setNotice(editingId ? "Событие обновлено." : "Событие создано.");
    await load();
  }

  const modalOpen = creating || editingId !== null;

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>События</h2>
          <p className="muted">Всего: {rows.length}</p>
        </div>
        <div className="head-actions">
          <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
            Обновить
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            Новое событие
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем события…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Код</th>
                <th>Название</th>
                <th>Тип</th>
                <th>Период</th>
                <th>Цель / награда</th>
                <th>Статус</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((row) => {
                const now = Date.now();
                const active = new Date(row.starts_at).getTime() <= now && new Date(row.ends_at).getTime() > now;
                return (
                  <tr key={row.id}>
                    <td className="mono">{row.code}</td>
                    <td>
                      <div className="row-title">{loc(row.title) || "—"}</div>
                      <div className="row-sub">{loc(row.description)}</div>
                    </td>
                    <td>
                      <Badge tone="info">{row.type}</Badge>{" "}
                      {row.guest_allowed ? <Badge tone="ok">гостевое</Badge> : null}
                    </td>
                    <td className="small">
                      {formatDateTime(row.starts_at)}
                      <br />
                      {formatDateTime(row.ends_at)}
                    </td>
                    <td className="mono">
                      {row.goal_target} {row.goal_type}
                      <br />+{row.reward?.xp ?? 0} XP / +{row.reward?.coins ?? 0} монет
                    </td>
                    <td>
                      <Badge tone={!row.is_active ? "neutral" : active ? "ok" : "warn"}>
                        {!row.is_active ? "выключено" : active ? "идёт" : "вне окна"}
                      </Badge>
                    </td>
                    <td className="cell-actions">
                      <button type="button" className="btn btn-ghost btn-small" onClick={() => openEdit(row)}>
                        Изменить
                      </button>
                    </td>
                  </tr>
                );
              })}
              {rows.length === 0 ? (
                <tr>
                  <td colSpan={7} className="muted">
                    Событий пока нет.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>
      )}

      {modalOpen ? (
        <Modal
          title={editingId ? "Редактирование события" : "Новое событие"}
          onClose={closeModal}
          footer={
            <>
              <button type="button" className="btn btn-ghost" onClick={closeModal}>
                Отмена
              </button>
              <button type="submit" form="event-form" className="btn btn-primary" disabled={saving}>
                {saving ? "Сохраняем…" : "Сохранить"}
              </button>
            </>
          }
        >
          <form id="event-form" className="stack" onSubmit={save}>
            {formError ? <Banner tone="error">{formError}</Banner> : null}
            <div className="form-grid">
              <div className="field">
                <label>Код</label>
                <input value={form.code} onChange={(event) => setForm({ ...form, code: event.target.value })} required />
              </div>
              <div className="field">
                <label>Тип</label>
                <select value={form.type} onChange={(event) => setForm({ ...form, type: event.target.value })}>
                  <option value="daily">daily</option>
                  <option value="weekly">weekly</option>
                  <option value="monthly">monthly</option>
                  <option value="seasonal">seasonal</option>
                  <option value="special">special</option>
                </select>
              </div>
              <div className="field">
                <label>Начало</label>
                <input
                  type="datetime-local"
                  value={form.starts_at}
                  onChange={(event) => setForm({ ...form, starts_at: event.target.value })}
                  required
                />
              </div>
              <div className="field">
                <label>Окончание</label>
                <input
                  type="datetime-local"
                  value={form.ends_at}
                  onChange={(event) => setForm({ ...form, ends_at: event.target.value })}
                  required
                />
              </div>
              <div className="field">
                <label>Цель (XP)</label>
                <input
                  type="number"
                  min={1}
                  value={form.goal_target}
                  onChange={(event) => setForm({ ...form, goal_target: event.target.value })}
                />
              </div>
              <div className="field">
                <label>Награда: XP</label>
                <input
                  type="number"
                  min={0}
                  value={form.reward_xp}
                  onChange={(event) => setForm({ ...form, reward_xp: event.target.value })}
                />
              </div>
              <div className="field">
                <label>Награда: монеты</label>
                <input
                  type="number"
                  min={0}
                  value={form.reward_coins}
                  onChange={(event) => setForm({ ...form, reward_coins: event.target.value })}
                />
              </div>
            </div>
            <LocalizedInputs label="Название" value={form.title} onChange={(title) => setForm({ ...form, title })} />
            <LocalizedInputs
              label="Описание"
              value={form.description}
              onChange={(description) => setForm({ ...form, description })}
              multiline
            />
            <label className="check">
              <input
                type="checkbox"
                checked={form.is_active}
                onChange={(event) => setForm({ ...form, is_active: event.target.checked })}
              />
              Активно
            </label>
            <label className="check">
              <input
                type="checkbox"
                checked={form.guest_allowed}
                onChange={(event) => setForm({ ...form, guest_allowed: event.target.checked })}
              />
              Доступно гостям из других махаллей
            </label>
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
