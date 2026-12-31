import { useEffect, useState } from 'react';
import { Plus, Pencil, Trash2, Megaphone, Layers, ListChecks, HelpCircle } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Button from '../../components/ui/Button';
import Field from '../../components/ui/Field';
import Spinner from '../../components/ui/Spinner';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import { adminCatalogueApi, adminAnnouncementApi } from '../../services/catalogueApi';
import { formatDateTime } from '../../utils/format';

const TABS = [
  { id: 'categories', label: 'Categories', icon: Layers },
  { id: 'services', label: 'Services', icon: ListChecks },
  { id: 'faqs', label: 'FAQs', icon: HelpCircle },
  { id: 'announcements', label: 'Announcements', icon: Megaphone },
];

const EMPTY_CATEGORY = { name: '', slug: '', description: '', icon: '', displayOrder: 0, active: true };
const EMPTY_SERVICE = {
  categoryId: '', name: '', slug: '', shortDesc: '', description: '', icon: '',
  availability: 'AVAILABLE', active: true, featured: false,
};
const EMPTY_FAQ = { serviceId: '', question: '', answer: '', displayOrder: 0, published: true };
const EMPTY_ANNOUNCEMENT = { title: '', body: '', audience: 'ALL', published: false, expiresAt: '' };

export default function AdminContentPage() {
  const [tab, setTab] = useState('categories');
  const [categories, setCategories] = useState([]);
  const [services, setServices] = useState([]);
  const [faqs, setFaqs] = useState([]);
  const [announcements, setAnnouncements] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [editing, setEditing] = useState(null); // { kind, id, values }
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  async function loadAll() {
    setLoading(true);
    setError('');
    try {
      const [c, s, f, a] = await Promise.all([
        adminCatalogueApi.categories(),
        adminCatalogueApi.services(),
        adminCatalogueApi.faqs(),
        adminAnnouncementApi.list(),
      ]);
      setCategories(c || []);
      setServices(s || []);
      setFaqs(f || []);
      setAnnouncements(a || []);
    } catch (err) {
      setError(err.message || 'Unable to load content.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { loadAll(); }, []);

  function openEditor(kind, item) {
    setFormError('');
    if (kind === 'category') {
      setEditing({ kind, id: item?.categoryId ?? null, values: item ? { ...EMPTY_CATEGORY, ...item } : { ...EMPTY_CATEGORY } });
    } else if (kind === 'service') {
      setEditing({
        kind, id: item?.serviceId ?? null,
        values: item ? { ...EMPTY_SERVICE, ...item, categoryId: item.categoryId ?? '' } : { ...EMPTY_SERVICE },
      });
    } else if (kind === 'faq') {
      setEditing({
        kind, id: item?.faqId ?? null,
        values: item ? { ...EMPTY_FAQ, ...item, serviceId: item.serviceId ?? '' } : { ...EMPTY_FAQ },
      });
    } else {
      setEditing({
        kind, id: item?.announcementId ?? null,
        values: item
          ? { ...EMPTY_ANNOUNCEMENT, ...item, expiresAt: item.expiresAt ? item.expiresAt.slice(0, 16) : '' }
          : { ...EMPTY_ANNOUNCEMENT },
      });
    }
  }

  function setField(name, value) {
    setEditing((e) => ({ ...e, values: { ...e.values, [name]: value } }));
  }

  async function save(e) {
    e.preventDefault();
    setSaving(true);
    setFormError('');
    const { kind, id, values } = editing;
    try {
      if (kind === 'category') {
        const payload = {
          name: values.name, slug: values.slug, description: values.description || null,
          icon: values.icon || null, displayOrder: Number(values.displayOrder) || 0, active: Boolean(values.active),
        };
        if (id) await adminCatalogueApi.updateCategory(id, payload);
        else await adminCatalogueApi.createCategory(payload);
      } else if (kind === 'service') {
        const payload = {
          categoryId: Number(values.categoryId), name: values.name, slug: values.slug,
          shortDesc: values.shortDesc || null, description: values.description || null,
          icon: values.icon || null, availability: values.availability,
          active: Boolean(values.active), featured: Boolean(values.featured),
        };
        if (id) await adminCatalogueApi.updateService(id, payload);
        else await adminCatalogueApi.createService(payload);
      } else if (kind === 'faq') {
        const payload = {
          serviceId: values.serviceId ? Number(values.serviceId) : null,
          question: values.question, answer: values.answer,
          displayOrder: Number(values.displayOrder) || 0, published: Boolean(values.published),
        };
        if (id) await adminCatalogueApi.updateFaq(id, payload);
        else await adminCatalogueApi.createFaq(payload);
      } else {
        const payload = {
          title: values.title, body: values.body, audience: values.audience,
          published: Boolean(values.published),
          expiresAt: values.expiresAt ? new Date(values.expiresAt).toISOString().slice(0, 19) : null,
        };
        if (id) await adminAnnouncementApi.update(id, payload);
        else await adminAnnouncementApi.create(payload);
      }
      setEditing(null);
      setNotice('Saved successfully.');
      await loadAll();
    } catch (err) {
      setFormError(err.message || 'Unable to save.');
    } finally {
      setSaving(false);
    }
  }

  async function remove(kind, id, label) {
    if (!window.confirm(`Delete ${label}? This cannot be undone.`)) return;
    setNotice('');
    try {
      if (kind === 'category') await adminCatalogueApi.deleteCategory(id);
      else if (kind === 'service') await adminCatalogueApi.deleteService(id);
      else if (kind === 'faq') await adminCatalogueApi.deleteFaq(id);
      else await adminAnnouncementApi.remove(id);
      setNotice('Deleted.');
      await loadAll();
    } catch (err) {
      setError(err.message || 'Unable to delete.');
    }
  }

  async function togglePublish(kind, item) {
    try {
      if (kind === 'service') await adminCatalogueApi.publishService(item.serviceId, !item.active);
      else if (kind === 'faq') await adminCatalogueApi.publishFaq(item.faqId, !item.published);
      else await adminAnnouncementApi.publish(item.announcementId, !item.published);
      await loadAll();
    } catch (err) {
      setError(err.message || 'Unable to update publish state.');
    }
  }

  const serviceName = (id) => services.find((s) => s.serviceId === id)?.name || '—';

  return (
    <>
      <PageHeader
        title="Content & Service Management"
        subtitle="Manage categories, services, FAQs and announcements."
      />

      {notice && <Alert variant="success" className="lumi-field">{notice}</Alert>}
      {error && <Alert variant="error" className="lumi-field">{error}</Alert>}

      <div className="lumi-tabs" style={{ marginBottom: 16 }}>
        {TABS.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            className={`lumi-tab ${tab === id ? 'lumi-tab--active' : ''}`}
            onClick={() => setTab(id)}
          >
            <Icon size={15} /> {label}
          </button>
        ))}
      </div>

      {loading && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: 20 }}>
          <Spinner /> <span className="lumi-muted">Loading content…</span>
        </div>
      )}

      {!loading && error && categories.length === 0 && (
        <Card><ErrorState message={error} onRetry={loadAll} /></Card>
      )}

      {!loading && tab === 'categories' && (
        <Card>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
            <h3>Categories</h3>
            <Button size="sm" onClick={() => openEditor('category')}><Plus size={14} /> New category</Button>
          </div>
          {categories.length === 0 ? (
            <EmptyState icon={Layers} title="No categories" description="Create the first service category." />
          ) : (
            <div className="lumi-table-wrap">
              <table className="lumi-table">
                <thead><tr><th>Name</th><th>Slug</th><th>Order</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {categories.map((c) => (
                    <tr key={c.categoryId} className="lumi-table__row">
                      <td style={{ fontWeight: 600 }}>{c.name}</td>
                      <td className="lumi-mono">{c.slug}</td>
                      <td>{c.displayOrder}</td>
                      <td><Badge tone={c.active ? 'success' : 'default'}>{c.active ? 'Active' : 'Hidden'}</Badge></td>
                      <td style={{ textAlign: 'right' }}>
                        <Button size="sm" variant="ghost" onClick={() => openEditor('category', c)}><Pencil size={14} /></Button>
                        <Button size="sm" variant="ghost" onClick={() => remove('category', c.categoryId, `category "${c.name}"`)}><Trash2 size={14} /></Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      {!loading && tab === 'services' && (
        <Card>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
            <h3>Services</h3>
            <Button size="sm" onClick={() => openEditor('service')}><Plus size={14} /> New service</Button>
          </div>
          {services.length === 0 ? (
            <EmptyState icon={ListChecks} title="No services" description="Create the first service." />
          ) : (
            <div className="lumi-table-wrap">
              <table className="lumi-table">
                <thead><tr><th>Name</th><th>Category</th><th>Availability</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {services.map((s) => (
                    <tr key={s.serviceId} className="lumi-table__row">
                      <td>
                        <div style={{ fontWeight: 600 }}>{s.name}</div>
                        <div className="lumi-muted lumi-mono" style={{ fontSize: 12 }}>{s.slug}</div>
                      </td>
                      <td>{s.categoryName || '—'}</td>
                      <td><Badge tone={s.availability === 'AVAILABLE' ? 'success' : s.availability === 'LIMITED' ? 'warning' : 'danger'}>{s.availability}</Badge></td>
                      <td><Badge tone={s.active ? 'success' : 'default'}>{s.active ? 'Published' : 'Draft'}</Badge></td>
                      <td style={{ textAlign: 'right' }}>
                        <Button size="sm" variant="ghost" onClick={() => togglePublish('service', s)}>{s.active ? 'Unpublish' : 'Publish'}</Button>
                        <Button size="sm" variant="ghost" onClick={() => openEditor('service', s)}><Pencil size={14} /></Button>
                        <Button size="sm" variant="ghost" onClick={() => remove('service', s.serviceId, `service "${s.name}"`)}><Trash2 size={14} /></Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      {!loading && tab === 'faqs' && (
        <Card>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
            <h3>FAQs</h3>
            <Button size="sm" onClick={() => openEditor('faq')}><Plus size={14} /> New FAQ</Button>
          </div>
          {faqs.length === 0 ? (
            <EmptyState icon={HelpCircle} title="No FAQs" description="Add answers to common questions." />
          ) : (
            <div className="lumi-table-wrap">
              <table className="lumi-table">
                <thead><tr><th>Question</th><th>Service</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {faqs.map((f) => (
                    <tr key={f.faqId} className="lumi-table__row">
                      <td style={{ maxWidth: 420 }}>{f.question}</td>
                      <td>{f.serviceId ? serviceName(f.serviceId) : 'Global'}</td>
                      <td><Badge tone={f.published ? 'success' : 'default'}>{f.published ? 'Published' : 'Draft'}</Badge></td>
                      <td style={{ textAlign: 'right' }}>
                        <Button size="sm" variant="ghost" onClick={() => togglePublish('faq', f)}>{f.published ? 'Unpublish' : 'Publish'}</Button>
                        <Button size="sm" variant="ghost" onClick={() => openEditor('faq', f)}><Pencil size={14} /></Button>
                        <Button size="sm" variant="ghost" onClick={() => remove('faq', f.faqId, 'this FAQ')}><Trash2 size={14} /></Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      {!loading && tab === 'announcements' && (
        <Card>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
            <h3>Announcements</h3>
            <Button size="sm" onClick={() => openEditor('announcement')}><Plus size={14} /> New announcement</Button>
          </div>
          {announcements.length === 0 ? (
            <EmptyState icon={Megaphone} title="No announcements" description="Publish an announcement to users." />
          ) : (
            <div className="lumi-table-wrap">
              <table className="lumi-table">
                <thead><tr><th>Title</th><th>Audience</th><th>Status</th><th>Expires</th><th /></tr></thead>
                <tbody>
                  {announcements.map((a) => (
                    <tr key={a.announcementId} className="lumi-table__row">
                      <td style={{ fontWeight: 600 }}>{a.title}</td>
                      <td>{a.audience}</td>
                      <td><Badge tone={a.published ? 'success' : 'default'}>{a.published ? 'Published' : 'Draft'}</Badge></td>
                      <td className="lumi-muted" style={{ fontSize: 12.5 }}>{a.expiresAt ? formatDateTime(a.expiresAt) : '—'}</td>
                      <td style={{ textAlign: 'right' }}>
                        <Button size="sm" variant="ghost" onClick={() => togglePublish('announcement', a)}>{a.published ? 'Unpublish' : 'Publish'}</Button>
                        <Button size="sm" variant="ghost" onClick={() => openEditor('announcement', a)}><Pencil size={14} /></Button>
                        <Button size="sm" variant="ghost" onClick={() => remove('announcement', a.announcementId, `announcement "${a.title}"`)}><Trash2 size={14} /></Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      {editing && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => setEditing(null)}
          style={{
            position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.45)',
            display: 'grid', placeItems: 'center', padding: 20, zIndex: 50,
          }}
        >
          <form
            className="lumi-card"
            onClick={(e) => e.stopPropagation()}
            onSubmit={save}
            style={{ maxWidth: 560, width: '100%', maxHeight: '85vh', overflowY: 'auto' }}
          >
            <h2 style={{ marginBottom: 14 }}>
              {editing.id ? 'Edit' : 'New'} {editing.kind}
            </h2>
            {formError && <Alert variant="error" className="lumi-field">{formError}</Alert>}

            {editing.kind === 'category' && (
              <>
                <Field label="Name"><input className="lumi-input" value={editing.values.name} onChange={(e) => setField('name', e.target.value)} required /></Field>
                <Field label="Slug" hint="lowercase letters, digits and hyphens"><input className="lumi-input" value={editing.values.slug} onChange={(e) => setField('slug', e.target.value)} required /></Field>
                <Field label="Description"><textarea className="lumi-textarea" value={editing.values.description || ''} onChange={(e) => setField('description', e.target.value)} /></Field>
                <Field label="Icon"><input className="lumi-input" value={editing.values.icon || ''} onChange={(e) => setField('icon', e.target.value)} /></Field>
                <Field label="Display order"><input className="lumi-input" type="number" value={editing.values.displayOrder} onChange={(e) => setField('displayOrder', e.target.value)} /></Field>
                <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
                  <input type="checkbox" checked={Boolean(editing.values.active)} onChange={(e) => setField('active', e.target.checked)} /> Active
                </label>
              </>
            )}

            {editing.kind === 'service' && (
              <>
                <Field label="Category">
                  <select className="lumi-select" value={editing.values.categoryId} onChange={(e) => setField('categoryId', e.target.value)} required>
                    <option value="">Select a category…</option>
                    {categories.map((c) => <option key={c.categoryId} value={c.categoryId}>{c.name}</option>)}
                  </select>
                </Field>
                <Field label="Name"><input className="lumi-input" value={editing.values.name} onChange={(e) => setField('name', e.target.value)} required /></Field>
                <Field label="Slug"><input className="lumi-input" value={editing.values.slug} onChange={(e) => setField('slug', e.target.value)} required /></Field>
                <Field label="Short description"><input className="lumi-input" value={editing.values.shortDesc || ''} onChange={(e) => setField('shortDesc', e.target.value)} /></Field>
                <Field label="Description"><textarea className="lumi-textarea" value={editing.values.description || ''} onChange={(e) => setField('description', e.target.value)} /></Field>
                <Field label="Availability">
                  <select className="lumi-select" value={editing.values.availability} onChange={(e) => setField('availability', e.target.value)}>
                    <option value="AVAILABLE">AVAILABLE</option>
                    <option value="LIMITED">LIMITED</option>
                    <option value="UNAVAILABLE">UNAVAILABLE</option>
                  </select>
                </Field>
                <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 8 }}>
                  <input type="checkbox" checked={Boolean(editing.values.active)} onChange={(e) => setField('active', e.target.checked)} /> Published
                </label>
                <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
                  <input type="checkbox" checked={Boolean(editing.values.featured)} onChange={(e) => setField('featured', e.target.checked)} /> Featured
                </label>
              </>
            )}

            {editing.kind === 'faq' && (
              <>
                <Field label="Service (optional)">
                  <select className="lumi-select" value={editing.values.serviceId} onChange={(e) => setField('serviceId', e.target.value)}>
                    <option value="">Global FAQ</option>
                    {services.map((s) => <option key={s.serviceId} value={s.serviceId}>{s.name}</option>)}
                  </select>
                </Field>
                <Field label="Question"><input className="lumi-input" value={editing.values.question} onChange={(e) => setField('question', e.target.value)} required /></Field>
                <Field label="Answer"><textarea className="lumi-textarea" value={editing.values.answer} onChange={(e) => setField('answer', e.target.value)} required /></Field>
                <Field label="Display order"><input className="lumi-input" type="number" value={editing.values.displayOrder} onChange={(e) => setField('displayOrder', e.target.value)} /></Field>
                <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
                  <input type="checkbox" checked={Boolean(editing.values.published)} onChange={(e) => setField('published', e.target.checked)} /> Published
                </label>
              </>
            )}

            {editing.kind === 'announcement' && (
              <>
                <Field label="Title"><input className="lumi-input" value={editing.values.title} onChange={(e) => setField('title', e.target.value)} required /></Field>
                <Field label="Body"><textarea className="lumi-textarea" value={editing.values.body} onChange={(e) => setField('body', e.target.value)} required /></Field>
                <Field label="Audience">
                  <select className="lumi-select" value={editing.values.audience} onChange={(e) => setField('audience', e.target.value)}>
                    <option value="ALL">ALL</option>
                    <option value="USERS">USERS</option>
                    <option value="ADMINS">ADMINS</option>
                  </select>
                </Field>
                <Field label="Expires at (optional)"><input className="lumi-input" type="datetime-local" value={editing.values.expiresAt || ''} onChange={(e) => setField('expiresAt', e.target.value)} /></Field>
                <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
                  <input type="checkbox" checked={Boolean(editing.values.published)} onChange={(e) => setField('published', e.target.checked)} /> Published
                </label>
              </>
            )}

            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 8 }}>
              <Button variant="secondary" onClick={() => setEditing(null)}>Cancel</Button>
              <Button type="submit" loading={saving}>Save</Button>
            </div>
          </form>
        </div>
      )}
    </>
  );
}
