import { useCallback, useEffect, useState } from "react";
import { Badge, Banner } from "../../components/Badge";
import { errorMessage, formatDateTime, loc } from "../../lib/format";
import { supabase } from "../../lib/supabase";
import type { CityRow, UserRow } from "../../lib/types";

export function UsersPanel() {
  const [rows, setRows] = useState<UserRow[]>([]);
  const [districts, setDistricts] = useState<Map<string, string>>(new Map());
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [drafts, setDrafts] = useState<Record<string, string>>({});
  const [query, setQuery] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    const profilesRes = await supabase
      .from("profiles")
      .select("id, username, display_name, role, district_id, is_profile_public, created_at")
      .order("created_at", { ascending: false })
      .limit(200);
    if (profilesRes.error) {
      setError(errorMessage(profilesRes.error));
      setLoading(false);
      return;
    }
    const users = (profilesRes.data ?? []) as UserRow[];
    setRows(users);
    // Only the districts of these people: the whole list is longer than one answer of the server.
    const ids = [...new Set(users.flatMap((user) => user.district_id ?? []))];
    const districtsRes = await supabase.from("districts").select("id, names").in("id", ids);
    if (!districtsRes.error) {
      const map = new Map<string, string>();
      for (const district of (districtsRes.data ?? []) as Array<Pick<CityRow, "id" | "names">>) {
        map.set(district.id, loc(district.names) || district.id);
      }
      setDistricts(map);
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function applyRole(user: UserRow) {
    const nextRole = drafts[user.id] ?? user.role;
    if (nextRole === user.role) return;
    setBusyId(user.id);
    setError(null);
    setNotice(null);
    const { error: rpcError } = await supabase.rpc("admin_set_user_role", {
      p_user_id: user.id,
      p_role: nextRole,
    });
    if (rpcError) {
      setError(errorMessage(rpcError));
    } else {
      setRows((current) => current.map((row) => (row.id === user.id ? { ...row, role: nextRole } : row)));
      setDrafts((current) => {
        const next = { ...current };
        delete next[user.id];
        return next;
      });
      setNotice(
        `Роль пользователя ${user.display_name || user.username || user.id} изменена на «${nextRole}».`,
      );
    }
    setBusyId(null);
  }

  const filtered = rows.filter((row) => {
    const needle = query.trim().toLowerCase();
    if (!needle) return true;
    return (
      (row.username ?? "").toLowerCase().includes(needle) ||
      (row.display_name ?? "").toLowerCase().includes(needle) ||
      row.role.includes(needle) ||
      row.id.toLowerCase().includes(needle)
    );
  });

  return (
    <section className="panel">
      <div className="panel-head">
        <div>
          <h2>Пользователи</h2>
          <p className="muted">Показаны последние 200 профилей · всего загружено: {rows.length}</p>
        </div>
        <div className="head-actions">
          <input
            type="search"
            className="search"
            placeholder="Поиск по имени, нику или id"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />
          <button type="button" className="btn btn-secondary" onClick={() => void load()} disabled={loading}>
            Обновить
          </button>
        </div>
      </div>

      {error ? <Banner tone="error" onDismiss={() => setError(null)}>{error}</Banner> : null}
      {notice ? <Banner tone="ok" onDismiss={() => setNotice(null)}>{notice}</Banner> : null}

      {loading && rows.length === 0 ? (
        <p className="muted">Загружаем пользователей…</p>
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Пользователь</th>
                <th>Махалля</th>
                <th>Роль</th>
                <th>Профиль</th>
                <th>Регистрация</th>
                <th>Изменить роль</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((row) => {
                const draft = drafts[row.id] ?? row.role;
                return (
                  <tr key={row.id}>
                    <td>
                      <div className="row-title">{row.display_name || "—"}</div>
                      <div className="row-sub">
                        @{row.username || "—"} · <span className="mono">{row.id.slice(0, 8)}</span>
                      </div>
                    </td>
                    <td>{row.district_id ? districts.get(row.district_id) ?? "—" : "—"}</td>
                    <td>
                      <Badge tone={row.role === "admin" ? "danger" : row.role === "moderator" ? "warn" : "neutral"}>
                        {row.role}
                      </Badge>
                    </td>
                    <td>
                      <Badge tone={row.is_profile_public ? "ok" : "neutral"}>
                        {row.is_profile_public ? "публичный" : "скрытый"}
                      </Badge>
                    </td>
                    <td className="small">{formatDateTime(row.created_at)}</td>
                    <td className="cell-actions">
                      <div className="row-actions">
                        <select
                          value={draft}
                          onChange={(event) => setDrafts({ ...drafts, [row.id]: event.target.value })}
                          aria-label="Роль пользователя"
                        >
                          <option value="user">user</option>
                          <option value="moderator">moderator</option>
                          <option value="admin">admin</option>
                        </select>
                        <button
                          type="button"
                          className="btn btn-primary btn-small"
                          disabled={busyId === row.id || draft === row.role}
                          onClick={() => void applyRole(row)}
                        >
                          {busyId === row.id ? "…" : "Сохранить"}
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}
              {filtered.length === 0 ? (
                <tr>
                  <td colSpan={6} className="muted">
                    Ничего не найдено.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
