/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./app/**/*.{ts,tsx}", "./components/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        "konexao-bg": "#0A0A0A",
        "konexao-surface": "#1A1A2E",
        "konexao-primary": "#6366F1",
        "konexao-accent": "#10B981",
      },
    },
  },
  plugins: [],
};
