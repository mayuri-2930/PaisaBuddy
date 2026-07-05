// src/components/Footer.jsx
import React from 'react';
import { Wallet } from 'lucide-react';

const Footer = () => (
  <footer className="border-t border-violet-100 bg-white/70 px-6 py-3 dark:border-violet-900/30 dark:bg-[#0E1320]/70">
    <div className="flex flex-wrap items-center justify-between gap-3 text-xs text-umber-500 dark:text-violet-300/50">
      <div className="flex items-center gap-2">
        <Wallet size={12} className="text-garnet-500" />
        <span className="font-medium text-navy-600 dark:text-violet-200/70">PaisaBuddy</span>
        <span>·</span>
        <span>© 2026 · v1.0</span>
      </div>
      <div className="flex gap-4">
        {['Privacy', 'Terms', 'Support'].map(l => (
          <a key={l} href="#" className="transition hover:text-garnet-600 dark:hover:text-peach-200">{l}</a>
        ))}
      </div>
    </div>
  </footer>
);

export default Footer;