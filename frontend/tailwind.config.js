/** @type {import('tailwindcss').Config} */
export default {
  // CHANGE: darkMode 'class' powers the 4 PM auto-dark behaviour carried over from the demo
  darkMode: "class",
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        // CHANGE: studio brand palette kept from the original design (amber/stone boutique theme)
        brand: {
          50: "#fffbeb",
          100: "#fef3c7",
          500: "#f59e0b",
          600: "#d97706",
          700: "#b45309",
        },
      },
    },
  },
  plugins: [],
};
