import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Badge, Banner } from "../../components/Badge";
import { LocalizedInputs } from "../../components/LocalizedInputs";
import { Modal } from "../../components/Modal";
import { errorMessage, loc } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { CityRow, DistrictRow, LocalizedText } from "../../lib/types";

interface DistrictForm {
  city_id: string;
  slug: string;
  names: LocalizedText;
  description: LocalizedText;
  egg_threshold: string;
  is_active: boolean;
}

const emptyForm: DistrictForm = {
  city_id: "",
  slug: "",
  names: { ru: "", uz: "", en: "" },
  description: { ru: "", uz: "", en: "" },
  egg_threshold: "50",
  is_active: true,
};

function rowToForm(row: DistrictRow): DistrictForm {
  return {
    city_id: row.city_id,
    slug: row.slug,
    names: { ru: row.names?.ru ?? "", uz: row.names?.uz ?? "", en: row.names?.en ?? "" },
    description: { ru: row.description?.ru ?? "", uz: row.description?.uz ?? "", en: row.description?.en ?? "" },
    egg_threshold: String(row.egg_threshold ?? 50),
    is_active: row.is_active,
  };
}

export function DistrictsPanel() {
  const [rows, setRows] = useState<DistrictRow[]>([]);
  const [cities, setCities] = useState<CityRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<DistrictForm>(emptyForm);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const [districtsRes, citiesRes] = await Promise.all([
      supabase.from("districts").select("*").order("slug"),
      supabase.from("cities").select("id, names").order("created_at"),
    ]);
    if (districtsRes.error) setError(errorMessage(districtsRes.error));
    else setRows((districtsRes.data ?? []) as DistrictRow[]);
    if (citiesRes.error && !districtsRes.error) setError(errorMessage(citiesRes.error));
    else setCities((citiesRes.data ?? []) as CityRow[]);
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  function openCreate() {
    setForm({ ...emptyForm, city_id: cities[0]?.id ?? "" });
    setEditingId(null);
    setCreating(true);
    setFormError(null);
  }

  function openEdit(row: DistrictRow) {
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
    const { error: rpcError } = await supabase.rpc("admin_upsert_district", {
      p_id: editingId,
      p_city_id: form.city_id || null,
      p_slug: form.slug.trim() || null,
      p_names: form.names,
      p_description: form.description,
      p_egg_threshold: Math.max(1, Number(form.egg_threshold) || 50),
      p_is_active: form.is_active,
    });
    if (rpcError) {
      setFormError(errorMessage(rpcError));
      setSaving(false);
      return;
    }
    setSaving(false);
    closeModal();
    setNotice(editingId ? "Район обновлён." : "Район создан.");
    await load();
  }

  function cityName(cityId: string): string {
    const city = cities.find((item) => item.id === cityId);
    return loc(city?.names) || "—";
  }

  const modalOpen = creating || editingId !== null;

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Районы</h2>
          <p className="muted">Махалли · всего: {rows.length}</p>
        </div>
        <div className="head-actions">
          <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
            Обновить
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate} disabled={cities.length === 0}>
            Новый район
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем районы…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Название</th>
                <th>Город</th>
                <th>slug</th>
                <th>Порог яйца</th>
                <th>Уровень / опыт</th>
                <th>Статус</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row.id}>
                  <td>
                    <div className="row-title">{loc(row.names) || row.slug}</div>
                    <div className="row-sub">{loc(row.description)}</div>
                  </td>
                  <td>{cityName(row.city_id)}</td>
                  <td className="mono">{row.slug}</td>
                  <td className="mono">{row.egg_threshold}</td>
                  <td className="mono">
                    {row.level} / {row.total_xp} XP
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
              ))}
              {rows.length === 0 ? (
                <tr>
                  <td colSpan={7} className="muted">
                    Районов пока нет.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>
      )}

      {modalOpen ? (
        <Modal
          title={editingId ? "Редактирование района" : "Новый район"}
          onClose={closeModal}
          footer={
            <>
              <button type="button" className="btn btn-ghost" onClick={closeModal}>
                Отмена
              </button>
              <button type="submit" form="district-form" className="btn btn-primary" disabled={saving}>
                {saving ? "Сохраняем…" : "Сохранить"}
              </button>
            </>
          }
        >
          <form id="district-form" className="stack" onSubmit={save}>
            {formError ? <Banner tone="error">{formError}</Banner> : null}
            <div className="form-grid">
              <div className="field">
                <label>Город</label>
                <select
                  value={form.city_id}
                  onChange={(event) => setForm({ ...form, city_id: event.target.value })}
                  required
                >
                  <option value="">Выберите город</option>
                  {cities.map((city) => (
                    <option key={city.id} value={city.id}>
                      {loc(city.names) || city.id}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>slug</label>
                <input
                  value={form.slug}
                  onChange={(event) => setForm({ ...form, slug: event.target.value })}
                  required
                  placeholder="oqtepa"
                />
              </div>
              <div className="field">
                <label>Порог яйца (жителей)</label>
                <input
                  type="number"
                  min={1}
                  value={form.egg_threshold}
                  onChange={(event) => setForm({ ...form, egg_threshold: event.target.value })}
                />
              </div>
            </div>
            <LocalizedInputs label="Название" value={form.names} onChange={(names) => setForm({ ...form, names })} />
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
              Активен
            </label>
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
