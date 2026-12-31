import { useEffect, useMemo, useState } from 'react';
import { LifeBuoy, Search, Star, ChevronDown, ChevronUp } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Button from '../../components/ui/Button';
import Spinner from '../../components/ui/Spinner';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import Pagination from '../../components/ui/Pagination';
import { catalogueApi } from '../../services/catalogueApi';

const AVAILABILITY_TONE = { AVAILABLE: 'success', LIMITED: 'warning', UNAVAILABLE: 'danger' };

export default function ServicesPage() {
  const [categories, setCategories] = useState([]);
  const [featured, setFeatured] = useState([]);
  const [services, setServices] = useState(null);
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [categoryId, setCategoryId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selected, setSelected] = useState(null);
  const [faqs, setFaqs] = useState([]);
  const [faqLoading, setFaqLoading] = useState(false);
  const [openFaq, setOpenFaq] = useState(null);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const [cats, feat] = await Promise.all([
          catalogueApi.categories(),
          catalogueApi.featured(),
        ]);
        if (cancelled) return;
        setCategories(cats || []);
        setFeatured(feat || []);
      } catch {
        /* non-fatal: the list below still loads */
      }
    })();
    return () => { cancelled = true; };
  }, []);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError('');
    (async () => {
      try {
        const data = await catalogueApi.services({
          q: appliedQuery || undefined,
          categoryId: categoryId ?? undefined,
          page,
          size: 12,
        });
        if (!cancelled) setServices(data);
      } catch (err) {
        if (!cancelled) setError(err.message || 'Unable to load services.');
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => { cancelled = true; };
  }, [appliedQuery, categoryId, page]);

  const categoryName = useMemo(() => {
    const map = new Map(categories.map((c) => [c.categoryId, c.name]));
    return (id) => map.get(id) || '';
  }, [categories]);

  function submitSearch(e) {
    e.preventDefault();
    setPage(0);
    setAppliedQuery(query.trim());
  }

  async function openService(service) {
    setSelected(service);
    setFaqs([]);
    setOpenFaq(null);
    setFaqLoading(true);
    try {
      const list = await catalogueApi.serviceFaqs(service.serviceId);
      setFaqs(list || []);
    } catch {
      setFaqs([]);
    } finally {
      setFaqLoading(false);
    }
  }

  return (
    <>
      <PageHeader
        title="Service Catalogue"
        subtitle="Browse the services LUMI can help you with, and find answers to common questions."
      />

      {featured.length > 0 && (
        <div style={{ marginBottom: 22 }}>
          <h3 style={{ marginBottom: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Star size={16} color="var(--lumi-indigo)" /> Featured services
          </h3>
          <div className="lumi-grid lumi-grid--3">
            {featured.map((s) => (
              <Card key={s.serviceId} hover onClick={() => openService(s)} style={{ cursor: 'pointer' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                  <h3>{s.name}</h3>
                  <Badge tone={AVAILABILITY_TONE[s.availability] || 'default'}>
                    {s.availability}
                  </Badge>
                </div>
                <p className="lumi-muted" style={{ fontSize: 13, marginTop: 6 }}>
                  {s.shortDesc || 'No description provided.'}
                </p>
                <div className="lumi-muted" style={{ fontSize: 12, marginTop: 10 }}>
                  {s.categoryName || categoryName(s.categoryId)}
                </div>
              </Card>
            ))}
          </div>
        </div>
      )}

      <Card style={{ marginBottom: 18 }}>
        <form onSubmit={submitSearch} className="lumi-filter-row">
          <div style={{ position: 'relative', flex: 1, minWidth: 220 }}>
            <Search
              size={15}
              style={{ position: 'absolute', left: 12, top: '50%', transform: 'translateY(-50%)', color: 'var(--lumi-muted)' }}
            />
            <input
              className="lumi-input"
              style={{ paddingLeft: 34 }}
              placeholder="Search services…"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>
          <select
            className="lumi-select"
            value={categoryId ?? ''}
            onChange={(e) => {
              setPage(0);
              setCategoryId(e.target.value ? Number(e.target.value) : null);
            }}
          >
            <option value="">All categories</option>
            {categories.map((c) => (
              <option key={c.categoryId} value={c.categoryId}>{c.name}</option>
            ))}
          </select>
          <Button type="submit">Search</Button>
        </form>
      </Card>

      {loading && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: 20 }}>
          <Spinner /> <span className="lumi-muted">Loading services…</span>
        </div>
      )}

      {!loading && error && (
        <Card><ErrorState message={error} onRetry={() => setAppliedQuery((q) => q)} /></Card>
      )}

      {!loading && !error && services && services.content.length === 0 && (
        <Card>
          <EmptyState
            icon={LifeBuoy}
            title="No services found"
            description="Try a different search term or category."
          />
        </Card>
      )}

      {!loading && !error && services && services.content.length > 0 && (
        <>
          <div className="lumi-grid lumi-grid--3">
            {services.content.map((s) => (
              <Card key={s.serviceId} hover onClick={() => openService(s)} style={{ cursor: 'pointer' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                  <h3>{s.name}</h3>
                  <Badge tone={AVAILABILITY_TONE[s.availability] || 'default'}>
                    {s.availability}
                  </Badge>
                </div>
                <p className="lumi-muted" style={{ fontSize: 13, marginTop: 6 }}>
                  {s.shortDesc || 'No description provided.'}
                </p>
                <div className="lumi-muted" style={{ fontSize: 12, marginTop: 10 }}>
                  {s.categoryName || categoryName(s.categoryId)}
                </div>
              </Card>
            ))}
          </div>
          <Pagination
            page={services.page}
            totalPages={services.totalPages}
            totalElements={services.totalElements}
            onChange={setPage}
          />
        </>
      )}

      {selected && (
        <div
          role="dialog"
          aria-modal="true"
          onClick={() => setSelected(null)}
          style={{
            position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.45)',
            display: 'grid', placeItems: 'center', padding: 20, zIndex: 50,
          }}
        >
          <div
            className="lumi-card"
            onClick={(e) => e.stopPropagation()}
            style={{ maxWidth: 640, width: '100%', maxHeight: '85vh', overflowY: 'auto' }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12 }}>
              <h2>{selected.name}</h2>
              <Badge tone={AVAILABILITY_TONE[selected.availability] || 'default'}>
                {selected.availability}
              </Badge>
            </div>
            <p className="lumi-muted" style={{ fontSize: 13, marginTop: 4 }}>
              {selected.categoryName || categoryName(selected.categoryId)}
            </p>
            <p style={{ marginTop: 14, fontSize: 14, lineHeight: 1.6 }}>
              {selected.description || selected.shortDesc || 'No description provided.'}
            </p>

            <div className="lumi-divider" />
            <h3 style={{ marginBottom: 8 }}>Frequently asked questions</h3>
            {faqLoading && (
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <Spinner /> <span className="lumi-muted">Loading FAQs…</span>
              </div>
            )}
            {!faqLoading && faqs.length === 0 && (
              <p className="lumi-muted" style={{ fontSize: 13 }}>
                No FAQs are published for this service yet.
              </p>
            )}
            {!faqLoading && faqs.map((f) => (
              <div key={f.faqId} style={{ borderBottom: '1px solid var(--lumi-border)', padding: '10px 0' }}>
                <button
                  className="lumi-btn lumi-btn--ghost lumi-btn--sm"
                  style={{ width: '100%', justifyContent: 'space-between' }}
                  onClick={() => setOpenFaq(openFaq === f.faqId ? null : f.faqId)}
                >
                  <span style={{ fontWeight: 600 }}>{f.question}</span>
                  {openFaq === f.faqId ? <ChevronUp size={15} /> : <ChevronDown size={15} />}
                </button>
                {openFaq === f.faqId && (
                  <p style={{ fontSize: 13.5, marginTop: 6, lineHeight: 1.6 }}>{f.answer}</p>
                )}
              </div>
            ))}

            <div style={{ marginTop: 18, display: 'flex', justifyContent: 'flex-end' }}>
              <Button variant="secondary" onClick={() => setSelected(null)}>Close</Button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
