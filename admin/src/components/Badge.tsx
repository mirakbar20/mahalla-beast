import type { ReactNode } from "react";

export function Badge({ children, tone = "neutral" }: { children: ReactNode; tone?: "neutral" | "ok" | "warn" | "danger" | "info" }) {
  return <span className={`badge badge-${tone}`}>{children}</span>;
}

export function Banner({
  tone = "info",
  children,
  onDismiss,
}: {
  tone?: "info" | "error" | "ok";
  children: ReactNode;
  onDismiss?: () => void;
}) {
  return (
    <div className={`banner banner-${tone}`}>
      <div className="banner-text">{children}</div>
      {onDismiss ? (
        <button type="button" className="banner-close" onClick={onDismiss} aria-label="Скрыть">
          ✕
        </button>
      ) : null}
    </div>
  );
}
