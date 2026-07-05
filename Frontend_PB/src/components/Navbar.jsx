// src/components/Navbar.jsx
import React, { useRef, useEffect } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { useTheme } from '../contexts/ThemeContext';
import { Menu, X, LogOut, User, Moon, Sun, ChevronDown, Wallet } from 'lucide-react';

const NAV_LINKS = [
  { to: '/',             label: 'Dashboard' },
  { to: '/transactions', label: 'Transactions' },
  { to: '/reserved',     label: 'Reserved' },
  { to: '/investments',  label: 'Investments' },
];

const Navbar = ({ sidebarOpen, setSidebarOpen }) => {
  const { user, logout }        = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const navigate                = useNavigate();
  const location                = useLocation();
  const [dropdown, setDropdown] = React.useState(false);
  const dropRef                 = useRef(null);
  const name                    = user?.name || user?.email?.split('@')[0] || 'User';
  const initial                 = name.charAt(0).toUpperCase();

  useEffect(() => {
    const handler = (e) => { if (dropRef.current && !dropRef.current.contains(e.target)) setDropdown(false); };
    document.addEventListener('mousedown', handler);
    return () => document.removeEventListener('mousedown', handler);
  }, []);

  const handleLogout = () => { logout(); navigate('/login'); };

  return (
    <nav className="sticky top-0 z-40 border-b border-violet-100 bg-white/85 backdrop-blur-xl dark:border-violet-900/30 dark:bg-[#0E1320]/85">
      <div className="flex h-14 items-center justify-between px-4 md:px-6">

        <div className="flex items-center gap-3">
          <button
            onClick={() => setSidebarOpen(!sidebarOpen)}
            className="rounded-lg p-1.5 text-navy-600 transition hover:bg-violet-50 dark:text-lavender-100 dark:hover:bg-violet-950/30 md:hidden"
          >
            {sidebarOpen ? <X size={20} /> : <Menu size={20} />}
          </button>

          <Link to="/" className="flex items-center gap-2.5 select-none">
            <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-navy-700 shadow-ink">
              <Wallet size={16} className="text-white" />
            </div>
            <span className="hidden font-display text-lg font-bold tracking-tight text-navy-700 dark:text-lavender-100 sm:block">
              Paisa<span className="text-garnet-600 dark:text-peach-200">Buddy</span>
            </span>
          </Link>

          <div className="hidden items-center gap-0.5 md:flex ml-4">
            {NAV_LINKS.map(({ to, label }) => {
              const active = location.pathname === to;
              return (
                <Link
                  key={to}
                  to={to}
                  className={`relative rounded-lg px-3 py-1.5 text-sm font-medium transition-all duration-150 ${
                    active
                      ? 'text-garnet-600 dark:text-peach-200'
                      : 'text-umber-600 hover:text-navy-700 dark:text-violet-200/70 dark:hover:text-lavender-100'
                  }`}
                >
                  {label}
                  {active && <span className="absolute inset-x-2 -bottom-px h-0.5 rounded-full bg-garnet-500" />}
                </Link>
              );
            })}
          </div>
        </div>

        <div className="flex items-center gap-2" ref={dropRef}>
          <button
            onClick={toggleTheme}
            className="rounded-lg p-1.5 text-umber-600 transition hover:bg-violet-50 dark:text-violet-200/70 dark:hover:bg-violet-950/30"
          >
            {isDark ? <Sun size={17} /> : <Moon size={17} />}
          </button>

          <button
            onClick={() => setDropdown(v => !v)}
            className="flex items-center gap-2 rounded-xl border border-violet-100 bg-violet-50/60 px-2.5 py-1.5 transition hover:border-violet-200 hover:shadow-sm dark:border-violet-900/30 dark:bg-violet-950/20 dark:hover:border-violet-800"
          >
            <div className="flex h-6 w-6 items-center justify-center rounded-full bg-navy-700 text-xs font-bold text-white">
              {initial}
            </div>
            <span className="hidden text-sm font-medium text-navy-700 dark:text-lavender-100 sm:block max-w-[100px] truncate">
              {name}
            </span>
            <ChevronDown size={14} className={`text-umber-500 transition-transform duration-200 ${dropdown ? 'rotate-180' : ''}`} />
          </button>

          {dropdown && (
            <div className="absolute right-4 top-14 z-50 w-52 animate-fade-up rounded-2xl border border-violet-100 bg-white py-1.5 shadow-card-lg dark:border-violet-900/30 dark:bg-[#161229]">
              <div className="px-4 py-2.5 border-b border-violet-100 dark:border-violet-900/30">
                <p className="text-sm font-semibold text-navy-700 dark:text-lavender-100">{name}</p>
                <p className="mt-0.5 truncate text-xs text-umber-500">{user?.email}</p>
              </div>
              <Link
                to="/profile"
                className="flex items-center gap-2.5 px-4 py-2.5 text-sm text-navy-700 transition hover:bg-violet-50 dark:text-lavender-100 dark:hover:bg-violet-950/20"
                onClick={() => setDropdown(false)}
              >
                <User size={15} className="text-umber-500" /> Account Settings
              </Link>
              <button
                onClick={handleLogout}
                className="flex w-full items-center gap-2.5 px-4 py-2.5 text-sm text-garnet-600 transition hover:bg-blush-50 dark:text-garnet-500 dark:hover:bg-garnet-800/10"
              >
                <LogOut size={15} /> Sign Out
              </button>
            </div>
          )}
        </div>
      </div>
    </nav>
  );
};

export default Navbar;