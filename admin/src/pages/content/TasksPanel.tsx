import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Badge, Banner } from "../../components/Badge";
import { LocalizedInputs } from "../../components/LocalizedInputs";
import { Modal } from "../../components/Modal";
import { errorMessage, fromLocalInput, loc, toLocalInput } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { CatalogItemRow, LocalizedText, TaskGiftRow, TaskRow } from "../../lib/types";

interface TaskForm {
  code: string;
  category: string;
  scope: string;
  verification_type: string;
  target_value: string;
  unit: string;
  xp_reward: string;
  coin_reward: string;
  min_level: string;
  icon_key: string;
  title: LocalizedText;
  description: LocalizedText;
  instructions: LocalizedText;
  starts_at: string;
  ends_at: string;
  is_active: boolean;
  gifts: string[];
}

type GiftItem = Pick<CatalogItemRow, "id" | "name">;

const emptyForm: TaskForm = {
  code: "",
  category: "physical",
  scope: "daily",
  verification_type: "auto",
  target_value: "1",
  unit: "",
  xp_reward: "20",
  coin_reward: "3",
  min_level: "1",
  icon_key: "",
  title: { ru: "", uz: "", en: "" },
  description: { ru: "", uz: "", en: "" },
  instructions: { ru: "", uz: "", en: "" },
  starts_at: "",
  ends_at: "",
  is_active: true,
  gifts: [],
};

function rowToForm(row: TaskRow, gifts: string[]): TaskForm {
  return {
    code: row.code,
    category: row.category,
    scope: row.scope,
    verification_type: row.verification_type,
    target_value: String(row.target_value ?? 1),
    unit: row.unit ?? "",
    xp_reward: String(row.xp_reward ?? 0),
    coin_reward: String(row.coin_reward ?? 0),
    min_level: String(row.min_level ?? 1),
    icon_key: row.icon_key ?? "",
    title: { ru: row.title?.ru ?? "", uz: row.title?.uz ?? "", en: row.title?.en ?? "" },
    description: { ru: row.description?.ru ?? "", uz: row.description?.uz ?? "", en: row.description?.en ?? "" },
    instructions: { ru: row.instructions?.ru ?? "", uz: row.instructions?.uz ?? "", en: row.instructions?.en ?? "" },
    starts_at: toLocalInput(row.starts_at),
    ends_at: toLocalInput(row.ends_at),
    is_active: row.is_active,
    gifts,
  };
}

