import { useCallback, useEffect, useRef, useState } from 'react';
import { MessageSquare, Plus, Send, Trash2, Star, Archive, Bot, Sparkles } from 'lucide-react';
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

const DOMAINS = [
  { value: 'CITIZEN_SERVICES', label: 'Citizen Services' },
  { value: 'UNIVERSITY_SERVICES', label: 'University Services' },
  { value: 'IT_SUPPORT', label: 'IT Support' },
  { value: 'BANKING_PAYMENTS', label: 'Banking & Payments' },
];

const SUGGESTED_QUESTIONS = {
  CITIZEN_SERVICES: [
    'How can I apply for a domicile certificate?',
    'What documents are required for a domicile?',
    'How can I apply for a CNIC?',
    'How can I renew my CNIC?',
    'How do I apply for a passport?',
    'What documents are needed for a passport?',
    'How can I apply for a driving licence?',
    'How can I renew my driving licence?',
    'Where can I register a complaint?',
    'How can I obtain a birth certificate?',
    'How can I check my application status?',
    'Where can I find my nearest government service office?',
  ],
  UNIVERSITY_SERVICES: [
    'Help me create a weekly study timetable.',
    'How can I prepare for semester exams?',
    'How can I improve my time management?',
    'How should I prepare for an assignment?',
    'How can I improve my programming skills?',
    'What are some effective study techniques?',
    'How can I prepare for a presentation?',
    'How do I choose a suitable career?',
    'How can I prepare for a job interview?',
    'What should I include in my CV?',
    'How can I improve my concentration?',
    'How can I manage multiple deadlines?',
  ],
  IT_SUPPORT: [
    'My laptop is not turning on.',
    'My Wi-Fi keeps disconnecting.',
    'My computer is running slowly.',
    'How do I update Windows?',
    'My printer is not responding.',
    'My keyboard is not working.',
    'My phone battery drains quickly.',
    'How can I free up storage?',
    'My application keeps crashing.',
    'How can I protect my computer from viruses?',
    'My internet connection is very slow.',
    'How can I take a screenshot?',
  ],
  BANKING_PAYMENTS: [
    'How can I check my bank account balance safely?',
    'How can I download my bank statement?',
    'What is mobile banking?',
    'What is internet banking?',
    'How can I make an online payment safely?',
    'What should I do if an ATM retains my card?',
    'How can I recognize online payment scams?',
    'What is a debit card?',
    'What is a credit card?',
    'How can I create a monthly budget?',
    'What is the difference between saving and investing?',
    'How can I protect my banking information?',
  ],
};

