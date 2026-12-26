import { useCallback, useEffect, useMemo, useState, type FormEvent } from "react";
import { Badge, Banner } from "../../components/Badge";
import { LocalizedInputs } from "../../components/LocalizedInputs";
import { Modal } from "../../components/Modal";
import { errorMessage, loc } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { CityRow, DistrictRow, LocalizedText, RegionRow } from "../../lib/types";

/** There are thousands of mahallas, so the server looks for them and only one page is shown. */
const PAGE_SIZE = 50;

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
  egg_threshold: "20",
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

/** Quoted for PostgREST, where commas and brackets would otherwise end the condition. */
function searchPattern(text: string): string | null {
  const value = text.trim().replace(/[\\%_"*]/g, "");
  return value ? `"%${value}%"` : null;
}

export function DistrictsPanel() {
  const [rows, setRows] = useState<DistrictRow[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [cityFilter, setCityFilter] = useState("");
  const [onlyAdded, setOnlyAdded] = useState(false);
  const [regions, setRegions] = useState<RegionRow[]>([]);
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
    let query = supabase.from("districts").select("*", { count: "exact" });
    if (cityFilter) query = query.eq("city_id", cityFilter);
    if (onlyAdded) query = query.not("created_by", "is", null);
    const pattern = searchPattern(search);
    if (pattern) query = query.or(["names->>ru", "names->>uz", "slug"].map((column) => `${column}.ilike.${pattern}`).join(","));
    const from = page * PAGE_SIZE;
    const { data, count, error: loadError } = await query
      .order("created_at", { ascending: false })
      .order("slug")
      .range(from, from + PAGE_SIZE - 1);
    return { data: (data ?? []) as DistrictRow[], count: count ?? 0, loadError };
  }, [cityFilter, onlyAdded, page, search]);

  const show = useCallback((result: Awaited<ReturnType<typeof load>>) => {
    if (result.loadError) setError(errorMessage(result.loadError));
    else {
      setRows(result.data);
      setTotal(result.count);
    }
    setLoading(false);
  }, []);

  const reload = useCallback(async () => show(await load()), [load, show]);

  useEffect(() => {
    let current = true;
    const timer = window.setTimeout(async () => {
      const result = await load();
      // An answer to an earlier question must not replace the latest one.
      if (current) show(result);
    }, 250);
    return () => {
      current = false;
      window.clearTimeout(timer);
    };
  }, [load, show]);

  useEffect(() => {
    void Promise.all([
      supabase.from("regions").select("id, names").order("slug"),
      supabase.from("cities").select("id, region_id, kind, names").eq("is_active", true),
    ]).then(([regionsRes, citiesRes]) => {
      const failure = regionsRes.error ?? citiesRes.error;
      if (failure) setError(errorMessage(failure));
      setRegions((regionsRes.data ?? []) as RegionRow[]);
      setCities((citiesRes.data ?? []) as CityRow[]);
    });
  }, []);

  /** Cities first, then districts, each under its region. */
  const cityGroups = useMemo(
    () =>
      [...regions, null]
        .map((region) => ({
          id: region?.id ?? "none",
          label: region ? loc(region.names) : "Без области",
          cities: cities
            .filter((city) => city.region_id === (region?.id ?? null))
            .sort((a, b) => a.kind.localeCompare(b.kind) || loc(a.names).localeCompare(loc(b.names), "ru")),
        }))
        .filter((group) => group.cities.length > 0),
    [cities, regions],
  );

  const cityOptions = cityGroups.map((group) => (
    <optgroup key={group.id} label={group.label}>
      {group.cities.map((city) => (
        <option key={city.id} value={city.id}>
          {loc(city.names) || city.id}
        </option>
      ))}
    </optgroup>
  ));

  function openCreate() {
    setForm({ ...emptyForm, city_id: cityFilter });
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
    setNotice(editingId ? "Махалля обновлена." : "Махалля создана.");
    await reload();
  }

  function cityName(cityId: string): string {
    const city = cities.find((item) => item.id === cityId);
    const region = regions.find((item) => item.id === city?.region_id);
    return [loc(region?.names), loc(city?.names)].filter(Boolean).join(", ") || "—";
  }

  const modalOpen = creating || editingId !== null;

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Махалли</h2>
          <p className="muted">Найдено: {total}</p>
        </div>
        <div className="head-actions">
          <button type="button" className="btn btn-secondary" onClick={() => void reload()} disabled={loading}>
            Обновить
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreate} disabled={cities.length === 0}>
            Новая махалля
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      <div className="form-grid">
        <div className="field">
          <label htmlFor="mahalla-search">Поиск</label>
          <input
            id="mahalla-search"
            type="search"
            value={search}
            placeholder="Название или slug"
            onChange={(event) => {
              setSearch(event.target.value);
              setPage(0);
            }}
          />
        </div>
        <div className="field">
          <label htmlFor="mahalla-city">Город или район</label>
          <select
            id="mahalla-city"
            value={cityFilter}
            onChange={(event) => {
              setCityFilter(event.target.value);
              setPage(0);
            }}
          >
            <option value="">Вся страна</option>
            {cityOptions}
          </select>
        </div>
        <label className="check">
          <input
            type="checkbox"
            checked={onlyAdded}
            onChange={(event) => {
              setOnlyAdded(event.target.checked);
              setPage(0);
            }}
          />
          Только добавленные жителями
        </label>
      </div>

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем махалли…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Название</th>
                <th>Где находится</th>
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
                    <Badge tone={row.is_active ? "ok" : "neutral"}>{row.is_active ? "активна" : "выключена"}</Badge>
                    {row.created_by ? <Badge tone="info">добавил житель</Badge> : null}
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
                    Ничего не найдено.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>
      )}

      {total > PAGE_SIZE ? (
        <div className="head-actions">
          <button type="button" className="btn btn-ghost btn-small" onClick={() => setPage(page - 1)} disabled={page === 0}>
            Назад
          </button>
          <span className="muted">
            {page + 1} из {Math.ceil(total / PAGE_SIZE)}
          </span>
          <button
            type="button"
            className="btn btn-ghost btn-small"
            onClick={() => setPage(page + 1)}
            disabled={(page + 1) * PAGE_SIZE >= total}
          >
            Вперёд
          </button>
        </div>
      ) : null}

      {modalOpen ? (
        <Modal
          title={editingId ? "Редактирование махалли" : "Новая махалля"}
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
                <label>Город или район</label>
                <select
                  value={form.city_id}
                  onChange={(event) => setForm({ ...form, city_id: event.target.value })}
                  required
                >
                  <option value="">Выберите город или район</option>
                  {cityOptions}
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
              Активна
            </label>
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
