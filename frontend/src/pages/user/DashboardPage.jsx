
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
  Sparkles,
  ArrowUpRight,
  Stars,
  Heart,
  Bot,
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
  { to: '/app/assistant', title: 'Assistant', icon: MessageSquare, text: 'Chat with your intelligent LUMI companion.', color: 'lavender', tag: 'AI CHAT' },
  { to: '/app/services', title: 'Services', icon: LifeBuoy, text: 'Explore all the services available to you.', color: 'pink', tag: 'EXPLORE' },
  { to: '/app/tickets', title: 'Tickets', icon: Ticket, text: 'Raise and track your support requests.', color: 'peach', tag: 'SUPPORT' },
  { to: '/app/history', title: 'History', icon: History, text: 'Revisit your previous conversations.', color: 'blue', tag: 'YOUR ACTIVITY' },
  { to: '/app/feedback', title: 'Feedback', icon: MessageCircleHeart, text: 'Your thoughts help LUMI improve.', color: 'rose', tag: 'YOUR VOICE' },
  { to: '/app/profile', title: 'Profile', icon: UserRound, text: 'Manage your personal account details.', color: 'violet', tag: 'YOUR SPACE' },
];

const STATS = [
  { key: 'conversations', label: 'Conversations', icon: MessageSquare, to: '/app/history', color: 'lavender' },
  { key: 'tickets', label: 'Support tickets', icon: Ticket, to: '/app/tickets', color: 'pink' },
  { key: 'feedback', label: 'Feedback shared', icon: Heart, to: '/app/feedback', color: 'peach' },
];

