/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./app/**/*.{ts,tsx}",
    "./components/**/*.{ts,tsx}",
    "./contexts/**/*.{ts,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        "konexao-bg": "#0A0A0A",
        "konexao-surface": "#12121F",
        "konexao-primary": "#6366F1",
        "konexao-accent": "#10B981",
      },
    },
  },
  plugins: [],
};
