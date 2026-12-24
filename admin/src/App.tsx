import { useCallback, useEffect, useState } from "react";
import { Layout, type AdminTab } from "./components/Layout";
import { Banner } from "./components/Badge";
import { errorMessage } from "./lib/format";
import { isSupabaseConfigured, supabase } from "./lib/supabase";
import { Content } from "./pages/Content";
import { Dashboard } from "./pages/Dashboard";
import { Login } from "./pages/Login";
import { Moderation } from "./pages/Moderation";
import type { Session } from "@supabase/supabase-js";

export function App() {
  const [session, setSession] = useState<Session | null>(null);
  const [loading, setLoading] = useState(true);
  const [isAdmin, setIsAdmin] = useState<boolean | null>(null);
  const [accessError, setAccessError] = useState<string | null>(null);
  const [tab, setTab] = useState<AdminTab>("dashboard");

  useEffect(() => {
    supabase.auth.getSession().then(({ data }) => {
      setSession(data.session);
      setLoading(false);
    });
    const { data: subscription } = supabase.auth.onAuthStateChange((_event, nextSession) => {
      setSession(nextSession);
      setIsAdmin(null);
      setAccessError(null);
    });
    return () => subscription.subscription.unsubscribe();
  }, []);

  useEffect(() => {
    if (!session) {
      setIsAdmin(null);
      return;
    }
    let cancelled = false;
    setIsAdmin(null);
    setAccessError(null);
    supabase.rpc("get_my_context").then(({ data, error }) => {
      if (cancelled) return;
      if (error) {
        setAccessError(errorMessage(error));
        setIsAdmin(false);
        return;
      }
      setIsAdmin(Boolean((data as { is_admin?: boolean } | null)?.is_admin));
    });
    return () => {
      cancelled = true;
    };
  }, [session]);

  const logout = useCallback(() => {
    void supabase.auth.signOut();
  }, []);

  if (!isSupabaseConfigured) {
    return (
      <div className="login-page">
        <div className="login-card">
          <div className="brand-row">
            <div className="brand-dot" />
            <div className="brand-title">MAHALLA BEAST</div>
            <span className="brand-chip">ADMIN</span>
          </div>
          <h1>Нужна настройка окружения</h1>
          <Banner tone="error">
            Не заданы <code>VITE_SUPABASE_URL</code> и <code>VITE_SUPABASE_ANON_KEY</code>. Скопируйте{" "}
            <code>.env.example</code> в <code>admin/.env</code>, заполните значения и перезапустите dev-сервер или сборку.
          </Banner>
        </div>
      </div>
    );
  }

  if (loading) {
    return <div className="center-screen">Загружаем сессию…</div>;
  }

  if (!session) {
    return <Login />;
  }

  if (isAdmin === null) {
    return <div className="center-screen">Проверяем права администратора…</div>;
  }

  if (!isAdmin) {
    return (
      <div className="login-page">
        <div className="login-card">
          <div className="brand-row">
            <div className="brand-dot" />
            <div className="brand-title">MAHALLA BEAST</div>
            <span className="brand-chip">ADMIN</span>
          </div>
          <h1>Доступ запрещён</h1>
          <p className="muted">
            Аккаунт <strong>{session.user.email}</strong> вошёл, но у него нет роли <code>admin</code>.
          </p>
          {accessError ? <Banner tone="error">{accessError}</Banner> : null}
          <div className="hint-box">
            <strong>Выдать роль</strong>
            <code>
              update public.profiles set role = 'admin' where id = '{session.user.id}';
            </code>
          </div>
          <button type="button" className="btn btn-secondary btn-block" onClick={logout}>
            Выйти
          </button>
        </div>
      </div>
    );
  }

  return (
    <Layout tab={tab} onTab={setTab} email={session.user.email ?? ""} onLogout={logout}>
      {tab === "dashboard" ? <Dashboard onOpenModeration={() => setTab("moderation")} /> : null}
      {tab === "moderation" ? <Moderation /> : null}
      {tab === "content" ? <Content /> : null}
    </Layout>
  );
}