export function TasksPanel() {
  const [rows, setRows] = useState<TaskRow[]>([]);
  const [items, setItems] = useState<GiftItem[]>([]);
  const [gifts, setGifts] = useState<TaskGiftRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<TaskForm>(emptyForm);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [query, setQuery] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const [tasks, catalog, rewards] = await Promise.all([
      supabase.from("tasks").select("*").order("code"),
      supabase.from("catalog_items").select("id, name").order("code"),
      supabase.from("task_rewards").select("task_id, item_id").eq("kind", "item"),
    ]);
    const loadError = tasks.error ?? catalog.error ?? rewards.error;
    if (loadError) setError(errorMessage(loadError));
    setRows((tasks.data ?? []) as TaskRow[]);
    setItems((catalog.data ?? []) as GiftItem[]);
    setGifts((rewards.data ?? []) as TaskGiftRow[]);
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function giftsOf(taskId: string): string[] {
    return gifts.filter((gift) => gift.task_id === taskId).map((gift) => gift.item_id);
  }

  function openCreate() {
    setForm(emptyForm);
    setEditingId(null);
    setCreating(true);
    setFormError(null);
  }

  function openEdit(row: TaskRow) {
    setForm(rowToForm(row, giftsOf(row.id)));
    setEditingId(row.id);
    setCreating(false);
    setFormError(null);
  }

  function closeModal() {
    setCreating(false);
    setEditingId(null);
    setFormError(null);
  }

  const modalOpen = creating || editingId !== null;

  async function save(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setFormError(null);
    const params = {
      p_id: editingId,
      p_code: form.code.trim(),
      p_category: form.category,
      p_scope: form.scope,
      p_title: form.title,
      p_description: form.description,
      p_instructions: form.instructions,
      p_verification_type: form.verification_type,
      p_target_value: Math.max(1, Number(form.target_value) || 1),
      p_unit: form.unit.trim() || null,
      p_xp_reward: Math.max(0, Number(form.xp_reward) || 0),
      p_coin_reward: Math.max(0, Number(form.coin_reward) || 0),
      p_icon_key: form.icon_key.trim() || null,
      p_min_level: Math.max(1, Number(form.min_level) || 1),
      p_is_active: form.is_active,
      p_starts_at: fromLocalInput(form.starts_at),
      p_ends_at: fromLocalInput(form.ends_at),
    };
    const { data: saved, error: rpcError } = await supabase.rpc("admin_upsert_task", params);
    if (rpcError) {
      setFormError(errorMessage(rpcError));
      setSaving(false);
      return;
    }
    const taskId = (saved as { id: string }).id;
    if (giftsOf(taskId).sort().join() !== [...form.gifts].sort().join()) {
      const { error: giftError } = await supabase.rpc("admin_set_task_gifts", { p_task_id: taskId, p_item_ids: form.gifts });
      if (giftError) {
        // The task itself is saved: stay on it, so that a second try does not create it again.
        setEditingId(taskId);
        setCreating(false);
        setFormError(`Задание сохранено, но подарок нет: ${errorMessage(giftError)}`);
        setSaving(false);
        await load();
        return;
      }
    }
    setSaving(false);
    closeModal();
    setNotice(editingId ? "Задание обновлено." : "Задание создано.");
    await load();
  }

  const filtered = rows.filter((row) => {
    const needle = query.trim().toLowerCase();
    if (!needle) return true;
    return (
      row.code.toLowerCase().includes(needle) ||
      loc(row.title).toLowerCase().includes(needle) ||
      row.category.includes(needle) ||
      row.scope.includes(needle)
    );
  });

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Задания</h2>
          <p className="muted">Всего: {rows.length}</p>
        </div>
        <div className="head-actions">
          <input
            type="search"
            className="search"
            placeholder="Поиск по коду или названию"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />
          <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
            Обновить
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            Новое задание
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем задания…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Код</th>
                <th>Название</th>
                <th>Категория / охват</th>
                <th>Проверка</th>
                <th>Награда</th>
                <th>Статус</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {filtered.map((row) => (
                <tr key={row.id}>
                  <td className="mono">{row.code}</td>
                  <td>
                    <div className="row-title">{loc(row.title) || "—"}</div>
                    <div className="row-sub">
                      цель {row.target_value} {row.unit ?? ""} · ур. {row.min_level}+
                    </div>
                  </td>
                  <td>
                    <Badge tone="info">{row.category}</Badge> <Badge>{row.scope}</Badge>
                  </td>
                  <td>
                    <Badge tone={row.verification_type === "auto" ? "ok" : row.verification_type === "health_connect" ? "info" : "warn"}>
                      {row.verification_type}
                    </Badge>
                  </td>
                  <td className="mono">
                    {row.xp_reward} XP / {row.coin_reward} монет
                    {giftsOf(row.id).length > 0 ? <div className="row-sub">+ подарок ({giftsOf(row.id).length})</div> : null}
                  </td>
                  <td>
                    <Badge tone={row.is_active ? "ok" : "neutral"}>{row.is_active ? "активно" : "выключено"}</Badge>
                  </td>
                  <td className="cell-actions">
                    <button type="button" className="btn btn-ghost btn-small" onClick={() => openEdit(row)}>
                      Изменить
                    </button>
                  </td>
                </tr>
              ))}
              {filtered.length === 0 ? (
                <tr>
                  <td colSpan={7} className="muted">
                    Ничего не найдено.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>
      )}

      {modalOpen ? (
        <Modal
          title={editingId ? "Редактирование задания" : "Новое задание"}
          onClose={closeModal}
          footer={
            <>
              <button type="button" className="btn btn-ghost" onClick={closeModal}>
                Отмена
              </button>
              <button type="submit" form="task-form" className="btn btn-primary" disabled={saving}>
                {saving ? "Сохраняем…" : "Сохранить"}
              </button>
            </>
          }
        >
          <form id="task-form" className="stack" onSubmit={save}>
            {formError ? <Banner tone="error">{formError}</Banner> : null}
            <div className="form-grid">
              <div className="field">
                <label>Код</label>
                <input
                  value={form.code}
                  onChange={(event) => setForm({ ...form, code: event.target.value })}
                  required
                  placeholder="daily_water"
                />
              </div>
              <div className="field">
                <label>Категория</label>
                <select value={form.category} onChange={(event) => setForm({ ...form, category: event.target.value })}>
                  <option value="physical">physical</option>
                  <option value="intellectual">intellectual</option>
                  <option value="creative">creative</option>
                  <option value="social">social</option>
                  <option value="collective">collective</option>
                </select>
              </div>
              <div className="field">
                <label>Охват</label>
                <select value={form.scope} onChange={(event) => setForm({ ...form, scope: event.target.value })}>
                  <option value="daily">daily</option>
                  <option value="weekly">weekly</option>
                  <option value="seasonal">seasonal</option>
                  <option value="group">group</option>
                  <option value="event">event</option>
                </select>
              </div>
              <div className="field">
                <label>Проверка</label>
                <select
                  value={form.verification_type}
                  onChange={(event) => setForm({ ...form, verification_type: event.target.value })}
                >
                  <option value="auto">auto</option>
                  <option value="photo">photo</option>
                  <option value="moderation">moderation</option>
                  <option value="health_connect">health_connect</option>
                </select>
              </div>
              <div className="field">
                <label>Цель (target_value)</label>
                <input
                  type="number"
                  min={1}
                  value={form.target_value}
                  onChange={(event) => setForm({ ...form, target_value: event.target.value })}
                />
              </div>
              <div className="field">
                <label>Единица</label>
                <input value={form.unit} onChange={(event) => setForm({ ...form, unit: event.target.value })} placeholder="steps" />
              </div>
              <div className="field">
                <label>XP</label>
                <input
                  type="number"
                  min={0}
                  value={form.xp_reward}
                  onChange={(event) => setForm({ ...form, xp_reward: event.target.value })}
                />
              </div>
              <div className="field">
                <label>Монеты</label>
                <input
                  type="number"
                  min={0}
                  value={form.coin_reward}
                  onChange={(event) => setForm({ ...form, coin_reward: event.target.value })}
                />
              </div>
              <div className="field">
                <label>Мин. уровень зверя</label>
                <input
                  type="number"
                  min={1}
                  value={form.min_level}
                  onChange={(event) => setForm({ ...form, min_level: event.target.value })}
                />
              </div>
              <div className="field">
                <label>Иконка (icon_key)</label>
                <input value={form.icon_key} onChange={(event) => setForm({ ...form, icon_key: event.target.value })} />
              </div>
              <div className="field">
                <label>Начало (необязательно)</label>
                <input
                  type="datetime-local"
                  value={form.starts_at}
                  onChange={(event) => setForm({ ...form, starts_at: event.target.value })}
                />
              </div>
              <div className="field">
                <label>Окончание (необязательно)</label>
                <input
                  type="datetime-local"
                  value={form.ends_at}
                  onChange={(event) => setForm({ ...form, ends_at: event.target.value })}
                />
              </div>
            </div>
            <GiftPicker items={items} chosen={form.gifts} onChange={(chosen) => setForm({ ...form, gifts: chosen })} />
            <LocalizedInputs label="Название" value={form.title} onChange={(title) => setForm({ ...form, title })} />
            <LocalizedInputs
              label="Описание"
              value={form.description}
              onChange={(description) => setForm({ ...form, description })}
              multiline
            />
            <LocalizedInputs
              label="Инструкция"
              value={form.instructions}
              onChange={(instructions) => setForm({ ...form, instructions })}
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
          </form>
        </Modal>
      ) : null}
    </section>
  );
}