export default function AssistantPage() {
  const [conversations, setConversations] = useState([]);
  const [selectedDomain, setSelectedDomain] = useState('IT_SUPPORT');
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
      const created = await conversationApi.create(undefined, selectedDomain);
      setConversations((c) => [created, ...c]);
      setActiveId(created.conversationId);
      setMessages([]);
      setDraft('');
      setMsgError('');
    } catch (err) {
      setActionError(err.message || 'Unable to start a new conversation.');
    }
  };

  const handleSuggestedQuestion = async (question) => {
    setActionError('');
    setDraft(question);

    const activeConversation = conversations.find(
      (c) => c.conversationId === activeId
    );

    if (activeConversation?.domain === selectedDomain) {
      return;
    }

    try {
      const created = await conversationApi.create(undefined, selectedDomain);
      setConversations((list) => [created, ...list]);
      setActiveId(created.conversationId);
      setMessages([]);
      setMsgError('');
    } catch (err) {
      setActionError(err.message || 'Unable to start a conversation.');
      setDraft('');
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
  const activeDomain = DOMAINS.find((d) => d.value === active?.domain);
  const suggestedQuestions = SUGGESTED_QUESTIONS[selectedDomain] || [];

  return (
    <>
      <PageHeader
        title="AI Assistant"
        subtitle="Choose a service domain and ask LUMI for assistance."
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

      <Card className="lumi-field" style={{ marginBottom: 16 }}>
        <label htmlFor="assistant-domain" className="lumi-label">
          Choose your service domain
        </label>
        <select
          id="assistant-domain"
          className="lumi-input"
          value={selectedDomain}
          onChange={(e) => setSelectedDomain(e.target.value)}
          style={{ maxWidth: 420 }}
        >
          {DOMAINS.map((domain) => (
            <option key={domain.value} value={domain.value}>
              {domain.label}
            </option>
          ))}
        </select>
        <p className="lumi-muted" style={{ fontSize: 12, marginBottom: 0 }}>
          Your selection will apply to the next new conversation.
          Existing conversations keep their original domain.
        </p>
      </Card>

      <Card className="lumi-field" style={{ marginBottom: 16 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 9, marginBottom: 8 }}>
          <Sparkles size={19} color="#8B5CF6" />
          <h3 style={{ margin: 0 }}>Suggested Questions</h3>
          <Badge tone="info">{suggestedQuestions.length} examples</Badge>
        </div>
        <p className="lumi-muted" style={{ fontSize: 13, marginBottom: 14 }}>
          Choose a sample question to get started with {DOMAINS.find((d) => d.value === selectedDomain)?.label}.
        </p>
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
            gap: 9,
          }}
        >
          {suggestedQuestions.map((question, index) => (
            <button
              key={`${selectedDomain}-${index}`}
              type="button"
              onClick={() => handleSuggestedQuestion(question)}
              style={{
                textAlign: 'left',
                padding: '11px 13px',
                border: '1px solid #E5DDF7',
                borderRadius: 11,
                background: '#FAF8FF',
                color: '#40345F',
                cursor: 'pointer',
                fontSize: 12.5,
                lineHeight: 1.5,
                transition: 'background 0.2s, border-color 0.2s',
              }}
              onMouseEnter={(e) => {
                e.currentTarget.style.background = '#F1EAFF';
                e.currentTarget.style.borderColor = '#A78BFA';
              }}
              onMouseLeave={(e) => {
                e.currentTarget.style.background = '#FAF8FF';
                e.currentTarget.style.borderColor = '#E5DDF7';
              }}
            >
              {index + 1}. {question}
            </button>
          ))}
        </div>
        <p className="lumi-muted" style={{ fontSize: 11.5, marginTop: 13, marginBottom: 0 }}>
          These are example prompts. Responses depend on the live assistant service and its configuration.
        </p>
      </Card>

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
            conversations.map((c) => {
              const domainLabel =
                DOMAINS.find((d) => d.value === c.domain)?.label || 'IT Support';

              return (
                <div
                  key={c.conversationId}
                  className={`lumi-chat__item ${activeId === c.conversationId ? 'is-active' : ''}`}
                >
                  <button
                    className="lumi-chat__item-main"
                    onClick={() => selectConversation(c.conversationId)}
                  >
                    <span className="lumi-chat__item-title">
                      {c.title || 'Untitled conversation'}
                    </span>
                    <span className="lumi-muted" style={{ fontSize: 11.5 }}>
                      {domainLabel} · {c.messageCount ?? 0} messages ·{' '}
                      {formatDateTime(c.lastMessageAt || c.createdAt)}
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
              );
            })}
        </Card>

        <Card className="lumi-chat__thread">
          {!activeId ? (
            <EmptyState
              icon={Bot}
              title="Select or start a conversation"
              description="Choose a suggested question or start a new conversation."
            />
          ) : (
            <>
              <div className="lumi-chat__thread-head">
                <div>
                  <h3 style={{ margin: 0 }}>{active?.title || 'Conversation'}</h3>
                  <span className="lumi-muted" style={{ fontSize: 12 }}>
                    {activeDomain?.label || 'IT Support'} · Session {active?.sessionId}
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

                {msgError && (
                  <ErrorState message={msgError} onRetry={() => loadMessages(activeId)} />
                )}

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
                <Button type="submit" loading={sending} disabled={!draft.trim() || !activeId}>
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
