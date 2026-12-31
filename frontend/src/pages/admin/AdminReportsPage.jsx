import { useCallback, useEffect, useState } from 'react';
import { FileText, Search, MessageCircleHeart, Star } from 'lucide-react';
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
import { adminAnalyticsApi } from '../../services/adminApi';
import { adminFeedbackApi } from '../../services/feedbackApi';
import { formatDateTime, titleCase, statusTone, FEEDBACK_STATUSES } from '../../utils/format';

const PAGE_SIZE = 10;

export default function AdminReportsPage() {
  const [tab, setTab] = useState('audit');
  return (
    <>
      <PageHeader title="Reports & Audit Logs" subtitle="Audit trail and feedback moderation." />
      <div className="lumi-tabs">
        <button className={`lumi-tab ${tab === 'audit' ? 'is-active' : ''}`} onClick={() => setTab('audit')}>
          <FileText size={15} /> Audit logs
        </button>
        <button className={`lumi-tab ${tab === 'feedback' ? 'is-active' : ''}`} onClick={() => setTab('feedback')}>
          <MessageCircleHeart size={15} /> Feedback
        </button>
      </div>
      {tab === 'audit' ? <AuditLogs /> : <FeedbackModeration />}
    </>
  );
}

function AuditLogs() {
  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState({ module: '', action: '' });
  const [applied, setApplied] = useState({ module: '', action: '' });
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async (p, f) => {
    setLoading(true);
    setError('');
    try {
      const res = await adminAnalyticsApi.auditLogs({
        page: p,
        size: PAGE_SIZE,
        module: f.module || undefined,
        action: f.action || undefined,
      });
      setData(res);
    } catch (err) {
      setError(err.message || 'Unable to load audit logs.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(page, applied);
  }, [load, page, applied]);

  const apply = (e) => {
    e.preventDefault();
    setPage(0);
    setApplied({ module: filters.module.trim(), action: filters.action.trim() });
  };

  return (
    <>
      <Card style={{ marginBottom: 18 }}>
        <form onSubmit={apply} className="lumi-filter-row">
          <input
            className="lumi-input"
            placeholder="Module (e.g. TICKET)"
            value={filters.module}
            onChange={(e) => setFilters((f) => ({ ...f, module: e.target.value }))}
          />
          <input
            className="lumi-input"
            placeholder="Action (e.g. TICKET_CREATE)"
            value={filters.action}
            onChange={(e) => setFilters((f) => ({ ...f, action: e.target.value }))}
          />
          <Button type="submit" variant="secondary">
            <Search size={15} /> Filter
          </Button>
        </form>
      </Card>

      <Card>
        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading audit logs…</span>
          </div>
        )}
        {error && <ErrorState message={error} onRetry={() => load(page, applied)} />}
        {!loading && !error && data && data.content.length === 0 && (
          <EmptyState icon={FileText} title="No audit entries" description="No events match these filters." />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            <div className="lumi-table-wrap">
              <table className="lumi-table">
                <thead>
                  <tr>
                    <th>When</th>
                    <th>Actor</th>
                    <th>Module</th>
                    <th>Action</th>
                    <th>Entity</th>
                    <th>Result</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((a) => (
                    <tr key={a.auditId}>
                      <td className="lumi-muted">{formatDateTime(a.createdAt)}</td>
                      <td>{a.actorEmail || (a.actorId ? `#${a.actorId}` : 'system')}</td>
                      <td>{a.module}</td>
                      <td className="lumi-mono">{a.action}</td>
                      <td>
                        {a.entityType}
                        {a.entityId ? ` #${a.entityId}` : ''}
                      </td>
                      <td>
                        <Badge tone={a.result === 'SUCCESS' ? 'success' : 'danger'}>
                          {titleCase(a.result)}
                        </Badge>
                      </td>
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

function FeedbackModeration() {
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('');
  const [appliedStatus, setAppliedStatus] = useState('');
  const [data, setData] = useState(null);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selected, setSelected] = useState(null);

  const load = useCallback(async (p, s) => {
    setLoading(true);
    setError('');
    try {
      const [res, st] = await Promise.all([
        adminFeedbackApi.search({ page: p, size: PAGE_SIZE, status: s || undefined }),
        adminFeedbackApi.stats(),
      ]);
      setData(res);
      setStats(st);
    } catch (err) {
      setError(err.message || 'Unable to load feedback.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(page, appliedStatus);
  }, [load, page, appliedStatus]);

  if (selected) {
    return (
      <FeedbackRespond
        feedback={selected}
        onBack={() => setSelected(null)}
        onResponded={() => {
          setSelected(null);
          load(page, appliedStatus);
        }}
      />
    );
  }

  return (
    <>
      {stats && (
        <div className="lumi-grid lumi-grid--3" style={{ marginBottom: 18 }}>
          <Card>
            <div className="lumi-muted" style={{ fontSize: 12.5 }}>
              Total feedback
            </div>
            <div style={{ fontSize: 26, fontWeight: 700 }}>{stats.total}</div>
          </Card>
          <Card>
            <div className="lumi-muted" style={{ fontSize: 12.5 }}>
              Average rating
            </div>
            <div style={{ fontSize: 26, fontWeight: 700 }}>
              {stats.averageRating != null ? Number(stats.averageRating).toFixed(2) : '—'}
            </div>
          </Card>
          <Card>
            <div className="lumi-muted" style={{ fontSize: 12.5 }}>
              By status
            </div>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 8 }}>
              {Object.entries(stats.byStatus || {}).map(([k, v]) => (
                <Badge key={k} tone={statusTone(k)}>
                  {titleCase(k)}: {v}
                </Badge>
              ))}
            </div>
          </Card>
        </div>
      )}

      <Card style={{ marginBottom: 18 }}>
        <div className="lumi-filter-row">
          <select
            className="lumi-select"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
              setAppliedStatus(e.target.value);
            }}
          >
            <option value="">All statuses</option>
            {FEEDBACK_STATUSES.map((s) => (
              <option key={s} value={s}>
                {titleCase(s)}
              </option>
            ))}
          </select>
        </div>
      </Card>

      <Card>
        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading feedback…</span>
          </div>
        )}
        {error && <ErrorState message={error} onRetry={() => load(page, appliedStatus)} />}
        {!loading && !error && data && data.content.length === 0 && (
          <EmptyState icon={MessageCircleHeart} title="No feedback found" description="Try another status filter." />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            {data.content.map((f) => (
              <div key={f.feedbackId} className="lumi-feedback-item">
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap' }}>
                  <div>
                    <div style={{ fontWeight: 600 }}>{f.subject}</div>
                    <div className="lumi-muted" style={{ fontSize: 12.5 }}>
                      User #{f.userId} · {f.category || 'General'} · {formatDateTime(f.createdAt)}
                    </div>
                  </div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    {typeof f.rating === 'number' && (
                      <span className="lumi-rating">
                        {Array.from({ length: 5 }).map((_, i) => (
                          <Star
                            key={i}
                            size={13}
                            fill={i < f.rating ? 'currentColor' : 'none'}
                            color="var(--lumi-warning)"
                          />
                        ))}
                      </span>
                    )}
                    <Badge tone={statusTone(f.status)}>{titleCase(f.status)}</Badge>
                  </div>
                </div>
                <p style={{ whiteSpace: 'pre-wrap', margin: '10px 0' }}>{f.message}</p>
                {f.adminResponse && (
                  <div className="lumi-feedback-response">
                    <div className="lumi-label" style={{ marginBottom: 4 }}>
                      Response
                    </div>
                    <div style={{ whiteSpace: 'pre-wrap' }}>{f.adminResponse}</div>
                  </div>
                )}
                <Button size="sm" variant="secondary" onClick={() => setSelected(f)}>
                  {f.adminResponse ? 'Edit response' : 'Respond'}
                </Button>
              </div>
            ))}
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

function FeedbackRespond({ feedback, onBack, onResponded }) {
  const [response, setResponse] = useState(feedback.adminResponse || '');
  const [status, setStatus] = useState(feedback.status || 'REVIEWED');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    if (!response.trim()) {
      setError('A response is required.');
      return;
    }
    setSaving(true);
    setError('');
    try {
      await adminFeedbackApi.respond(feedback.feedbackId, response.trim(), status);
      onResponded();
    } catch (err) {
      setError(err.message || 'Unable to save the response.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader
        title="Respond to feedback"
        subtitle={feedback.subject}
        actions={
          <Button variant="secondary" onClick={onBack}>
            Back
          </Button>
        }
      />
      <Card style={{ maxWidth: 720 }}>
        <p style={{ whiteSpace: 'pre-wrap', marginTop: 0 }}>{feedback.message}</p>
        <div className="lumi-divider" />
        {error && (
          <Alert variant="error" className="lumi-field">
            {error}
          </Alert>
        )}
        <form onSubmit={submit}>
          <Field label="Response" htmlFor="fb-response">
            <textarea
              id="fb-response"
              className="lumi-textarea"
              rows={4}
              value={response}
              onChange={(e) => setResponse(e.target.value)}
            />
          </Field>
          <Field label="Status" htmlFor="fb-status">
            <select id="fb-status" className="lumi-select" value={status} onChange={(e) => setStatus(e.target.value)}>
              {FEEDBACK_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {titleCase(s)}
                </option>
              ))}
            </select>
          </Field>
          <Button type="submit" loading={saving}>
            Save response
          </Button>
        </form>
      </Card>
    </>
  );
}
