import { useCallback, useEffect, useState } from 'react';
import { BarChart3, Users, Ticket, MessageSquare, Star, Bot } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import ErrorState from '../../components/ui/ErrorState';
import { adminAnalyticsApi } from '../../services/adminApi';
import { titleCase } from '../../utils/format';

export default function AdminAnalyticsPage() {
  const [overview, setOverview] = useState(null);
  const [ticketStats, setTicketStats] = useState(null);
  const [convStats, setConvStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [o, t, c] = await Promise.all([
        adminAnalyticsApi.overview(),
        adminAnalyticsApi.ticketStats(),
        adminAnalyticsApi.conversationStats(),
      ]);
      setOverview(o);
      setTicketStats(t);
      setConvStats(c);
    } catch (err) {
      setError(err.message || 'Unable to load analytics.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) {
    return (
      <>
        <PageHeader title="Analytics" subtitle="Platform overview" />
        <Card>
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading analytics…</span>
          </div>
        </Card>
      </>
    );
  }

  if (error) {
    return (
      <>
        <PageHeader title="Analytics" subtitle="Platform overview" />
        <Card>
          <ErrorState message={error} onRetry={load} />
        </Card>
      </>
    );
  }

  const cards = [
    { label: 'Total users', value: overview?.totalUsers, sub: `${overview?.activeUsers ?? 0} active`, icon: Users },
    { label: 'Total tickets', value: overview?.totalTickets, sub: `${overview?.openTickets ?? 0} open`, icon: Ticket },
    { label: 'Conversations', value: overview?.totalConversations, sub: `${overview?.totalMessages ?? 0} messages`, icon: MessageSquare },
    { label: 'Feedback', value: overview?.totalFeedback, sub: overview?.averageFeedbackRating != null ? `avg ${Number(overview.averageFeedbackRating).toFixed(2)} / 5` : 'no ratings', icon: Star },
  ];

  return (
    <>
      <PageHeader title="Analytics" subtitle="Platform overview and reporting" />

      <div className="lumi-grid lumi-grid--4" style={{ marginBottom: 18 }}>
        {cards.map(({ label, value, sub, icon: Icon }) => (
          <Card key={label}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <div>
                <div className="lumi-muted" style={{ fontSize: 12.5 }}>
                  {label}
                </div>
                <div style={{ fontSize: 28, fontWeight: 700, marginTop: 4 }}>{value ?? '—'}</div>
                <div className="lumi-muted" style={{ fontSize: 12 }}>
                  {sub}
                </div>
              </div>
              <div className="lumi-stat-icon">
                <Icon size={18} />
              </div>
            </div>
          </Card>
        ))}
      </div>

      <div className="lumi-grid lumi-grid--2">
        <Card>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 14 }}>
            <BarChart3 size={17} color="var(--lumi-indigo)" />
            <h3 style={{ margin: 0 }}>Tickets by status</h3>
          </div>
          {ticketStats?.byStatus ? (
            <BarList data={ticketStats.byStatus} total={ticketStats.total} />
          ) : (
            <span className="lumi-muted">No data</span>
          )}
          <div className="lumi-divider" />
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Badge tone="indigo">{ticketStats?.open ?? 0} open</Badge>
            <Badge tone="success">{ticketStats?.resolved ?? 0} resolved</Badge>
          </div>
        </Card>

        <Card>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 14 }}>
            <Bot size={17} color="var(--lumi-indigo)" />
            <h3 style={{ margin: 0 }}>Assistant usage</h3>
          </div>
          <div className="lumi-kv">
            <span>Total conversations</span>
            <strong>{convStats?.totalConversations ?? 0}</strong>
          </div>
          <div className="lumi-kv">
            <span>Total messages</span>
            <strong>{convStats?.totalMessages ?? 0}</strong>
          </div>
          <div className="lumi-kv">
            <span>Fallback messages</span>
            <strong>{convStats?.fallbackMessages ?? 0}</strong>
          </div>
          <div className="lumi-kv">
            <span>Average conversation rating</span>
            <strong>
              {convStats?.averageRating != null ? Number(convStats.averageRating).toFixed(2) : '—'}
            </strong>
          </div>
        </Card>
      </div>
    </>
  );
}

function BarList({ data, total }) {
  const entries = Object.entries(data);
  const max = Math.max(1, ...entries.map(([, v]) => v));
  return (
    <div>
      {entries.map(([key, value]) => (
        <div key={key} style={{ marginBottom: 10 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12.5, marginBottom: 4 }}>
            <span>{titleCase(key)}</span>
            <span className="lumi-muted">
              {value}
              {total ? ` · ${Math.round((value / total) * 100)}%` : ''}
            </span>
          </div>
          <div className="lumi-bar">
            <div className="lumi-bar__fill" style={{ width: `${(value / max) * 100}%` }} />
          </div>
        </div>
      ))}
    </div>
  );
}
