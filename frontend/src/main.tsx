import React from "react";
import ReactDOM from "react-dom/client";
import App from "./App";
import "./index.css";

// CHANGE: TypeScript entry point - same createRoot bootstrap as the demo, now with the full provider tree in App
ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