const MAX_GIFTS = 5;

function GiftPicker({ items, chosen, onChange }: { items: GiftItem[]; chosen: string[]; onChange: (chosen: string[]) => void }) {
  const nameOf = (id: string) => loc(items.find((item) => item.id === id)?.name) || id;
  return (
    <div className="field">
      <label htmlFor="task-gift">Подарки из магазина</label>
      {chosen.length > 0 ? (
        <div className="chip-row">
          {chosen.map((id) => (
            <button
              key={id}
              type="button"
              className="btn btn-ghost btn-small"
              aria-label={`Убрать: ${nameOf(id)}`}
              onClick={() => onChange(chosen.filter((other) => other !== id))}
            >
              {nameOf(id)} ✕
            </button>
          ))}
        </div>
      ) : null}
      <select
        id="task-gift"
        value=""
        disabled={chosen.length >= MAX_GIFTS}
        onChange={(event) => onChange([...chosen, event.target.value])}
      >
        <option value="">{chosen.length >= MAX_GIFTS ? "Больше пяти нельзя" : "Добавить подарок…"}</option>
        {items
          .filter((item) => !chosen.includes(item.id))
          .map((item) => (
            <option key={item.id} value={item.id}>
              {loc(item.name)}
            </option>
          ))}
      </select>
    </div>
  );
}
