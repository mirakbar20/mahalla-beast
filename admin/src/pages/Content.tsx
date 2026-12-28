import { useState } from "react";
import { AchievementsPanel } from "./content/AchievementsPanel";
import { CatalogPanel } from "./content/CatalogPanel";
import { DistrictsPanel } from "./content/DistrictsPanel";
import { EventsPanel } from "./content/EventsPanel";
import { SpeciesPanel } from "./content/SpeciesPanel";
import { TasksPanel } from "./content/TasksPanel";
import { UsersPanel } from "./content/UsersPanel";

type ContentTab = "tasks" | "achievements" | "events" | "catalog" | "districts" | "species" | "users";

const TABS: Array<{ id: ContentTab; label: string }> = [
  { id: "tasks", label: "Задания" },
  { id: "achievements", label: "Достижения" },
  { id: "events", label: "События" },
  { id: "catalog", label: "Магазин" },
  { id: "districts", label: "Махалли" },
  { id: "species", label: "Виды зверей" },
  { id: "users", label: "Пользователи" },
];

export function Content() {
  const [tab, setTab] = useState<ContentTab>("tasks");

  return (
    <div className="stack-lg">
      <div className="page-head">
        <div>
          <div className="eyebrow">Контент</div>
          <h1>Управление игровыми данными</h1>
          <p className="muted">Изменения применяются сразу после сохранения и попадают в audit_logs.</p>
        </div>
      </div>

      <div className="subtabs" role="tablist">
        {TABS.map((item) => (
          <button
            key={item.id}
            type="button"
            role="tab"
            aria-selected={tab === item.id}
            className={`subtab ${tab === item.id ? "active" : ""}`}
            onClick={() => setTab(item.id)}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === "tasks" ? <TasksPanel /> : null}
      {tab === "achievements" ? <AchievementsPanel /> : null}
      {tab === "events" ? <EventsPanel /> : null}
      {tab === "catalog" ? <CatalogPanel /> : null}
      {tab === "districts" ? <DistrictsPanel /> : null}
      {tab === "species" ? <SpeciesPanel /> : null}
      {tab === "users" ? <UsersPanel /> : null}
    </div>
  );
}
