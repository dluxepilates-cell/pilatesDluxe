import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import path from "node:path";

// CHANGE: Vite 6 + TypeScript with @ alias - the demo was plain JS with no build-time type checking
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "src"),
    },
  },
  server: {
    port: 5173,
  },
});
