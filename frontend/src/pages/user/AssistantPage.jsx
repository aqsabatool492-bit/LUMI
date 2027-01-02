import { useCallback, useEffect, useRef, useState } from 'react';
import { MessageSquare, Plus, Send, Trash2, Star, Archive, Bot } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import { conversationApi } from '../../services/conversationApi';
import { formatDateTime } from '../../utils/format';

export default function AssistantPage() {
  const [conversations, setConversations] = useState([]);
  const [listLoading, setListLoading] = useState(true);
  const [listError, setListError] = useState('');
  const [activeId, setActiveId] = useState(null);
  const [messages, setMessages] = useState([]);
  const [msgLoading, setMsgLoading] = useState(false);
  const [msgError, setMsgError] = useState('');
  const [draft, setDraft] = useState('');
  const [sending, setSending] = useState(false);
  const [actionError, setActionError] = useState('');
  const bottomRef = useRef(null);

  const loadConversations = useCallback(async () => {
    setListLoading(true);
    setListError('');
    try {
      const page = await conversationApi.list({ page: 0, size: 50 });
      setConversations(page?.content ?? []);
    } catch (err) {
      setListError(err.message || 'Unable to load your conversations.');
    } finally {
      setListLoading(false);
    }
  }, []);

  useEffect(() => {
    loadConversations();
  }, [loadConversations]);

  const loadMessages = useCallback(async (conversationId) => {
    setMsgLoading(true);
    setMsgError('');
    try {
      const page = await conversationApi.messages(conversationId, { page: 0, size: 50 });
      setMessages(page?.content ?? []);
    } catch (err) {
      setMsgError(err.message || 'Unable to load this conversation.');
      setMessages([]);
    } finally {
      setMsgLoading(false);
    }
  }, []);

  const selectConversation = (id) => {
    setActiveId(id);
    setActionError('');
    loadMessages(id);
  };

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ block: 'end' });
  }, [messages]);

  const handleNew = async () => {
    setActionError('');
    try {
      const created = await conversationApi.create();
      setConversations((c) => [created, ...c]);
      setActiveId(created.conversationId);
      setMessages([]);
    } catch (err) {
      setActionError(err.message || 'Unable to start a new conversation.');
    }
  };

  const handleSend = async (e) => {
    e.preventDefault();
    const text = draft.trim();
    if (!text || !activeId || sending) return;
    setSending(true);
    setActionError('');
    try {
      const reply = await conversationApi.sendMessage(activeId, text);
      // Reload the thread so both the user message and the assistant reply
      // come from the server (the backend persists both).
      await loadMessages(activeId);
      setDraft('');
      setConversations((list) =>
        list.map((c) =>
          c.conversationId === activeId
            ? { ...c, messageCount: (c.messageCount ?? 0) + 2, lastMessageAt: reply.createdAt }
            : c
        )
      );
    } catch (err) {
      setActionError(err.message || 'Unable to send your message.');
    } finally {
      setSending(false);
    }
  };

  const handleDelete = async (id) => {
    setActionError('');
    try {
      await conversationApi.remove(id);
      setConversations((list) => list.filter((c) => c.conversationId !== id));
      if (activeId === id) {
        setActiveId(null);
        setMessages([]);
      }
    } catch (err) {
      setActionError(err.message || 'Unable to delete the conversation.');
    }
  };

  const handleToggle = async (conv, field) => {
    setActionError('');
    try {
      const updated =
        field === 'saved'
          ? await conversationApi.setSaved(conv.conversationId, !conv.saved)
          : await conversationApi.setArchived(conv.conversationId, !conv.archived);
      setConversations((list) =>
        list.map((c) => (c.conversationId === conv.conversationId ? updated : c))
      );
    } catch (err) {
      setActionError(err.message || 'Unable to update the conversation.');
    }
  };

  const active = conversations.find((c) => c.conversationId === activeId);

  return (
    <>
      <PageHeader
        title="AI Assistant"
        subtitle="Ask LUMI about services, support and your account."
        actions={
          <Button onClick={handleNew}>
            <Plus size={16} /> New conversation
          </Button>
        }
      />

      {actionError && (
        <Alert variant="error" className="lumi-field">
          {actionError}
        </Alert>
      )}

      <div className="lumi-chat">
        <Card className="lumi-chat__list">
          <div className="lumi-chat__list-head">
            <span className="lumi-label" style={{ margin: 0 }}>
              Conversations
            </span>
          </div>
          {listLoading && (
            <div className="lumi-chat__pad">
              <Spinner /> <span className="lumi-muted">Loading…</span>
            </div>
          )}
          {listError && (
            <div className="lumi-chat__pad">
              <ErrorState message={listError} onRetry={loadConversations} />
            </div>
          )}
          {!listLoading && !listError && conversations.length === 0 && (
            <div className="lumi-chat__pad">
              <EmptyState
                icon={MessageSquare}
                title="No conversations yet"
                description="Start a new conversation to talk to the LUMI assistant."
              />
            </div>
          )}
          {!listLoading &&
            !listError &&
            conversations.map((c) => (
              <div
                key={c.conversationId}
                className={`lumi-chat__item ${activeId === c.conversationId ? 'is-active' : ''}`}
              >
                <button className="lumi-chat__item-main" onClick={() => selectConversation(c.conversationId)}>
                  <span className="lumi-chat__item-title">{c.title || 'Untitled conversation'}</span>
                  <span className="lumi-muted" style={{ fontSize: 11.5 }}>
                    {c.messageCount ?? 0} messages · {formatDateTime(c.lastMessageAt || c.createdAt)}
                  </span>
                </button>
                <div className="lumi-chat__item-actions">
                  <button
                    className="lumi-icon-btn"
                    title={c.saved ? 'Unsave' : 'Save'}
                    onClick={() => handleToggle(c, 'saved')}
                  >
                    <Star size={14} fill={c.saved ? 'currentColor' : 'none'} />
                  </button>
                  <button
                    className="lumi-icon-btn"
                    title={c.archived ? 'Restore' : 'Archive'}
                    onClick={() => handleToggle(c, 'archived')}
                  >
                    <Archive size={14} />
                  </button>
                  <button
                    className="lumi-icon-btn lumi-icon-btn--danger"
                    title="Delete"
                    onClick={() => handleDelete(c.conversationId)}
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>
            ))}
        </Card>

        <Card className="lumi-chat__thread">
          {!activeId ? (
            <EmptyState
              icon={Bot}
              title="Select or start a conversation"
              description="Your messages and the assistant's replies will appear here."
            />
          ) : (
            <>
              <div className="lumi-chat__thread-head">
                <div>
                  <h3 style={{ margin: 0 }}>{active?.title || 'Conversation'}</h3>
                  <span className="lumi-muted" style={{ fontSize: 12 }}>
                    Session {active?.sessionId}
                  </span>
                </div>
                {active?.archived && <Badge tone="warning">Archived</Badge>}
              </div>

              <div className="lumi-chat__messages">
                {msgLoading && (
                  <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                    <Spinner /> <span className="lumi-muted">Loading messages…</span>
                  </div>
                )}
                {msgError && <ErrorState message={msgError} onRetry={() => loadMessages(activeId)} />}
                {!msgLoading && !msgError && messages.length === 0 && (
                  <EmptyState
                    icon={MessageSquare}
                    title="No messages yet"
                    description="Send the first message to start the conversation."
                  />
                )}
                {!msgLoading &&
                  !msgError &&
                  messages.map((m) => (
                    <div
                      key={m.messageId}
                      className={`lumi-bubble ${m.sender === 'USER' ? 'lumi-bubble--user' : 'lumi-bubble--assistant'}`}
                    >
                      <div className="lumi-bubble__meta">
                        {m.sender === 'USER' ? 'You' : 'LUMI'} · {formatDateTime(m.createdAt)}
                        {m.fallback && (
                          <Badge tone="warning" className="lumi-bubble__badge">
                            fallback
                          </Badge>
                        )}
                      </div>
                      <div className="lumi-bubble__text">{m.content}</div>
                    </div>
                  ))}
                <div ref={bottomRef} />
              </div>

              <form className="lumi-chat__composer" onSubmit={handleSend}>
                <textarea
                  className="lumi-textarea"
                  rows={2}
                  placeholder="Type your message…"
                  value={draft}
                  onChange={(e) => setDraft(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' && !e.shiftKey) {
                      e.preventDefault();
                      handleSend(e);
                    }
                  }}
                />
                <Button type="submit" loading={sending} disabled={!draft.trim()}>
                  <Send size={15} /> Send
                </Button>
              </form>
            </>
          )}
        </Card>
      </div>
    </>
  );
}
