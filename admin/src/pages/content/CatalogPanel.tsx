import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Badge, Banner } from "../../components/Badge";
import { LocalizedInputs } from "../../components/LocalizedInputs";
import { Modal } from "../../components/Modal";
import { errorMessage, loc } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { CatalogItemRow, LocalizedText } from "../../lib/types";

interface CatalogForm {
  code: string;
  category: string;
  rarity: string;
  name: LocalizedText;
  description: LocalizedText;
  currency: string;
  price: string;
  preview_key: string;
  is_active: boolean;
}

const emptyForm: CatalogForm = {
  code: "",
  category: "accessory",
  rarity: "common",
  name: { ru: "", uz: "", en: "" },
  description: { ru: "", uz: "", en: "" },
  currency: "coins",
  price: "100",
  preview_key: "",
  is_active: true,
};

function rowToForm(row: CatalogItemRow): CatalogForm {
  return {
    code: row.code,
    category: row.category,
    rarity: row.rarity,
    name: { ru: row.name?.ru ?? "", uz: row.name?.uz ?? "", en: row.name?.en ?? "" },
    description: { ru: row.description?.ru ?? "", uz: row.description?.uz ?? "", en: row.description?.en ?? "" },
    currency: row.currency,
    price: String(row.price ?? 0),
    preview_key: row.preview_key ?? "",
    is_active: row.is_active,
  };
}

export function CatalogPanel() {
  const [rows, setRows] = useState<CatalogItemRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<CatalogForm>(emptyForm);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const { data, error: loadError } = await supabase
      .from("catalog_items")
      .select("*")
      .order("category")
      .order("price");
    if (loadError) setError(errorMessage(loadError));
    else setRows((data ?? []) as CatalogItemRow[]);
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function openCreate() {
    setForm(emptyForm);
    setEditingId(null);
    setCreating(true);
    setFormError(null);
  }

  function openEdit(row: CatalogItemRow) {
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
    const { error: rpcError } = await supabase.rpc("admin_upsert_catalog_item", {
      p_id: editingId,
      p_code: form.code.trim(),
      p_category: form.category,
      p_rarity: form.rarity,
      p_name: form.name,
      p_description: form.description,
      p_currency: form.currency,
      p_price: Math.max(0, Number(form.price) || 0),
      p_preview_key: form.preview_key.trim() || null,
      p_metadata: null,
      p_available_from: null,
      p_available_to: null,
      p_is_active: form.is_active,
    });
    if (rpcError) {
      setFormError(errorMessage(rpcError));
      setSaving(false);
      return;
    }
    setSaving(false);
    closeModal();
    setNotice(editingId ? "Товар обновлён." : "Товар создан.");
    await load();
  }

  const modalOpen = creating || editingId !== null;

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Магазин</h2>
          <p className="muted">Косметика · всего: {rows.length}</p>
        </div>
        <div className="head-actions">
          <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
            Обновить
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            Новый товар
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем товары…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Код</th>
                <th>Название</th>
                <th>Категория</th>
                <th>Редкость</th>
                <th>Цена</th>
                <th>Статус</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row.id}>
                  <td className="mono">{row.code}</td>
                  <td>
                    <div className="row-title">{loc(row.name) || "—"}</div>
                    <div className="row-sub">{loc(row.description)}</div>
                  </td>
                  <td>
                    <Badge tone="info">{row.category}</Badge>
                  </td>
                  <td>
                    <Badge tone={row.rarity === "legendary" ? "warn" : row.rarity === "epic" ? "info" : "neutral"}>
                      {row.rarity}
                    </Badge>
                  </td>
                  <td className="mono">
                    {row.price} {row.currency === "crystals" ? "кр." : "монет"}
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
              {rows.length === 0 ? (
                <tr>
                  <td colSpan={7} className="muted">
                    Товаров пока нет.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>
      )}

      {modalOpen ? (
        <Modal
          title={editingId ? "Редактирование товара" : "Новый товар"}
          onClose={closeModal}
          footer={
            <>
              <button type="button" className="btn btn-ghost" onClick={closeModal}>
                Отмена
              </button>
              <button type="submit" form="catalog-form" className="btn btn-primary" disabled={saving}>
                {saving ? "Сохраняем…" : "Сохранить"}
              </button>
            </>
          }
        >
          <form id="catalog-form" className="stack" onSubmit={save}>
            {formError ? <Banner tone="error">{formError}</Banner> : null}
            <div className="form-grid">
              <div className="field">
                <label>Код</label>
                <input value={form.code} onChange={(event) => setForm({ ...form, code: event.target.value })} required />
              </div>
              <div className="field">
                <label>Категория</label>
                <select value={form.category} onChange={(event) => setForm({ ...form, category: event.target.value })}>
                  <option value="skin">skin</option>
                  <option value="accessory">accessory</option>
                  <option value="effect">effect</option>
                  <option value="theme">theme</option>
                  <option value="decoration">decoration</option>
                </select>
              </div>
              <div className="field">
                <label>Редкость</label>
                <select value={form.rarity} onChange={(event) => setForm({ ...form, rarity: event.target.value })}>
                  <option value="common">common</option>
                  <option value="rare">rare</option>
                  <option value="epic">epic</option>
                  <option value="legendary">legendary</option>
                  <option value="special">special</option>
                </select>
              </div>
              <div className="field">
                <label>Валюта</label>
                <select value={form.currency} onChange={(event) => setForm({ ...form, currency: event.target.value })}>
                  <option value="coins">coins</option>
                  <option value="crystals">crystals</option>
                </select>
              </div>
              <div className="field">
                <label>Цена</label>
                <input
                  type="number"
                  min={0}
                  value={form.price}
                  onChange={(event) => setForm({ ...form, price: event.target.value })}
                />
              </div>
              <div className="field">
                <label>preview_key</label>
                <input
                  value={form.preview_key}
                  onChange={(event) => setForm({ ...form, preview_key: event.target.value })}
                />
              </div>
            </div>
            <LocalizedInputs label="Название" value={form.name} onChange={(name) => setForm({ ...form, name })} />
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
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
