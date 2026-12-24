import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Badge, Banner } from "../../components/Badge";
import { LocalizedInputs } from "../../components/LocalizedInputs";
import { Modal } from "../../components/Modal";
import { errorMessage, loc } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { LocalizedText, SpeciesRow } from "../../lib/types";

interface SpeciesForm {
  code: string;
  rarity: string;
  names: LocalizedText;
  descriptions: LocalizedText;
  palette: { primary: string; secondary: string; accent: string; glow: string };
  traits: { horn: string; ears: string; tail: string; pattern: string; eyes: string };
  is_active: boolean;
}

const defaultPalette = { primary: "#3F7D5B", secondary: "#E7B75B", accent: "#F4E3C1", glow: "#8BD3A8" };
const defaultTraits = { horn: "none", ears: "round", tail: "short", pattern: "plain", eyes: "round" };

const emptyForm: SpeciesForm = {
  code: "",
  rarity: "common",
  names: { ru: "", uz: "", en: "" },
  descriptions: { ru: "", uz: "", en: "" },
  palette: defaultPalette,
  traits: defaultTraits,
  is_active: true,
};

const paletteLabels: Array<{ key: keyof SpeciesForm["palette"]; label: string }> = [
  { key: "primary", label: "Основной" },
  { key: "secondary", label: "Вторичный" },
  { key: "accent", label: "Акцент" },
  { key: "glow", label: "Свечение" },
];

const traitFields: Array<{ key: keyof SpeciesForm["traits"]; label: string; options: string[] }> = [
  { key: "horn", label: "Рога", options: ["none", "curved", "crown", "antlers", "single", "twin"] },
  { key: "ears", label: "Уши", options: ["round", "pointy", "long", "tufted"] },
  { key: "tail", label: "Хвост", options: ["short", "long", "fluffy", "flame", "stub"] },
  { key: "pattern", label: "Узор", options: ["plain", "stripes", "spots", "diamonds", "gradient"] },
  { key: "eyes", label: "Глаза", options: ["round"] },
];

function rowToForm(row: SpeciesRow): SpeciesForm {
  return {
    code: row.code,
    rarity: row.rarity,
    names: { ru: row.names?.ru ?? "", uz: row.names?.uz ?? "", en: row.names?.en ?? "" },
    descriptions: { ru: row.descriptions?.ru ?? "", uz: row.descriptions?.uz ?? "", en: row.descriptions?.en ?? "" },
    palette: { ...defaultPalette, ...(row.palette ?? {}) },
    traits: { ...defaultTraits, ...(row.traits ?? {}) },
    is_active: row.is_active,
  };
}

