import { useCallback, useEffect, useState } from 'react';
import { Ticket, ArrowLeft, Send, Search } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Field from '../../components/ui/Field';
import Spinner from '../../components/ui/Spinner';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import Pagination from '../../components/ui/Pagination';
import { adminTicketApi } from '../../services/ticketApi';
import {
  formatDateTime,
  titleCase,
  statusTone,
  priorityTone,
  TICKET_STATUSES,
  TICKET_PRIORITIES,
} from '../../utils/format';

const PAGE_SIZE = 10;

export default function AdminTicketsPage() {
  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState({ status: '', priority: '', q: '' });
  const [applied, setApplied] = useState({ status: '', priority: '', q: '' });
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selectedId, setSelectedId] = useState(null);

  const load = useCallback(async (p, f) => {
    setLoading(true);
    setError('');
    try {
      const res = await adminTicketApi.search({
        page: p,
        size: PAGE_SIZE,
        status: f.status || undefined,
        priority: f.priority || undefined,
        q: f.q || undefined,
      });
      setData(res);
    } catch (err) {
      setError(err.message || 'Unable to load tickets.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(page, applied);
  }, [load, page, applied]);

  const applyFilters = (e) => {
    e.preventDefault();
    setPage(0);
    setApplied({ ...filters, q: filters.q.trim() });
  };

  if (selectedId) {
    return <AdminTicketDetail ticketId={selectedId} onBack={() => setSelectedId(null)} />;
  }

  return (
    <>
      <PageHeader title="Ticket Operations" subtitle="Search, triage and respond to support tickets." />

      <Card style={{ marginBottom: 18 }}>
        <form onSubmit={applyFilters} className="lumi-filter-row">
          <input
            className="lumi-input"
            style={{ flex: 1, minWidth: 200 }}
            placeholder="Search subject or description…"
            value={filters.q}
            onChange={(e) => setFilters((f) => ({ ...f, q: e.target.value }))}
          />
          <select
            className="lumi-select"
            value={filters.status}
            onChange={(e) => setFilters((f) => ({ ...f, status: e.target.value }))}
          >
            <option value="">All statuses</option>
            {TICKET_STATUSES.map((s) => (
              <option key={s} value={s}>
                {titleCase(s)}
              </option>
            ))}
          </select>
          <select
            className="lumi-select"
            value={filters.priority}
            onChange={(e) => setFilters((f) => ({ ...f, priority: e.target.value }))}
          >
            <option value="">All priorities</option>
            {TICKET_PRIORITIES.map((p) => (
              <option key={p} value={p}>
                {titleCase(p)}
              </option>
            ))}
          </select>
          <Button type="submit" variant="secondary">
            <Search size={15} /> Filter
          </Button>
        </form>
      </Card>

      <Card>
        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading tickets…</span>
          </div>
        )}
        {error && <ErrorState message={error} onRetry={() => load(page, applied)} />}
        {!loading && !error && data && data.content.length === 0 && (
          <EmptyState icon={Ticket} title="No tickets found" description="Try adjusting the filters." />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            <div className="lumi-table-wrap">
              <table className="lumi-table">
                <thead>
                  <tr>
                    <th>Ticket</th>
                    <th>Subject</th>
                    <th>Status</th>
                    <th>Priority</th>
                    <th>Created</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((t) => (
                    <tr key={t.ticketId} className="lumi-table__row" onClick={() => setSelectedId(t.ticketId)}>
                      <td className="lumi-mono">{t.ticketNumber}</td>
                      <td>{t.subject}</td>
                      <td>
                        <Badge tone={statusTone(t.status)}>{titleCase(t.status)}</Badge>
                      </td>
                      <td>
                        <Badge tone={priorityTone(t.priority)}>{titleCase(t.priority)}</Badge>
                      </td>
                      <td className="lumi-muted">{formatDateTime(t.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onChange={setPage}
            />
          </>
        )}
      </Card>
    </>
  );
}

function AdminTicketDetail({ ticketId, onBack }) {
  const [ticket, setTicket] = useState(null);
  const [replies, setReplies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [draft, setDraft] = useState('');
  const [internal, setInternal] = useState(false);
  const [sending, setSending] = useState(false);
  const [actionError, setActionError] = useState('');
  const [status, setStatus] = useState('');
  const [assignee, setAssignee] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [t, r] = await Promise.all([adminTicketApi.get(ticketId), adminTicketApi.replies(ticketId)]);
      setTicket(t);
      setReplies(r ?? []);
      setStatus(t.status || '');
      setAssignee(t.assignedToId != null ? String(t.assignedToId) : '');
    } catch (err) {
      setError(err.message || 'Unable to load this ticket.');
    } finally {
      setLoading(false);
    }
  }, [ticketId]);

  useEffect(() => {
    load();
  }, [load]);

  const updateStatus = async () => {
    setActionError('');
    try {
      const updated = await adminTicketApi.updateStatus(ticketId, status);
      setTicket(updated);
    } catch (err) {
      setActionError(err.message || 'Unable to update the status.');
    }
  };

  const assign = async () => {
    setActionError('');
    const id = Number(assignee);
    if (!Number.isFinite(id) || id <= 0) {
      setActionError('Enter a valid numeric user id to assign.');
      return;
    }
    try {
      const updated = await adminTicketApi.assign(ticketId, id);
      setTicket(updated);
    } catch (err) {
      setActionError(err.message || 'Unable to assign the ticket.');
    }
  };

  const sendReply = async (e) => {
    e.preventDefault();
    if (!draft.trim() || sending) return;
    setSending(true);
    setActionError('');
    try {
      await adminTicketApi.reply(ticketId, draft.trim(), internal);
      setDraft('');
      setInternal(false);
      const r = await adminTicketApi.replies(ticketId);
      setReplies(r ?? []);
    } catch (err) {
      setActionError(err.message || 'Unable to send the reply.');
    } finally {
      setSending(false);
    }
  };

  return (
    <>
      <PageHeader
        title={ticket ? ticket.ticketNumber : 'Ticket'}
        subtitle={ticket?.subject || ''}
        actions={
          <Button variant="secondary" onClick={onBack}>
            <ArrowLeft size={15} /> Back to tickets
          </Button>
        }
      />
      {loading && (
        <Card>
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading ticket…</span>
          </div>
        </Card>
      )}
      {error && (
        <Card>
          <ErrorState message={error} onRetry={load} />
        </Card>
      )}
      {!loading && !error && ticket && (
        <>
          {actionError && (
            <Alert variant="error" className="lumi-field">
              {actionError}
            </Alert>
          )}
          <Card style={{ marginBottom: 18 }}>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 12 }}>
              <Badge tone={statusTone(ticket.status)}>{titleCase(ticket.status)}</Badge>
              <Badge tone={priorityTone(ticket.priority)}>{titleCase(ticket.priority)}</Badge>
              {ticket.category && <Badge>{ticket.category}</Badge>}
              {ticket.escalated && <Badge tone="danger">Escalated</Badge>}
            </div>
            <p style={{ whiteSpace: 'pre-wrap', marginTop: 0 }}>{ticket.description}</p>
            <div className="lumi-muted" style={{ fontSize: 12.5 }}>
              User #{ticket.userId} · Created {formatDateTime(ticket.createdAt)}
              {ticket.assignedToId ? ` · Assigned to #${ticket.assignedToId}` : ' · Unassigned'}
            </div>

            <div className="lumi-divider" />

            <div className="lumi-grid lumi-grid--2">
              <Field label="Status" htmlFor="admin-ticket-status">
                <div style={{ display: 'flex', gap: 8 }}>
                  <select
                    id="admin-ticket-status"
                    className="lumi-select"
                    value={status}
                    onChange={(e) => setStatus(e.target.value)}
                  >
                    {TICKET_STATUSES.map((s) => (
                      <option key={s} value={s}>
                        {titleCase(s)}
                      </option>
                    ))}
                  </select>
                  <Button size="sm" onClick={updateStatus} disabled={status === ticket.status}>
                    Update
                  </Button>
                </div>
              </Field>
              <Field label="Assign to user id" htmlFor="admin-ticket-assignee">
                <div style={{ display: 'flex', gap: 8 }}>
                  <input
                    id="admin-ticket-assignee"
                    className="lumi-input"
                    value={assignee}
                    onChange={(e) => setAssignee(e.target.value)}
                    placeholder="e.g. 12"
                  />
                  <Button size="sm" onClick={assign}>
                    Assign
                  </Button>
                </div>
              </Field>
            </div>
          </Card>

          <Card>
            <h3 style={{ marginTop: 0 }}>Replies</h3>
            {replies.length === 0 && (
              <EmptyState icon={Ticket} title="No replies yet" description="Add the first reply below." />
            )}
            {replies.map((r) => (
              <div key={r.replyId} className={`lumi-reply ${r.internal ? 'lumi-reply--internal' : ''}`}>
                <div className="lumi-bubble__meta">
                  {r.authorId === ticket.userId ? 'User' : `Staff #${r.authorId}`} · {formatDateTime(r.createdAt)}
                  {r.internal && (
                    <Badge tone="warning" className="lumi-bubble__badge">
                      internal
                    </Badge>
                  )}
                </div>
                <div style={{ whiteSpace: 'pre-wrap' }}>{r.message}</div>
              </div>
            ))}

            <form onSubmit={sendReply} style={{ marginTop: 16 }}>
              <Field label="Reply" htmlFor="admin-ticket-reply">
                <textarea
                  id="admin-ticket-reply"
                  className="lumi-textarea"
                  rows={3}
                  value={draft}
                  onChange={(e) => setDraft(e.target.value)}
                />
              </Field>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12, fontSize: 13 }}>
                <input type="checkbox" checked={internal} onChange={(e) => setInternal(e.target.checked)} />
                Internal note (hidden from the user)
              </label>
              <Button type="submit" loading={sending} disabled={!draft.trim()}>
                <Send size={15} /> Send reply
              </Button>
            </form>
          </Card>
        </>
      )}
    </>
  );
}
