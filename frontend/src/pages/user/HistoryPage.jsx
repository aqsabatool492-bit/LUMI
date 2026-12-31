import { useCallback, useEffect, useState } from 'react';
import { History, Star, Archive, Trash2, MessageSquare, Search } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import Pagination from '../../components/ui/Pagination';
import { conversationApi } from '../../services/conversationApi';
import { formatDateTime } from '../../utils/format';

const PAGE_SIZE = 10;

export default function HistoryPage() {
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');

  const load = useCallback(async (p, q) => {
    setLoading(true);
    setError('');
    try {
      const res = await conversationApi.list({ page: p, size: PAGE_SIZE, q: q || undefined });
      setData(res);
    } catch (err) {
      setError(err.message || 'Unable to load your conversation history.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(page, appliedQuery);
  }, [load, page, appliedQuery]);

  const submitSearch = (e) => {
    e.preventDefault();
    setPage(0);
    setAppliedQuery(query.trim());
  };

  const toggle = async (conv, field) => {
    setActionError('');
    try {
      const updated =
        field === 'saved'
          ? await conversationApi.setSaved(conv.conversationId, !conv.saved)
          : await conversationApi.setArchived(conv.conversationId, !conv.archived);
      setData((d) => ({
        ...d,
        content: d.content.map((c) => (c.conversationId === conv.conversationId ? updated : c)),
      }));
    } catch (err) {
      setActionError(err.message || 'Unable to update the conversation.');
    }
  };

  const remove = async (id) => {
    setActionError('');
    try {
      await conversationApi.remove(id);
      load(page, appliedQuery);
    } catch (err) {
      setActionError(err.message || 'Unable to delete the conversation.');
    }
  };

  return (
    <>
      <PageHeader
        title="Conversation History"
        subtitle="Review, search and manage your past conversations."
      />

      <Card style={{ marginBottom: 18 }}>
        <form onSubmit={submitSearch} style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <input
            className="lumi-input"
            style={{ flex: 1, minWidth: 220 }}
            placeholder="Search conversations by title…"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          <Button type="submit" variant="secondary">
            <Search size={15} /> Search
          </Button>
        </form>
      </Card>

      {actionError && (
        <Alert variant="error" className="lumi-field">
          {actionError}
        </Alert>
      )}

      <Card>
        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <Spinner /> <span className="lumi-muted">Loading history…</span>
          </div>
        )}
        {error && <ErrorState message={error} onRetry={() => load(page, appliedQuery)} />}
        {!loading && !error && data && data.content.length === 0 && (
          <EmptyState
            icon={History}
            title={appliedQuery ? 'No matching conversations' : 'No conversation history yet'}
            description={
              appliedQuery
                ? 'Try a different search term.'
                : 'Conversations you start with the assistant will be listed here.'
            }
          />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            {data.content.map((c) => (
              <div key={c.conversationId} className="lumi-history-item">
                <div style={{ minWidth: 0 }}>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                    <span style={{ fontWeight: 600 }}>{c.title || 'Untitled conversation'}</span>
                    {c.saved && <Badge tone="indigo">Saved</Badge>}
                    {c.archived && <Badge tone="warning">Archived</Badge>}
                    {typeof c.rating === 'number' && <Badge tone="success">{c.rating}/5</Badge>}
                  </div>
                  <div className="lumi-muted" style={{ fontSize: 12.5, marginTop: 4 }}>
                    <MessageSquare size={12} style={{ verticalAlign: -1 }} /> {c.messageCount ?? 0} messages ·{' '}
                    {formatDateTime(c.lastMessageAt || c.createdAt)}
                  </div>
                </div>
                <div style={{ display: 'flex', gap: 6 }}>
                  <button className="lumi-icon-btn" title={c.saved ? 'Unsave' : 'Save'} onClick={() => toggle(c, 'saved')}>
                    <Star size={15} fill={c.saved ? 'currentColor' : 'none'} />
                  </button>
                  <button
                    className="lumi-icon-btn"
                    title={c.archived ? 'Restore' : 'Archive'}
                    onClick={() => toggle(c, 'archived')}
                  >
                    <Archive size={15} />
                  </button>
                  <button className="lumi-icon-btn lumi-icon-btn--danger" title="Delete" onClick={() => remove(c.conversationId)}>
                    <Trash2 size={15} />
                  </button>
                </div>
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