export default function DashboardPage() {
  const { user } = useAuth();

  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [counts, setCounts] = useState({
    conversations: null,
    tickets: null,
    feedback: null,
  });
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
        if (!cancelled) {
          setError(err.message || 'Unable to reach the LUMI server.');
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    loadNotifications();
  }, []);

  async function markAllRead() {
    try {
      await notificationApi.markAllRead();
      await loadNotifications();
    } catch (err) {
      setNotifError(err.message || 'Unable to update notifications.');
    }
  }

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
        conversations: results[0].status === 'fulfilled'
          ? results[0].value?.totalElements ?? 0 : null,
        tickets: results[1].status === 'fulfilled'
          ? results[1].value?.totalElements ?? 0 : null,
        feedback: results[2].status === 'fulfilled'
          ? results[2].value?.totalElements ?? 0 : null,
      });
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  const firstName = user?.fullName?.split(' ')[0] || 'there';

  return (
    <div className="lumi-dash">

      <style>{`
        .lumi-dash {
          --dash-purple: #9872d9;
          --dash-plum: #49345f;
          --dash-pink: #e3a3c5;
          --dash-text: #382d43;
          color: var(--dash-text);
          animation: dash-enter .7s ease both;
        }

        @keyframes dash-enter {
          from { opacity: 0; transform: translateY(10px); }
          to { opacity: 1; transform: translateY(0); }
        }

        @keyframes dash-float {
          0%, 100% { transform: translateY(0); }
          50% { transform: translateY(-11px); }
        }

        @keyframes dash-orbit {
          from { transform: rotate(0deg); }
          to { transform: rotate(360deg); }
        }

        @keyframes dash-pulse {
          0%, 100% { box-shadow: 0 0 18px #c9a7f077, 0 0 40px #dba8d955; }
          50% { box-shadow: 0 0 30px #c9a7f0bb, 0 0 65px #dba8d988; }
        }

        @keyframes dash-twinkle {
          0%, 100% { opacity: .3; transform: scale(.7); }
          50% { opacity: 1; transform: scale(1.25); }
        }

        .dash-hero {
          position: relative;
          overflow: hidden;
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 24px;
          min-height: 235px;
          padding: 32px 38px;
          margin-bottom: 23px;
          border: 1px solid #eadcf5;
          border-radius: 25px;
          background:
            radial-gradient(circle at 80% 20%, #ffffffb5 0, transparent 28%),
            linear-gradient(115deg, #f0e7ff 0%, #fbeaf4 52%, #fff0ed 100%);
          box-shadow: 0 12px 35px #8863a410;
        }

        .dash-hero::before, .dash-hero::after {
          content: '';
          position: absolute;
          border: 1px solid #ffffff99;
          border-radius: 50%;
          pointer-events: none;
        }

        .dash-hero::before {
          width: 270px;
          height: 270px;
          right: 12%;
          top: -155px;
        }

        .dash-hero::after {
          width: 190px;
          height: 190px;
          right: 23%;
          bottom: -145px;
        }

        .dash-hero-content {
          position: relative;
          z-index: 2;
          max-width: 570px;
        }

        .dash-eyebrow {
          display: inline-flex;
          align-items: center;
          gap: 7px;
          padding: 7px 12px;
          border: 1px solid #ffffffc9;
          border-radius: 30px;
          background: #ffffffa0;
          color: #7956a5;
          font-size: 10px;
          font-weight: 800;
          letter-spacing: 1.3px;
          margin-bottom: 15px;
        }

        .dash-hero h2 {
          color: #392b4a;
          font-size: clamp(25px, 3vw, 34px);
          line-height: 1.2;
          letter-spacing: -.9px;
          margin: 0 0 11px;
        }

        .dash-hero h2 span {
          background: linear-gradient(90deg, #8b65c9, #d17eac);
          -webkit-background-clip: text;
          background-clip: text;
          color: transparent;
        }

        .dash-hero p {
          color: #75677f;
          font-size: 14px;
          line-height: 1.7;
          max-width: 480px;
          margin: 0 0 20px;
        }

        .dash-hero-link {
          display: inline-flex;
          align-items: center;
          gap: 9px;
          padding: 11px 17px;
          border-radius: 12px;
          background: linear-gradient(110deg, #9270d1, #bd8bc9);
          color: white;
          text-decoration: none;
          font-size: 13px;
          font-weight: 700;
          box-shadow: 0 7px 17px #9a75ce45;
          transition: transform .25s, box-shadow .25s;
        }

        .dash-hero-link:hover {
          transform: translateY(-3px);
          box-shadow: 0 11px 23px #9a75ce66;
        }

        .dash-mascot-area {
          position: relative;
          z-index: 1;
          display: grid;
          place-items: center;
          width: 205px;
          min-width: 205px;
          height: 190px;
          margin-right: 35px;
          animation: dash-float 4.5s ease-in-out infinite;
        }

        .dash-orbit {
          position: absolute;
          width: 175px;
          height: 175px;
          border: 1px dashed #a985d988;
          border-radius: 50%;
          animation: dash-orbit 24s linear infinite;
        }

        .dash-orbit::before, .dash-orbit::after {
          content: '';
          position: absolute;
          width: 10px;
          height: 10px;
          border-radius: 50%;
          background: #d89ec8;
          box-shadow: 0 0 12px #d89ec8;
        }

        .dash-orbit::before { top: 15px; left: 30px; }
        .dash-orbit::after { bottom: 18px; right: 25px; background: #9a7bd5; }

        .dash-orb {
          position: relative;
          display: grid;
          place-items: center;
          width: 112px;
          height: 112px;
          border-radius: 38px;
          background: linear-gradient(145deg, #fff 5%, #f0e3ff 50%, #e9c8e8 100%);
          border: 2px solid #ffffff;
          animation: dash-pulse 3s ease-in-out infinite;
          transform: rotate(-8deg);
        }

        .dash-orb-inner {
          display: grid;
          place-items: center;
          width: 75px;
          height: 75px;
          border-radius: 27px;
          background: linear-gradient(145deg, #b997e8, #8065be);
          color: white;
          box-shadow: inset 0 3px 10px #ffffff50;
          transform: rotate(8deg);
        }

        .dash-orb-inner svg {
          filter: drop-shadow(0 2px 5px #4b347d88);
        }

        .dash-spark {
          position: absolute;
          color: #a37bd3;
          animation: dash-twinkle 2.3s ease-in-out infinite;
        }

        .dash-spark.one { top: 8px; right: 23px; }
        .dash-spark.two { bottom: 22px; left: 2px; animation-delay: .7s; }
        .dash-spark.three { top: 47%; right: -10px; animation-delay: 1.2s; }

        .dash-mascot-caption {
          position: absolute;
          bottom: -2px;
          padding: 6px 12px;
          border-radius: 20px;
          border: 1px solid #fff;
          background: #ffffffd9;
          color: #76549e;
          font-size: 10px;
          font-weight: 800;
          letter-spacing: 1.1px;
          box-shadow: 0 4px 15px #74569b15;
        }

        .dash-section-heading {
          display: flex;
          align-items: center;
          gap: 9px;
          margin: 24px 0 13px;
          color: #49345f;
          font-size: 16px;
          font-weight: 750;
        }

        .dash-stat-card {
          position: relative;
          overflow: hidden;
          display: flex;
          align-items: center;
          gap: 15px;
          padding: 19px;
          border: 1px solid #eee3f4;
          border-radius: 19px;
          background: #ffffffd9;
          box-shadow: 0 6px 20px #73548b0b;
          transition: transform .25s, box-shadow .25s;
        }

        .dash-stat-card:hover {
          transform: translateY(-5px);
          box-shadow: 0 13px 27px #8e6ba51b;
        }

        .dash-stat-icon {
          display: grid;
          place-items: center;
          width: 47px;
          height: 47px;
          min-width: 47px;
          border-radius: 15px;
        }

        .dash-stat-icon.lavender, .dash-module-icon.lavender { background: #eee5ff; color: #8564c1; }
        .dash-stat-icon.pink, .dash-module-icon.pink { background: #fce5f0; color: #c06c9b; }
        .dash-stat-icon.peach, .dash-module-icon.peach { background: #ffebe4; color: #d58a76; }

        .dash-stat-label {
          color: #81748b;
          font-size: 12px;
          font-weight: 600;
        }

        .dash-stat-value {
          color: #49345f;
          font-size: 27px;
          font-weight: 800;
          line-height: 1.3;
          margin-top: 2px;
        }

        .dash-module-card {
          height: 100%;
          min-height: 155px;
          padding: 20px;
          border: 1px solid #eee4f4;
          border-radius: 19px;
          background: #ffffffdc;
          transition: transform .25s, box-shadow .25s, border-color .25s;
        }

        .dash-module-card:hover {
          transform: translateY(-5px);
          border-color: #d9c5ed;
          box-shadow: 0 13px 28px #8966a51c;
        }

        .dash-module-top {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 8px;
        }

        .dash-module-icon {
          display: grid;
          place-items: center;
          width: 43px;
          height: 43px;
          border-radius: 14px;
        }

        .dash-module-tag {
          color: #aa93b8;
          font-size: 9px;
          font-weight: 800;
          letter-spacing: 1px;
        }

        .dash-module-card h3 {
          margin: 15px 0 5px;
          color: #453451;
          font-size: 15px;
        }

        .dash-module-card p {
          margin: 0;
          color: #877c8e;
          font-size: 12px;
          line-height: 1.6;
        }

        .dash-notification {
          padding: 14px 2px;
          border-bottom: 1px solid #f0e9f4;
        }

        .dash-notification:last-child { border-bottom: 0; }

        .dash-notification-dot {
          width: 8px;
          height: 8px;
          min-width: 8px;
          border-radius: 50%;
          background: #bd91df;
          margin-top: 6px;
          box-shadow: 0 0 8px #bd91df88;
        }

        @media (max-width: 650px) {
          .dash-hero { padding: 24px 21px; }
          .dash-mascot-area { width: 115px; min-width: 115px; margin-right: 0; transform: scale(.75); }
          .dash-orbit { width: 135px; height: 135px; }
          .dash-hero h2 { font-size: 25px; }
        }

        @media (max-width: 450px) {
          .dash-mascot-area { display: none; }
          .dash-hero { min-height: 0; }
        }

        @media (prefers-reduced-motion: reduce) {
          .lumi-dash *, .lumi-dash *::before, .lumi-dash *::after {
            animation-duration: .01ms !important;
            animation-iteration-count: 1 !important;
            transition-duration: .01ms !important;
          }
        }
      `}</style>

      <PageHeader
        title={`Welcome back, ${firstName}`}
        subtitle="Your LUMI workspace — everything you need, together."
      />

      {/* Welcome hero */}
      <section className="dash-hero">
        <div className="dash-hero-content">
          <div className="dash-eyebrow">
            <Sparkles size={13} />
            YOUR INTELLIGENT COMPANION
          </div>

          <h2>
            A little magic,
            <br />
            a lot of <span>intelligence.</span>
          </h2>

          <p>
            Welcome to your personal LUMI space. Explore services,
            get assistance and keep everything beautifully organized.
          </p>

          <Link to="/app/assistant" className="dash-hero-link">
            Meet your assistant
            <ArrowUpRight size={16} />
          </Link>
        </div>

        <div className="dash-mascot-area" aria-label="LUMI AI glowing orb">
          <div className="dash-orbit" />
          <Sparkles className="dash-spark one" size={20} />
          <Stars className="dash-spark two" size={19} />
          <Heart className="dash-spark three" size={15} />

          <div className="dash-orb">
            <div className="dash-orb-inner">
              <Bot size={43} strokeWidth={1.6} />
            </div>
          </div>

          <div className="dash-mascot-caption">LUMI AI</div>
        </div>
      </section>

      {/* System status */}
      <Card style={{ marginBottom: 18, borderRadius: 18 }}>
        <div style={{
          display: 'flex',
          alignItems: 'center',
          gap: 10,
          marginBottom: 12,
        }}>
          <div className="dash-stat-icon lavender" style={{ width: 36, height: 36, minWidth: 36 }}>
            <Activity size={17} />
          </div>
          <div>
            <h3 style={{ margin: 0, fontSize: 14 }}>System status</h3>
            <span className="lumi-muted" style={{ fontSize: 11 }}>
              LUMI service connection
            </span>
          </div>
        </div>

        {loading && (
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Spinner />
            <span className="lumi-muted">Checking the LUMI server…</span>
          </div>
        )}

        {error && <Alert variant="error">{error}</Alert>}

        {health && (
          <div style={{
            display: 'flex',
            gap: 10,
            flexWrap: 'wrap',
            alignItems: 'center',
          }}>
            <Badge tone="success">Backend {health.status}</Badge>
            <Badge tone={health.dialogflowConfigured ? 'indigo' : 'warning'}>
              Dialogflow {health.dialogflowConfigured ? 'configured' : 'not configured'}
            </Badge>
            <span className="lumi-muted" style={{ fontSize: 12 }}>
              {health.application}
            </span>
          </div>
        )}
      </Card>

      {/* Personal statistics */}
      <div className="dash-section-heading">
        <Stars size={18} color="#a27bd0" />
        Your activity
      </div>

      <div className="lumi-grid lumi-grid--3" style={{ marginBottom: 24 }}>
        {STATS.map((stat) => {
          const Icon = stat.icon;

          return (
            <Link
              key={stat.key}
              to={stat.to}
              style={{ textDecoration: 'none', color: 'inherit' }}
            >
              <div className="dash-stat-card">
                <div className={`dash-stat-icon ${stat.color}`}>
                  <Icon size={21} />
                </div>

                <div>
                  <div className="dash-stat-label">{stat.label}</div>
                  <div className="dash-stat-value">
                    {counts[stat.key] === null ? '—' : counts[stat.key]}
                  </div>
                </div>
                <ArrowUpRight
                  size={16}
                  color="#b9a5c8"
                  style={{ marginLeft: 'auto', alignSelf: 'flex-start' }}
                />
              </div>
            </Link>
          );
        })}
      </div>

      {/* Main modules */}
      <div className="dash-section-heading">
        <Sparkles size={18} color="#a27bd0" />
        Explore your LUMI space
      </div>

      <div className="lumi-grid lumi-grid--3">
        {MODULES.map(({ to, title, icon: Icon, text, color, tag }) => (
          <Link
            key={to}
            to={to}
            style={{ textDecoration: 'none', color: 'inherit' }}
          >
            <div className="dash-module-card">
              <div className="dash-module-top">
                <div className={`dash-module-icon ${color}`}>
                  <Icon size={21} />
                </div>
                <span className="dash-module-tag">{tag}</span>
              </div>

              <h3>{title}</h3>
              <p>{text}</p>
            </div>
          </Link>
        ))}
      </div>

      {/* Notifications */}
      <Card style={{ marginTop: 23, borderRadius: 19 }}>
        <div style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 10,
          marginBottom: 8,
          flexWrap: 'wrap',
        }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <div className="dash-stat-icon pink" style={{ width: 36, height: 36, minWidth: 36 }}>
              <Bell size={17} />
            </div>

            <div>
              <h3 style={{ margin: 0, fontSize: 14 }}>Notifications</h3>
              <span className="lumi-muted" style={{ fontSize: 11 }}>
                Your latest updates
              </span>
            </div>

            {unread > 0 && <Badge tone="indigo">{unread} unread</Badge>}
          </div>

          {unread > 0 && (
            <Button size="sm" variant="secondary" onClick={markAllRead}>
              <CheckCheck size={14} />
              Mark all read
            </Button>
          )}
        </div>

        {notifError && <Alert variant="error">{notifError}</Alert>}

        {!notifError && notifications.length === 0 && (
          <div style={{
            textAlign: 'center',
            padding: '24px 10px',
            color: '#9a8ba5',
          }}>
            <Bell size={27} strokeWidth={1.4} />
            <p style={{ fontSize: 13, margin: '9px 0 0' }}>
              You're all caught up. No notifications yet.
            </p>
          </div>
        )}

        {notifications.map((n) => (
          <div key={n.notificationId} className="dash-notification">
            <div style={{
              display: 'flex',
              alignItems: 'flex-start',
              gap: 10,
              justifyContent: 'space-between',
            }}>
              <div style={{ display: 'flex', gap: 10 }}>
                {!n.read && <span className="dash-notification-dot" />}
                <div>
                  <strong style={{ fontSize: 13.5 }}>{n.title}</strong>
                  <p className="lumi-muted" style={{ fontSize: 13, marginTop: 4 }}>
                    {n.message}
                  </p>
                </div>
              </div>

              <span className="lumi-muted" style={{
                fontSize: 11,
                whiteSpace: 'nowrap',
              }}>
                {formatDateTime(n.createdAt)}
              </span>
            </div>

            {!n.read && <Badge tone="indigo">New</Badge>}
          </div>
        ))}
      </Card>
    </div>
  );
}
