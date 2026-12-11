/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./app/**/*.{js,ts,jsx,tsx,mdx}",
    "./components/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        darkNavy: '#0B132B',
        surfaceNavy: '#1C2541',
        cardNavy: '#24305E',
        primaryGold: '#D4AF37',
        goldLight: '#F3E5AB',
      },
    },
  },
  plugins: [],
}
