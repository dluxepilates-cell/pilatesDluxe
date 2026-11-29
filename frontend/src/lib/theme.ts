// CHANGE: theme logic carried over from the demo - auto dark after 4:00 PM IST, manual toggle persisted
type Theme = "light" | "dark";

const STORAGE_KEY = "pd-theme";

function systemTheme(): Theme {
  return new Date().getHours() >= 16 ? "dark" : "light";
}

export function initialTheme(): Theme {
  const stored = localStorage.getItem(STORAGE_KEY) as Theme | null;
  return stored ?? systemTheme();
}

export function applyTheme(theme: Theme) {
  document.documentElement.classList.toggle("dark", theme === "dark");
}

export function saveTheme(theme: Theme) {
  localStorage.setItem(STORAGE_KEY, theme);
  applyTheme(theme);
}
