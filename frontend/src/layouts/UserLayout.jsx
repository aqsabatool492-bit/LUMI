import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  MessageSquare,
  LifeBuoy,
  Ticket,
  History,
  MessageCircleHeart,
  LogOut,
  Menu,
  ShieldCheck,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';

const NAV = [
  { to: '/app', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/app/assistant', label: 'Assistant', icon: MessageSquare },
  { to: '/app/services', label: 'Services', icon: LifeBuoy },
  { to: '/app/tickets', label: 'Tickets', icon: Ticket },
  { to: '/app/history', label: 'History', icon: History },
  { to: '/app/feedback', label: 'Feedback', icon: MessageCircleHeart },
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

export default function UserLayout() {
  const { user, logout, isAdmin } = useAuth();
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
          <span>LUMI</span>
        </div>
        <div className="lumi-sidebar__section">Workspace</div>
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
        {isAdmin && (
          <>
            <div className="lumi-sidebar__section">Administration</div>
            <nav className="lumi-nav">
              <NavLink
                to="/admin"
                className={({ isActive }) => `lumi-nav__item ${isActive ? 'is-active' : ''}`}
                onClick={() => setOpen(false)}
              >
                <ShieldCheck size={17} />
                Admin console
              </NavLink>
            </nav>
          </>
        )}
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
            <span className="lumi-topbar__title">LUMI — Your Intelligent Multi-Service Assistant</span>
          </div>
          <div className="lumi-topbar__user">
            <div className="lumi-avatar">{initials(user?.fullName)}</div>
            <div style={{ lineHeight: 1.2 }}>
              <div style={{ fontWeight: 600, fontSize: 13 }}>{user?.fullName}</div>
              <div className="lumi-muted" style={{ fontSize: 11.5 }}>
                {user?.email}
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
