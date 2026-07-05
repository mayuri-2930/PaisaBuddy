// src/components/Sidebar.jsx
import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard, Receipt, CalendarClock,
  TrendingUp, Settings, PlusCircle, Wallet,
} from 'lucide-react';

const NAV = [
  { path: '/',             icon: LayoutDashboard, label: 'Dashboard' },
  { path: '/transactions', icon: Receipt,          label: 'Transactions' },
  { path: '/reserved',     icon: CalendarClock,    label: 'Reserved' },
  { path: '/investments',  icon: TrendingUp,       label: 'Investments' },
  { path: '/profile',      icon: Settings,         label: 'Settings' },
];

const QUICK = [
  { path: '/transactions', icon: PlusCircle, label: 'Log expense' },
  { path: '/reserved',     icon: Wallet,     label: 'Add reserved' },
];

const Sidebar = ({ sidebarOpen }) => {
  if (!sidebarOpen) return null;

  return (
    <aside className="hidden w-56 shrink-0 border-r border-violet-100 bg-white/70 backdrop-blur-sm dark:border-violet-900/30 dark:bg-[#0E1320]/70 md:flex md:flex-col">
      <nav className="flex flex-col gap-0.5 p-3 pt-4">
        <p className="mb-1 px-3 text-[10px] font-bold uppercase tracking-widest text-umber-500 dark:text-violet-300/50">
          Navigation
        </p>
        {NAV.map(({ path, icon: Icon, label }) => (
          <NavLink
            key={path}
            to={path}
            end={path === '/'}
            className={({ isActive }) => `
              group relative flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-all duration-150
              ${isActive
                ? 'bg-blush-100 text-garnet-600 dark:bg-garnet-800/15 dark:text-peach-200'
                : 'text-navy-600 hover:bg-violet-50 hover:text-navy-700 dark:text-violet-200/70 dark:hover:bg-violet-950/20 dark:hover:text-lavender-100'
              }
            `}
          >
            {({ isActive }) => (
              <>
                {isActive && (
                  <span className="absolute left-0 top-1/2 h-5 w-1 -translate-y-1/2 rounded-r-full bg-garnet-500" />
                )}
                <Icon size={16} className={isActive ? 'text-garnet-600 dark:text-peach-200' : 'text-umber-500 group-hover:text-navy-600 dark:group-hover:text-violet-200'} />
                {label}
              </>
            )}
          </NavLink>
        ))}
      </nav>

      <div className="mt-auto border-t border-violet-100 p-3 dark:border-violet-900/30">
        <p className="mb-1 px-3 text-[10px] font-bold uppercase tracking-widest text-umber-500 dark:text-violet-300/50">
          Quick Add
        </p>
        {QUICK.map(({ path, icon: Icon, label }) => (
          <NavLink
            key={label}
            to={path}
            className="flex items-center gap-3 rounded-xl px-3 py-2 text-sm text-navy-600 transition hover:bg-peach-50 hover:text-umber-700 dark:text-violet-200/70 dark:hover:bg-peach-900/10 dark:hover:text-peach-200"
          >
            <Icon size={15} className="text-garnet-500" />
            {label}
          </NavLink>
        ))}
      </div>

      <div className="px-4 pb-4">
        <p className="text-[10px] text-violet-300 dark:text-violet-800">PaisaBuddy v1.0</p>
      </div>
    </aside>
  );
};

export default Sidebar;