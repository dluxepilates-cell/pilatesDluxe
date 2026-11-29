/// <reference types="vite/client" />

// CHANGE: typed import.meta.env so VITE_API_BASE_URL is checked at compile time
interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
