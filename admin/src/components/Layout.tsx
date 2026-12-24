import type { ReactNode } from "react";

export type AdminTab = "dashboard" | "moderation" | "content";

interface LayoutProps {
  tab: AdminTab;
  onTab: (tab: AdminTab) => void;
  email: string;
  onLogout: () => void;
  children: ReactNode;
}

const NAV: Array<{ id: AdminTab; label: string; hint: string; icon: ReactNode }> = [
  {
    id: "dashboard",
    label: "Обзор",
    hint: "Сводка и метрики",
    icon: (
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <rect x="3" y="3" width="7" height="7" rx="2" />
        <rect x="14" y="3" width="7" height="7" rx="2" />
        <rect x="3" y="14" width="7" height="7" rx="2" />
        <rect x="14" y="14" width="7" height="7" rx="2" />
      </svg>
    ),
  },
  {
    id: "moderation",
    label: "Модерация",
    hint: "Заявки и жалобы",
    icon: (
      <svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="2">
        <path d="M12 3l7 3v6c0 4.5-3 7.5-7 9-4-1.5-7-4.5-7-9V6l7-3z" strokeLinejoin="round" />
        <path d="M9 12l2 2 4-4" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    ),
  },
  {
    id: "content",
    label: "Контент",
    hint: "Задания, события, магазин",
    icon: (
      <svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="2">
        <path d="M12 3l9 5-9 5-9-5 9-5z" strokeLinejoin="round" />
        <path d="M3 13l9 5 9-5" strokeLinejoin="round" />
        <path d="M3 17l9 5 9-5" strokeLinejoin="round" />
      </svg>
    ),
  },
];

export function Layout({ tab, onTab, email, onLogout, children }: LayoutProps) {
  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <div className="brand-dot" />
          <div>
            <div className="brand-title">MAHALLA BEAST</div>
            <div className="brand-sub">ADMIN CONSOLE</div>
          </div>
        </div>
        <nav className="nav">
          {NAV.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`nav-item ${tab === item.id ? "active" : ""}`}
              onClick={() => onTab(item.id)}
            >
              <span className="nav-icon">{item.icon}</span>
              <span>
                <span className="nav-label">{item.label}</span>
                <span className="nav-hint">{item.hint}</span>
              </span>
            </button>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="user-email" title={email}>
            {email}
          </div>
          <button type="button" className="btn btn-ghost btn-block" onClick={onLogout}>
            Выйти
          </button>
        </div>
      </aside>
      <div className="main">
        <header className="topbar">
          <div className="topbar-title">{NAV.find((item) => item.id === tab)?.label ?? "Панель"}</div>
          <div className="topbar-user">{email}</div>
        </header>
        <main className="content">{children}</main>
      </div>
    </div>
  );
}
