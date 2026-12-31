import { useCallback, useEffect, useState } from 'react';
import { Ticket, Plus, ArrowLeft, Send } from 'lucide-react';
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
import { ticketApi } from '../../services/ticketApi';
import {
  formatDateTime,
  titleCase,
  statusTone,
  priorityTone,
  TICKET_PRIORITIES,
} from '../../utils/format';

const PAGE_SIZE = 10;

export default function TicketsPage() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [selectedId, setSelectedId] = useState(null);

  const load = useCallback(async (p) => {
    setLoading(true);
    setError('');
    try {
      const res = await ticketApi.list({ page: p, size: PAGE_SIZE });
      setData(res);
    } catch (err) {
      setError(err.message || 'Unable to load your tickets.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(page);
  }, [load, page]);

  if (selectedId) {
    return <TicketDetail ticketId={selectedId} onBack={() => setSelectedId(null)} />;
  }

  return (
    <>
      <PageHeader
        title="Support Tickets"
        subtitle="Raise a ticket and follow the conversation with our team."
        actions={
          <Button onClick={() => setShowForm((v) => !v)}>
            <Plus size={16} /> {showForm ? 'Close form' : 'New ticket'}
          </Button>
        }
      />

      {showForm && (
        <Card style={{ marginBottom: 18 }}>
          <h3 style={{ marginTop: 0 }}>Create a ticket</h3>
          <CreateTicketForm
            onCreated={(t) => {
              setShowForm(false);
              setPage(0);
              load(0);
              setSelectedId(t.ticketId);
            }}
          />
        </Card>
      )}

      <Card>
        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading your tickets…</span>
          </div>
        )}
        {error && <ErrorState message={error} onRetry={() => load(page)} />}
        {!loading && !error && data && data.content.length === 0 && (
          <EmptyState
            icon={Ticket}
            title="No tickets yet"
            description="When you raise a support ticket it will appear here."
            action={
              <Button size="sm" onClick={() => setShowForm(true)}>
                <Plus size={14} /> New ticket
              </Button>
            }
          />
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
                    <th>Updated</th>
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
                      <td className="lumi-muted">{formatDateTime(t.updatedAt || t.createdAt)}</td>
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

function CreateTicketForm({ onCreated }) {
  const [form, setForm] = useState({
    subject: '',
    description: '',
    category: '',
    priority: 'MEDIUM',
  });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    if (!form.subject.trim() || !form.description.trim() || !form.category.trim()) {
      setFieldErrors({
        subject: form.subject.trim() ? undefined : 'Subject is required',
        description: form.description.trim() ? undefined : 'Description is required',
        category: form.category.trim() ? undefined : 'Category is required',
      });
      return;
    }
    setSaving(true);
    try {
      const created = await ticketApi.create({
        subject: form.subject.trim(),
        description: form.description.trim(),
        category: form.category.trim(),
        priority: form.priority,
      });
      onCreated(created);
    } catch (err) {
      setError(err.message || 'Unable to create the ticket.');
      if (err.fieldErrors) setFieldErrors(err.fieldErrors);
    } finally {
      setSaving(false);
    }
  };

  return (
    <form onSubmit={submit} noValidate>
      {error && (
        <Alert variant="error" className="lumi-field">
          {error}
        </Alert>
      )}
      <Field label="Subject" htmlFor="ticket-subject" error={fieldErrors.subject}>
        <input
          id="ticket-subject"
          className={`lumi-input ${fieldErrors.subject ? 'is-invalid' : ''}`}
          value={form.subject}
          onChange={update('subject')}
          maxLength={200}
        />
      </Field>
      <Field label="Description" htmlFor="ticket-description" error={fieldErrors.description}>
        <textarea
          id="ticket-description"
          className={`lumi-textarea ${fieldErrors.description ? 'is-invalid' : ''}`}
          rows={4}
          value={form.description}
          onChange={update('description')}
        />
      </Field>
      <div className="lumi-grid lumi-grid--2">
        <Field label="Category" htmlFor="ticket-category" error={fieldErrors.category}>
          <input
            id="ticket-category"
            className={`lumi-input ${fieldErrors.category ? 'is-invalid' : ''}`}
            value={form.category}
            onChange={update('category')}
            placeholder="e.g. Billing"
            maxLength={60}
          />
        </Field>
        <Field label="Priority" htmlFor="ticket-priority">
          <select id="ticket-priority" className="lumi-select" value={form.priority} onChange={update('priority')}>
            {TICKET_PRIORITIES.map((p) => (
              <option key={p} value={p}>
                {titleCase(p)}
              </option>
            ))}
          </select>
        </Field>
      </div>
      <Button type="submit" loading={saving}>
        Submit ticket
      </Button>
    </form>
  );
}

function TicketDetail({ ticketId, onBack }) {
  const [ticket, setTicket] = useState(null);
  const [replies, setReplies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [draft, setDraft] = useState('');
  const [sending, setSending] = useState(false);
  const [sendError, setSendError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [t, r] = await Promise.all([ticketApi.get(ticketId), ticketApi.replies(ticketId)]);
      setTicket(t);
      setReplies(r ?? []);
    } catch (err) {
      setError(err.message || 'Unable to load this ticket.');
    } finally {
      setLoading(false);
    }
  }, [ticketId]);

  useEffect(() => {
    load();
  }, [load]);

  const sendReply = async (e) => {
    e.preventDefault();
    if (!draft.trim() || sending) return;
    setSending(true);
    setSendError('');
    try {
      await ticketApi.reply(ticketId, draft.trim());
      setDraft('');
      const r = await ticketApi.replies(ticketId);
      setReplies(r ?? []);
    } catch (err) {
      setSendError(err.message || 'Unable to send your reply.');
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
          <Card style={{ marginBottom: 18 }}>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 12 }}>
              <Badge tone={statusTone(ticket.status)}>{titleCase(ticket.status)}</Badge>
              <Badge tone={priorityTone(ticket.priority)}>{titleCase(ticket.priority)}</Badge>
              {ticket.category && <Badge>{ticket.category}</Badge>}
              {ticket.escalated && <Badge tone="danger">Escalated</Badge>}
            </div>
            <p style={{ whiteSpace: 'pre-wrap', marginTop: 0 }}>{ticket.description}</p>
            <div className="lumi-muted" style={{ fontSize: 12.5 }}>
              Created {formatDateTime(ticket.createdAt)}
              {ticket.resolvedAt ? ` · Resolved ${formatDateTime(ticket.resolvedAt)}` : ''}
            </div>
          </Card>

          <Card>
            <h3 style={{ marginTop: 0 }}>Conversation</h3>
            {replies.length === 0 && (
              <EmptyState
                icon={Ticket}
                title="No replies yet"
                description="Add a reply below and our team will get back to you."
              />
            )}
            {replies.map((r) => (
              <div key={r.replyId} className="lumi-reply">
                <div className="lumi-bubble__meta">
                  {r.authorId === ticket.userId ? 'You' : 'Support'} · {formatDateTime(r.createdAt)}
                </div>
                <div style={{ whiteSpace: 'pre-wrap' }}>{r.message}</div>
              </div>
            ))}

            {sendError && (
              <Alert variant="error" className="lumi-field">
                {sendError}
              </Alert>
            )}
            <form onSubmit={sendReply} style={{ marginTop: 16 }}>
              <Field label="Add a reply" htmlFor="ticket-reply">
                <textarea
                  id="ticket-reply"
                  className="lumi-textarea"
                  rows={3}
                  value={draft}
                  onChange={(e) => setDraft(e.target.value)}
                />
              </Field>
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
