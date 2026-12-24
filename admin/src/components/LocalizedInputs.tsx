import type { LocalizedText } from "../lib/types";

interface LocalizedInputsProps {
  label: string;
  value: LocalizedText;
  onChange: (value: LocalizedText) => void;
  multiline?: boolean;
}

const languages: Array<{ key: "ru" | "uz" | "en"; label: string }> = [
  { key: "ru", label: "RU" },
  { key: "uz", label: "UZ" },
  { key: "en", label: "EN" },
];

export function LocalizedInputs({ label, value, onChange, multiline = false }: LocalizedInputsProps) {
  return (
    <div className="field">
      <label>{label}</label>
      <div className="localized-grid">
        {languages.map((language) => {
          const current = value[language.key] ?? "";
          return (
            <div className="localized-cell" key={language.key}>
              <span className="lang-tag">{language.label}</span>
              {multiline ? (
                <textarea
                  rows={2}
                  value={current}
                  onChange={(event) => onChange({ ...value, [language.key]: event.target.value })}
                />
              ) : (
                <input
                  type="text"
                  value={current}
                  onChange={(event) => onChange({ ...value, [language.key]: event.target.value })}
                />
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
