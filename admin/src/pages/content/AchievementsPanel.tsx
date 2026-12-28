import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Badge, Banner } from "../../components/Badge";
import { LocalizedInputs } from "../../components/LocalizedInputs";
import { Modal } from "../../components/Modal";
import { emptyLocalized, errorMessage, loc } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { AchievementCondition, AchievementRow, LocalizedText } from "../../lib/types";

const CONDITIONS: Record<AchievementCondition["type"], string> = {
  beast_exists: "В махалле вылупился зверь",
  xp: "Опыт махалли",
  members: "Жителей в махалле",
  beast_level: "Уровень зверя",
  tasks: "Выполнено заданий",
};

interface AchievementForm {
  code: string;
  title: LocalizedText;
  description: LocalizedText;
  type: AchievementCondition["type"];
  value: string;
  is_active: boolean;
}

function toForm(row?: AchievementRow): AchievementForm {
  return {
    code: row?.code ?? "",
    title: { ...emptyLocalized(), ...row?.title },
    description: { ...emptyLocalized(), ...row?.description },
    type: row?.condition.type ?? "tasks",
    value: row && "value" in row.condition ? String(row.condition.value) : "10",
    is_active: row?.is_active ?? true,
  };
}

function describe(condition: AchievementCondition): string {
  const label = CONDITIONS[condition.type] ?? condition.type;
  return "value" in condition ? `${label}: ${condition.value}` : label;
}

export function AchievementsPanel() {
  const [rows, setRows] = useState<AchievementRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [editing, setEditing] = useState<{ id: string | null; form: AchievementForm } | null>(null);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const { data, error: loadError } = await supabase
      .from("achievements")
      .select("id, code, title, description, condition, is_active")
      .order("created_at");
    if (loadError) setError(errorMessage(loadError));
    else setRows((data ?? []) as AchievementRow[]);
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function open(row?: AchievementRow) {
    setFormError(null);
    setEditing({ id: row?.id ?? null, form: toForm(row) });
  }

  function change(patch: Partial<AchievementForm>) {
    setEditing((now) => (now ? { ...now, form: { ...now.form, ...patch } } : now));
  }

  async function save(event: FormEvent) {
    event.preventDefault();
    if (!editing) return;
    const { id, form } = editing;
    setSaving(true);
    setFormError(null);
    const { error: rpcError } = await supabase.rpc("admin_upsert_achievement", {
      p_id: id,
      p_code: form.code.trim(),
      p_title: form.title,
      p_description: form.description,
      p_condition: form.type === "beast_exists" ? { type: form.type } : { type: form.type, value: Number(form.value) },
      p_is_active: form.is_active,
    });
    setSaving(false);
    if (rpcError) {
      setFormError(errorMessage(rpcError));
      return;
    }
    setEditing(null);
    setNotice(id ? "Достижение обновлено." : "Достижение создано. Махалли получат его после следующего задания.");
    await load();
  }

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Достижения</h2>
          <p className="muted">Их получает вся махалля, когда выполнено условие. Всего: {rows.length}</p>
        </div>
        <div className="head-actions">
          <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
            Обновить
          </button>
          <button type="button" className="btn btn-primary" onClick={() => open()}>
            Новое достижение
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем достижения…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Код</th>
                <th>Название</th>
                <th>Условие</th>
                <th>Статус</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row.id}>
                  <td className="mono">{row.code}</td>
                  <td>
                    <div className="row-title">{loc(row.title) || "—"}</div>
                    <div className="row-sub">{loc(row.description)}</div>
                  </td>
                  <td>{describe(row.condition)}</td>
                  <td>
                    <Badge tone={row.is_active ? "ok" : "neutral"}>{row.is_active ? "активно" : "выключено"}</Badge>
                  </td>
                  <td className="cell-actions">
                    <button type="button" className="btn btn-ghost btn-small" onClick={() => open(row)}>
                      Изменить
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {editing ? (
        <Modal
          title={editing.id ? "Редактирование достижения" : "Новое достижение"}
          onClose={() => setEditing(null)}
          footer={
            <>
              <button type="button" className="btn btn-ghost" onClick={() => setEditing(null)}>
                Отмена
              </button>
              <button type="submit" form="achievement-form" className="btn btn-primary" disabled={saving}>
                {saving ? "Сохраняем…" : "Сохранить"}
              </button>
            </>
          }
        >
          <form id="achievement-form" className="stack" onSubmit={save}>
            {formError ? <Banner tone="error">{formError}</Banner> : null}
            <div className="form-grid">
              <div className="field">
                <label htmlFor="achievement-code">Код</label>
                <input
                  id="achievement-code"
                  value={editing.form.code}
                  onChange={(event) => change({ code: event.target.value })}
                  required
                  pattern="[a-z0-9_]+"
                  title="Латинские буквы, цифры и подчёркивание"
                  placeholder="hundred_tasks"
                />
              </div>
              <div className="field">
                <label htmlFor="achievement-type">Условие</label>
                <select
                  id="achievement-type"
                  value={editing.form.type}
                  onChange={(event) => change({ type: event.target.value as AchievementCondition["type"] })}
                >
                  {Object.entries(CONDITIONS).map(([type, label]) => (
                    <option key={type} value={type}>
                      {label}
                    </option>
                  ))}
                </select>
              </div>
              {editing.form.type === "beast_exists" ? null : (
                <div className="field">
                  <label htmlFor="achievement-value">Сколько нужно</label>
                  <input
                    id="achievement-value"
                    type="number"
                    min={1}
                    step={1}
                    required
                    value={editing.form.value}
                    onChange={(event) => change({ value: event.target.value })}
                  />
                </div>
              )}
            </div>
            <LocalizedInputs label="Название" value={editing.form.title} onChange={(title) => change({ title })} />
            <LocalizedInputs
              label="Описание"
              value={editing.form.description}
              onChange={(description) => change({ description })}
              multiline
            />
            <label className="check">
              <input
                type="checkbox"
                checked={editing.form.is_active}
                onChange={(event) => change({ is_active: event.target.checked })}
              />
              Активно
            </label>
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
