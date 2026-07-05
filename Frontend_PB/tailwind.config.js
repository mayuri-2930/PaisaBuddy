/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
        display: ['"Fraunces"', 'Georgia', 'serif'],
      },
      colors: {
        // Text / border ink colors — dark green, brown, red, blue. NO green-as-brand.
        forest: { 600:'#2F5240', 700:'#26442F', 800:'#1B3A2E', 900:'#102219' },
        umber:  { 500:'#8A5A33', 600:'#6E4527', 700:'#5C3A21', 800:'#432A18' },
        garnet: { 500:'#A23B45', 600:'#8A2E3A', 700:'#7A2330', 800:'#5C1A24' },
        navy:   { 500:'#3A4F82', 600:'#293A66', 700:'#1B2A4A', 800:'#131F38' },
        // Pastel container backgrounds
        lavender: { 50:'#F5F2FC', 100:'#ECE6FA', 200:'#DCD2F4' },
        blush:    { 50:'#FCF0F4', 100:'#FAE3EC', 200:'#F4C9DA' },
        peach:    { 50:'#FDF1E7', 100:'#FBE4CF', 200:'#F6CCA0' },
        skyhue:   { 50:'#EFF6FC', 100:'#DEECF9', 200:'#BBD9F1' },
        violet:   { 50:'#F6F1FB', 100:'#ECE2F6', 200:'#D8C4EE' },
      },
      boxShadow: {
        card:     '0 1px 3px rgba(27,42,74,0.06), 0 1px 2px rgba(27,42,74,0.04)',
        'card-md':'0 8px 24px -8px rgba(27,42,74,0.15)',
        'card-lg':'0 16px 40px -12px rgba(27,42,74,0.20)',
        ink:      '0 6px 18px -6px rgba(27,42,74,0.35)',
      },
      animation: {
        'fade-up':  'fadeUp 0.35s ease both',
        'fade-in':  'fadeIn 0.25s ease both',
      },
      keyframes: {
        fadeUp: { from:{opacity:0,transform:'translateY(8px)'}, to:{opacity:1,transform:'none'} },
        fadeIn: { from:{opacity:0}, to:{opacity:1} },
      },
    },
  },
  plugins: [],
};