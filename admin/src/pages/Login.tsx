import { useState, type FormEvent } from "react";
import { isSupabaseConfigured, supabase } from "../lib/supabase";
import { errorMessage } from "../lib/format";

export function Login() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!isSupabaseConfigured) return;
    setBusy(true);
    setError(null);
    const { error: signInError } = await supabase.auth.signInWithPassword({
      email: email.trim(),
      password,
    });
    if (signInError) setError(errorMessage(signInError));
    setBusy(false);
  }

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="brand-row">
          <div className="brand-dot" />
          <div className="brand-title">MAHALLA BEAST</div>
          <span className="brand-chip">ADMIN</span>
        </div>
        <h1>Вход в панель управления</h1>
        <p className="muted">Доступ открыт только пользователям с ролью администратора.</p>

        {!isSupabaseConfigured ? (
          <div className="banner banner-error">
            Не заданы <code>VITE_SUPABASE_URL</code> и <code>VITE_SUPABASE_ANON_KEY</code>. Скопируйте{" "}
            <code>.env.example</code> в <code>.env</code>, заполните значения и перезапустите сборку.
          </div>
        ) : null}

        <form className="stack" onSubmit={submit}>
          <div className="field">
            <label htmlFor="login-email">Email</label>
            <input
              id="login-email"
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              autoComplete="email"
              required
            />
          </div>
          <div className="field">
            <label htmlFor="login-password">Пароль</label>
            <input
              id="login-password"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="current-password"
              required
            />
          </div>
          {error ? <div className="banner banner-error">{error}</div> : null}
          <button type="submit" className="btn btn-primary btn-block" disabled={busy || !isSupabaseConfigured}>
            {busy ? "Входим…" : "Войти"}
          </button>
        </form>

        <div className="hint-box">
          <strong>Как выдать роль администратора</strong>
          <p>
            Создайте пользователя в Supabase → Authentication → Users, затем выполните в SQL Editor:
          </p>
          <code>update public.profiles set role = 'admin' where id = '&lt;user-uuid&gt;';</code>
        </div>
      </div>
    </div>
  );
}
