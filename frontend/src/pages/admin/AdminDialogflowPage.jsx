import { useEffect, useState } from 'react';
import { Bot, PlugZap, Save, Send, ShieldAlert } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Button from '../../components/ui/Button';
import Field from '../../components/ui/Field';
import Spinner from '../../components/ui/Spinner';
import ErrorState from '../../components/ui/ErrorState';
import { adminDialogflowApi } from '../../services/adminApi';
import { formatDateTime } from '../../utils/format';

export default function AdminDialogflowPage() {
  const [status, setStatus] = useState(null);
  const [settings, setSettings] = useState(null);
  const [intents, setIntents] = useState([]);
  const [entities, setEntities] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [saving, setSaving] = useState(false);
  const [testQuery, setTestQuery] = useState('support');
  const [testResult, setTestResult] = useState(null);
  const [testing, setTesting] = useState(false);

  async function load() {
    setLoading(true);
    setError('');
    try {
      const [st, se, it, en] = await Promise.all([
        adminDialogflowApi.status(),
        adminDialogflowApi.settings(),
        adminDialogflowApi.intents(),
        adminDialogflowApi.entities(),
      ]);
      setStatus(st);
      setSettings(se);
      setIntents(it?.items || []);
      setEntities(en?.items || []);
    } catch (err) {
      setError(err.message || 'Unable to load Dialogflow configuration.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, []);

  function setField(name, value) {
    setSettings((s) => ({ ...s, [name]: value }));
  }

  async function saveSettings(e) {
    e.preventDefault();
    setSaving(true);
    setNotice('');
    setError('');
    try {
      const updated = await adminDialogflowApi.updateSettings({
        projectId: settings.projectId || null,
        languageCode: settings.languageCode || null,
        credentialsPath: settings.credentialsPath || null,
        webhookEnabled: Boolean(settings.webhookEnabled),
        webhookUrl: settings.webhookUrl || null,
        fallbackMessage: settings.fallbackMessage || null,
        escalationEnabled: Boolean(settings.escalationEnabled),
        escalationMessage: settings.escalationMessage || null,
        contextLifespan: Number(settings.contextLifespan) || 0,
      });
      setSettings(updated);
      setNotice('Settings saved.');
      await load();
    } catch (err) {
      setError(err.message || 'Unable to save settings.');
    } finally {
      setSaving(false);
    }
  }

  async function runWebhookTest() {
    setTesting(true);
    setTestResult(null);
    try {
      const res = await adminDialogflowApi.testWebhook(testQuery);
      setTestResult(res);
    } catch (err) {
      setError(err.message || 'Webhook test failed.');
    } finally {
      setTesting(false);
    }
  }

  return (
    <>
      <PageHeader
        title="Dialogflow Management"
        subtitle="Inspect the Dialogflow ES integration, local intent/entity mirrors and webhook handler."
      />

      {notice && <Alert variant="success" className="lumi-field">{notice}</Alert>}
      {error && <Alert variant="error" className="lumi-field">{error}</Alert>}

      {loading && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: 20 }}>
          <Spinner /> <span className="lumi-muted">Loading Dialogflow status…</span>
        </div>
      )}

      {!loading && error && !status && (
        <Card><ErrorState message={error} onRetry={load} /></Card>
      )}

      {!loading && status && (
        <>
          <Card style={{ marginBottom: 18 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 12 }}>
              <PlugZap size={17} color="var(--lumi-indigo)" />
              <h3>Connection status</h3>
            </div>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 12 }}>
              <Badge tone={status.configured ? 'success' : 'warning'}>
                {status.configured ? 'Configured' : 'Not configured'}
              </Badge>
              <Badge tone={status.connectionStatus === 'CONNECTED' ? 'success' : status.connectionStatus === 'ERROR' ? 'danger' : 'default'}>
                Last recorded: {status.connectionStatus}
              </Badge>
              <Badge tone={status.webhookSecretConfigured ? 'success' : 'warning'}>
                Webhook secret {status.webhookSecretConfigured ? 'set' : 'missing'}
              </Badge>
            </div>
            <Alert variant="info">
              “Configured” means a project id is present. It does not mean a live Google Dialogflow
              call has been verified. No credentials or secret values are shown here.
            </Alert>
            <div className="lumi-kv" style={{ marginTop: 12 }}><span>Project ID</span><span>{status.projectId || '—'}</span></div>
            <div className="lumi-kv"><span>Language</span><span>{status.languageCode || '—'}</span></div>
            <div className="lumi-kv"><span>Last checked</span><span>{status.lastCheckedAt ? formatDateTime(status.lastCheckedAt) : '—'}</span></div>
            <div className="lumi-kv"><span>Intents (local)</span><span>{status.intentCount} ({status.localOnlyIntents} local-only)</span></div>
            <div className="lumi-kv"><span>Entities (local)</span><span>{status.entityCount} ({status.localOnlyEntities} local-only)</span></div>
          </Card>

          <Card style={{ marginBottom: 18 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 12 }}>
              <Bot size={17} color="var(--lumi-indigo)" />
              <h3>Settings</h3>
            </div>
            <form onSubmit={saveSettings}>
              <div className="lumi-grid lumi-grid--2">
                <Field label="Project ID"><input className="lumi-input" value={settings?.projectId || ''} onChange={(e) => setField('projectId', e.target.value)} /></Field>
                <Field label="Language code"><input className="lumi-input" value={settings?.languageCode || ''} onChange={(e) => setField('languageCode', e.target.value)} /></Field>
              </div>
              <Field label="Credentials path" hint="Server-side absolute path. Never paste credential contents.">
                <input className="lumi-input" value={settings?.credentialsPath || ''} onChange={(e) => setField('credentialsPath', e.target.value)} />
              </Field>
              <div className="lumi-grid lumi-grid--2">
                <Field label="Webhook URL"><input className="lumi-input" value={settings?.webhookUrl || ''} onChange={(e) => setField('webhookUrl', e.target.value)} /></Field>
                <Field label="Context lifespan"><input className="lumi-input" type="number" min="0" max="20" value={settings?.contextLifespan ?? 5} onChange={(e) => setField('contextLifespan', e.target.value)} /></Field>
              </div>
              <Field label="Fallback message"><textarea className="lumi-textarea" value={settings?.fallbackMessage || ''} onChange={(e) => setField('fallbackMessage', e.target.value)} /></Field>
              <Field label="Escalation message"><textarea className="lumi-textarea" value={settings?.escalationMessage || ''} onChange={(e) => setField('escalationMessage', e.target.value)} /></Field>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 8 }}>
                <input type="checkbox" checked={Boolean(settings?.webhookEnabled)} onChange={(e) => setField('webhookEnabled', e.target.checked)} /> Webhook enabled
              </label>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
                <input type="checkbox" checked={Boolean(settings?.escalationEnabled)} onChange={(e) => setField('escalationEnabled', e.target.checked)} /> Escalation enabled
              </label>
              <Button type="submit" loading={saving}><Save size={14} /> Save settings</Button>
            </form>
          </Card>

          <Card style={{ marginBottom: 18 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 12 }}>
              <Send size={17} color="var(--lumi-indigo)" />
              <h3>Webhook handler test</h3>
            </div>
            <Alert variant="info" className="lumi-field">
              This runs the local fulfillment handler only. It does not call Google Dialogflow.
            </Alert>
            <div className="lumi-filter-row">
              <input className="lumi-input" value={testQuery} onChange={(e) => setTestQuery(e.target.value)} placeholder="Query text" />
              <Button onClick={runWebhookTest} loading={testing}>Run test</Button>
            </div>
            {testResult && (
              <div className="lumi-feedback-response" style={{ marginTop: 12 }}>
                <strong>Fulfillment text:</strong> {testResult.fulfillmentText}
              </div>
            )}
          </Card>

          <Card style={{ marginBottom: 18 }}>
            <h3 style={{ marginBottom: 10 }}>Local intents</h3>
            <Alert variant="info" className="lumi-field">
              These are local database mirror rows. Remote Google Dialogflow intent editing is not performed.
            </Alert>
            {intents.length === 0 ? (
              <p className="lumi-muted" style={{ fontSize: 13 }}>No local intents recorded.</p>
            ) : (
              <div className="lumi-table-wrap">
                <table className="lumi-table">
                  <thead><tr><th>Display name</th><th>Sync status</th><th>Fallback</th></tr></thead>
                  <tbody>
                    {intents.map((i) => (
                      <tr key={i.intentId} className="lumi-table__row">
                        <td style={{ fontWeight: 600 }}>{i.displayName}</td>
                        <td><Badge tone={i.syncStatus === 'SYNCED' ? 'success' : 'default'}>{i.syncStatus}</Badge></td>
                        <td>{i.fallback ? 'Yes' : 'No'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Card>

          <Card>
            <h3 style={{ marginBottom: 10 }}>Local entities</h3>
            {entities.length === 0 ? (
              <p className="lumi-muted" style={{ fontSize: 13 }}>No local entities recorded.</p>
            ) : (
              <div className="lumi-table-wrap">
                <table className="lumi-table">
                  <thead><tr><th>Display name</th><th>Sync status</th></tr></thead>
                  <tbody>
                    {entities.map((e) => (
                      <tr key={e.entityId} className="lumi-table__row">
                        <td style={{ fontWeight: 600 }}>{e.displayName}</td>
                        <td><Badge tone={e.syncStatus === 'SYNCED' ? 'success' : 'default'}>{e.syncStatus}</Badge></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Card>
        </>
      )}
    </>
  );
}
