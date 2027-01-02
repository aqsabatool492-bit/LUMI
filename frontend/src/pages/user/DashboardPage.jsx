import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  MessageSquare,
  LifeBuoy,
  Ticket,
  History,
  MessageCircleHeart,
  UserRound,
  Bell,
  CheckCheck,
} from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Badge from '../../components/ui/Badge';
import Alert from '../../components/ui/Alert';
import Spinner from '../../components/ui/Spinner';
import Button from '../../components/ui/Button';
import { healthApi } from '../../services/authApi';
import { conversationApi } from '../../services/conversationApi';
import { ticketApi } from '../../services/ticketApi';
import { feedbackApi } from '../../services/feedbackApi';
import { notificationApi } from '../../services/adminApi';
import { useAuth } from '../../contexts/AuthContext';
import { formatDateTime } from '../../utils/format';

const MODULES = [
  { to: '/app/assistant', title: 'Assistant', icon: MessageSquare, text: 'Chat with the LUMI assistant.' },
  { to: '/app/services', title: 'Services', icon: LifeBuoy, text: 'Browse the service catalogue.' },
  { to: '/app/tickets', title: 'Tickets', icon: Ticket, text: 'Raise and track support tickets.' },
  { to: '/app/history', title: 'History', icon: History, text: 'Review your past conversations.' },
  { to: '/app/feedback', title: 'Feedback', icon: MessageCircleHeart, text: 'Share feedback with the team.' },
  { to: '/app/profile', title: 'Profile', icon: UserRound, text: 'Manage your account details.' },
];

export default function DashboardPage() {
  const { user } = useAuth();
  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [counts, setCounts] = useState({ conversations: null, tickets: null, feedback: null });
  const [notifications, setNotifications] = useState([]);
  const [unread, setUnread] = useState(0);
  const [notifError, setNotifError] = useState('');

  async function loadNotifications() {
    try {
      const [list, count] = await Promise.all([
        notificationApi.list({ page: 0, size: 5 }),
        notificationApi.unreadCount(),
      ]);
      setNotifications(list?.content || []);
      setUnread(count?.count ?? 0);
      setNotifError('');
    } catch (err) {
      setNotifError(err.message || 'Unable to load notifications.');
    }
  }

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const data = await healthApi.get();
        if (!cancelled) setHealth(data);
      } catch (err) {
        if (!cancelled) setError(err.message || 'Unable to reach the LUMI server.');
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => { loadNotifications(); }, []);

  async function markAllRead() {
    try {
      await notificationApi.markAllRead();
      await loadNotifications();
    } catch (err) {
      setNotifError(err.message || 'Unable to update notifications.');
    }
  }

  // Real per-user totals from the existing list endpoints (size=1 → totalElements).
  useEffect(() => {
    let cancelled = false;
    (async () => {
      const results = await Promise.allSettled([
        conversationApi.list({ page: 0, size: 1 }),
        ticketApi.list({ page: 0, size: 1 }),
        feedbackApi.list({ page: 0, size: 1 }),
      ]);
      if (cancelled) return;
      setCounts({
        conversations: results[0].status === 'fulfilled' ? results[0].value?.totalElements ?? 0 : null,
        tickets: results[1].status === 'fulfilled' ? results[1].value?.totalElements ?? 0 : null,
        feedback: results[2].status === 'fulfilled' ? results[2].value?.totalElements ?? 0 : null,
      });
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const statCards = [
    { label: 'Conversations', value: counts.conversations, to: '/app/history' },
    { label: 'Tickets', value: counts.tickets, to: '/app/tickets' },
    { label: 'Feedback submitted', value: counts.feedback, to: '/app/feedback' },
  ];

  return (
    <>
      <PageHeader
        title={`Welcome back, ${user?.fullName?.split(' ')[0] || 'there'}`}
        subtitle="Your LUMI workspace — the assistant, services, tickets and feedback in one place."
      />

      <Card style={{ marginBottom: 18 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 10 }}>
          <Activity size={17} color="var(--lumi-indigo)" />
          <h3>System status</h3>
        </div>
        {loading && (
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Spinner /> <span className="lumi-muted">Checking the LUMI server…</span>
          </div>
        )}
        {error && <Alert variant="error">{error}</Alert>}
        {health && (
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }}>
            <Badge tone="success">Backend {health.status}</Badge>
            <Badge tone={health.dialogflowConfigured ? 'indigo' : 'warning'}>
              Dialogflow {health.dialogflowConfigured ? 'configured' : 'not configured'}
            </Badge>
            <span className="lumi-muted" style={{ fontSize: 12.5 }}>
              {health.application}
            </span>
          </div>
        )}
      </Card>

      <div className="lumi-grid lumi-grid--3" style={{ marginBottom: 18 }}>
        {statCards.map((s) => (
          <Link key={s.label} to={s.to} style={{ textDecoration: 'none', color: 'inherit' }}>
            <Card hover>
              <div className="lumi-muted" style={{ fontSize: 12.5 }}>
                {s.label}
              </div>
              <div style={{ fontSize: 28, fontWeight: 700, marginTop: 4 }}>
                {s.value === null ? '—' : s.value}
              </div>
            </Card>
          </Link>
        ))}
      </div>

      <div className="lumi-grid lumi-grid--3">
        {MODULES.map(({ to, title, icon: Icon, text }) => (
          <Link key={to} to={to} style={{ textDecoration: 'none', color: 'inherit' }}>
            <Card hover style={{ height: '100%' }}>
              <div
                style={{
                  width: 40,
                  height: 40,
                  borderRadius: 12,
                  background: 'var(--lumi-gradient-soft)',
                  color: 'var(--lumi-indigo-600)',
                  display: 'grid',
                  placeItems: 'center',
                  marginBottom: 12,
                }}
              >
                <Icon size={20} />
              </div>
              <h3>{title}</h3>
              <p className="lumi-muted" style={{ fontSize: 13, marginTop: 4 }}>
                {text}
              </p>
            </Card>
          </Link>
        ))}
      </div>

      <Card style={{ marginTop: 18 }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10, marginBottom: 10 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Bell size={17} color="var(--lumi-indigo)" />
            <h3>Notifications</h3>
            {unread > 0 && <Badge tone="indigo">{unread} unread</Badge>}
          </div>
          {unread > 0 && (
            <Button size="sm" variant="secondary" onClick={markAllRead}>
              <CheckCheck size={14} /> Mark all read
            </Button>
          )}
        </div>
        {notifError && <Alert variant="error">{notifError}</Alert>}
        {!notifError && notifications.length === 0 && (
          <p className="lumi-muted" style={{ fontSize: 13 }}>You have no notifications yet.</p>
        )}
        {notifications.map((n) => (
          <div key={n.notificationId} className="lumi-history-item">
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 10 }}>
              <strong style={{ fontSize: 13.5 }}>{n.title}</strong>
              <span className="lumi-muted" style={{ fontSize: 12 }}>{formatDateTime(n.createdAt)}</span>
            </div>
            <p className="lumi-muted" style={{ fontSize: 13, marginTop: 4 }}>{n.message}</p>
            {!n.read && <Badge tone="indigo">New</Badge>}
          </div>
        ))}
      </Card>
    </>
  );
}