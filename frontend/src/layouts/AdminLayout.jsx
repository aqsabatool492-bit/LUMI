import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Users,
  BookOpen,
  Bot,
  Ticket,
  FileText,
  LogOut,
  Menu,
  ArrowLeft,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';

const NAV = [
  { to: '/admin', label: 'Analytics', icon: BarChart3, end: true },
  { to: '/admin/users', label: 'Users', icon: Users },
  { to: '/admin/content', label: 'Content', icon: BookOpen },
  { to: '/admin/dialogflow', label: 'Dialogflow', icon: Bot },
  { to: '/admin/tickets', label: 'Ticket operations', icon: Ticket },
  { to: '/admin/reports', label: 'Reports', icon: FileText },
];

function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0].toUpperCase())
    .join('');
}

export default function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="lumi-app-shell">
      <aside className={`lumi-sidebar ${open ? 'is-open' : ''}`}>
        <div className="lumi-sidebar__brand">
          <span className="lumi-sidebar__brand-mark">L</span>
          <span>LUMI Admin</span>
        </div>
        <div className="lumi-sidebar__section">Administration</div>
        <nav className="lumi-nav">
          {NAV.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) => `lumi-nav__item ${isActive ? 'is-active' : ''}`}
              onClick={() => setOpen(false)}
            >
              <Icon size={17} />
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="lumi-sidebar__section">Workspace</div>
        <nav className="lumi-nav">
          <NavLink
            to="/app"
            className={({ isActive }) => `lumi-nav__item ${isActive ? 'is-active' : ''}`}
            onClick={() => setOpen(false)}
          >
            <ArrowLeft size={17} />
            Back to workspace
          </NavLink>
        </nav>
        <div className="lumi-sidebar__footer">
          <button className="lumi-btn lumi-btn--ghost lumi-btn--block" onClick={handleLogout}>
            <LogOut size={16} /> Sign out
          </button>
        </div>
      </aside>

      <div className="lumi-main">
        <header className="lumi-topbar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <button
              className="lumi-menu-toggle"
              aria-label="Toggle navigation"
              onClick={() => setOpen((v) => !v)}
            >
              <Menu size={18} />
            </button>
            <span className="lumi-topbar__title">LUMI — Administration</span>
          </div>
          <div className="lumi-topbar__user">
            <div className="lumi-avatar">{initials(user?.fullName)}</div>
            <div style={{ lineHeight: 1.2 }}>
              <div style={{ fontWeight: 600, fontSize: 13 }}>{user?.fullName}</div>
              <div className="lumi-muted" style={{ fontSize: 11.5 }}>
                Administrator
              </div>
            </div>
          </div>
        </header>
        <main className="lumi-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
