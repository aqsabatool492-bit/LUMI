import { useCallback, useEffect, useState } from 'react';
import { MessageCircleHeart, Plus, Star } from 'lucide-react';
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
import { feedbackApi } from '../../services/feedbackApi';
import { formatDateTime, titleCase, statusTone } from '../../utils/format';

const PAGE_SIZE = 10;

/** Allowed feedback categories (mirrors CreateFeedbackRequest @Pattern). */
const FEEDBACK_CATEGORIES = [
  { value: 'GENERAL', label: 'General' },
  { value: 'SUGGESTION', label: 'Suggestion' },
  { value: 'BUG', label: 'Bug report' },
  { value: 'SERVICE', label: 'Service' },
  { value: 'AI_ASSISTANT', label: 'AI Assistant' },
  { value: 'OTHER', label: 'Other' },
];

export default function FeedbackPage() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showForm, setShowForm] = useState(false);

  const load = useCallback(async (p) => {
    setLoading(true);
    setError('');
    try {
      const res = await feedbackApi.list({ page: p, size: PAGE_SIZE });
      setData(res);
    } catch (err) {
      setError(err.message || 'Unable to load your feedback.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(page);
  }, [load, page]);

  return (
    <>
      <PageHeader
        title="Feedback & Suggestions"
        subtitle="Tell us what is working and what could be better."
        actions={
          <Button onClick={() => setShowForm((v) => !v)}>
            <Plus size={16} /> {showForm ? 'Close form' : 'New feedback'}
          </Button>
        }
      />

      {showForm && (
        <Card style={{ marginBottom: 18 }}>
          <h3 style={{ marginTop: 0 }}>Share feedback</h3>
          <CreateFeedbackForm
            onCreated={() => {
              setShowForm(false);
              setPage(0);
              load(0);
            }}
          />
        </Card>
      )}

      <Card>
        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading your feedback…</span>
          </div>
        )}
        {error && <ErrorState message={error} onRetry={() => load(page)} />}
        {!loading && !error && data && data.content.length === 0 && (
          <EmptyState
            icon={MessageCircleHeart}
            title="No feedback yet"
            description="Your submitted feedback and any responses from the team will appear here."
            action={
              <Button size="sm" onClick={() => setShowForm(true)}>
                <Plus size={14} /> New feedback
              </Button>
            }
          />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            {data.content.map((f) => (
              <div key={f.feedbackId} className="lumi-feedback-item">
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap' }}>
                  <div>
                    <div style={{ fontWeight: 600 }}>{f.subject}</div>
                    <div className="lumi-muted" style={{ fontSize: 12.5 }}>
                      {f.category || 'General'} · {formatDateTime(f.createdAt)}
                    </div>
                  </div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    {typeof f.rating === 'number' && (
                      <span className="lumi-rating" aria-label={`${f.rating} out of 5`}>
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
                <p style={{ whiteSpace: 'pre-wrap', margin: '10px 0 0' }}>{f.message}</p>
                {f.adminResponse && (
                  <div className="lumi-feedback-response">
                    <div className="lumi-label" style={{ marginBottom: 4 }}>
                      Response from the team
                    </div>
                    <div style={{ whiteSpace: 'pre-wrap' }}>{f.adminResponse}</div>
                    <div className="lumi-muted" style={{ fontSize: 12, marginTop: 6 }}>
                      {formatDateTime(f.respondedAt)}
                    </div>
                  </div>
                )}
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

function CreateFeedbackForm({ onCreated }) {
  const [form, setForm] = useState({ category: 'GENERAL', subject: '', message: '', rating: 5 });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    if (!form.subject.trim() || !form.message.trim()) {
      setFieldErrors({
        subject: form.subject.trim() ? undefined : 'Subject is required',
        message: form.message.trim() ? undefined : 'Message is required',
      });
      return;
    }
    setSaving(true);
    try {
      await feedbackApi.create({
        category: form.category,
        subject: form.subject.trim(),
        message: form.message.trim(),
        rating: Number(form.rating),
      });
      onCreated();
    } catch (err) {
      setError(err.message || 'Unable to submit your feedback.');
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
      <div className="lumi-grid lumi-grid--2">
        <Field label="Category" htmlFor="fb-category" error={fieldErrors.category}>
          <select
            id="fb-category"
            className="lumi-select"
            value={form.category}
            onChange={update('category')}
          >
            {FEEDBACK_CATEGORIES.map((c) => (
              <option key={c.value} value={c.value}>
                {c.label}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Rating" htmlFor="fb-rating" error={fieldErrors.rating}>
          <select id="fb-rating" className="lumi-select" value={form.rating} onChange={update('rating')}>
            {[5, 4, 3, 2, 1].map((n) => (
              <option key={n} value={n}>
                {n} / 5
              </option>
            ))}
          </select>
        </Field>
      </div>
      <Field label="Subject" htmlFor="fb-subject" error={fieldErrors.subject}>
        <input
          id="fb-subject"
          className={`lumi-input ${fieldErrors.subject ? 'is-invalid' : ''}`}
          value={form.subject}
          onChange={update('subject')}
          maxLength={200}
        />
      </Field>
      <Field label="Message" htmlFor="fb-message" error={fieldErrors.message}>
        <textarea
          id="fb-message"
          className={`lumi-textarea ${fieldErrors.message ? 'is-invalid' : ''}`}
          rows={4}
          value={form.message}
          onChange={update('message')}
        />
      </Field>
      <Button type="submit" loading={saving}>
        Submit feedback
      </Button>
    </form>
  );
}