export function SpeciesPanel() {
  const [rows, setRows] = useState<SpeciesRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<SpeciesForm>(emptyForm);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const { data, error: loadError } = await supabase.from("beast_species").select("*").order("code");
    if (loadError) setError(errorMessage(loadError));
    else setRows((data ?? []) as SpeciesRow[]);
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function openCreate() {
    setForm({ ...emptyForm, palette: { ...defaultPalette }, traits: { ...defaultTraits } });
    setEditingId(null);
    setCreating(true);
    setFormError(null);
  }

  function openEdit(row: SpeciesRow) {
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
    const { error: rpcError } = await supabase.rpc("admin_upsert_species", {
      p_id: editingId,
      p_code: form.code.trim(),
      p_names: form.names,
      p_descriptions: form.descriptions,
      p_rarity: form.rarity,
      p_palette: form.palette,
      p_traits: form.traits,
      p_is_active: form.is_active,
    });
    if (rpcError) {
      setFormError(errorMessage(rpcError));
      setSaving(false);
      return;
    }
    setSaving(false);
    closeModal();
    setNotice(editingId ? "Вид обновлён." : "Вид создан.");
    await load();
  }

  const modalOpen = creating || editingId !== null;

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Виды зверей</h2>
          <p className="muted">Всего: {rows.length}</p>
        </div>
        <div className="head-actions">
          <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
            Обновить
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            Новый вид
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем виды…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Код</th>
                <th>Название</th>
                <th>Редкость</th>
                <th>Палитра</th>
                <th>Черты</th>
                <th>Статус</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((row) => {
                const palette = { ...defaultPalette, ...(row.palette ?? {}) };
                const traits = { ...defaultTraits, ...(row.traits ?? {}) };
                return (
                  <tr key={row.id}>
                    <td className="mono">{row.code}</td>
                    <td>
                      <div className="row-title">{loc(row.names) || "—"}</div>
                      <div className="row-sub">{loc(row.descriptions)}</div>
                    </td>
                    <td>
                      <Badge tone={row.rarity === "legendary" ? "warn" : row.rarity === "epic" ? "info" : "neutral"}>
                        {row.rarity}
                      </Badge>
                    </td>
                    <td>
                      <div className="swatches" title={`${palette.primary} ${palette.secondary} ${palette.accent} ${palette.glow}`}>
                        {paletteLabels.map((item) => (
                          <span
                            key={item.key}
                            className="swatch"
                            style={{ background: palette[item.key] }}
                            title={`${item.label}: ${palette[item.key]}`}
                          />
                        ))}
                      </div>
                    </td>
                    <td className="small">
                      {traits.horn} · {traits.ears} · {traits.tail} · {traits.pattern}
                    </td>
                    <td>
                      <Badge tone={row.is_active ? "ok" : "neutral"}>{row.is_active ? "активен" : "выключен"}</Badge>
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
                    Видов пока нет.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>
      )}

      {modalOpen ? (
        <Modal
          title={editingId ? "Редактирование вида" : "Новый вид"}
          onClose={closeModal}
          footer={
            <>
              <button type="button" className="btn btn-ghost" onClick={closeModal}>
                Отмена
              </button>
              <button type="submit" form="species-form" className="btn btn-primary" disabled={saving}>
                {saving ? "Сохраняем…" : "Сохранить"}
              </button>
            </>
          }
        >
          <form id="species-form" className="stack" onSubmit={save}>
            {formError ? <Banner tone="error">{formError}</Banner> : null}
            <div className="form-grid">
              <div className="field">
                <label>Код</label>
                <input value={form.code} onChange={(event) => setForm({ ...form, code: event.target.value })} required />
              </div>
              <div className="field">
                <label>Редкость</label>
                <select value={form.rarity} onChange={(event) => setForm({ ...form, rarity: event.target.value })}>
                  <option value="common">common</option>
                  <option value="rare">rare</option>
                  <option value="epic">epic</option>
                  <option value="legendary">legendary</option>
                </select>
              </div>
            </div>

            <div className="field">
              <label>Палитра</label>
              <div className="palette-grid">
                {paletteLabels.map((item) => (
                  <div key={item.key} className="palette-item">
                    <span>{item.label}</span>
                    <div className="palette-control">
                      <input
                        type="color"
                        value={form.palette[item.key]}
                        onChange={(event) =>
                          setForm({ ...form, palette: { ...form.palette, [item.key]: event.target.value } })
                        }
                        aria-label={item.label}
                      />
                      <code>{form.palette[item.key]}</code>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="field">
              <label>Черты</label>
              <div className="form-grid">
                {traitFields.map((item) => (
                  <div key={item.key} className="field">
                    <label>{item.label}</label>
                    <select
                      value={form.traits[item.key]}
                      onChange={(event) =>
                        setForm({ ...form, traits: { ...form.traits, [item.key]: event.target.value } })
                      }
                    >
                      {item.options.map((option) => (
                        <option key={option} value={option}>
                          {option}
                        </option>
                      ))}
                    </select>
                  </div>
                ))}
              </div>
            </div>

            <LocalizedInputs label="Название" value={form.names} onChange={(names) => setForm({ ...form, names })} />
            <LocalizedInputs
              label="Описание"
              value={form.descriptions}
              onChange={(descriptions) => setForm({ ...form, descriptions })}
              multiline
            />
            <label className="check">
              <input
                type="checkbox"
                checked={form.is_active}
                onChange={(event) => setForm({ ...form, is_active: event.target.checked })}
              />
              Активен
            </label>
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
