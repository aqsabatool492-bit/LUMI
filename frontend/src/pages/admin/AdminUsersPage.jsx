import { useEffect, useState } from 'react';
import { Search, ShieldCheck, UserCheck, UserX, Users } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Button from '../../components/ui/Button';
import Spinner from '../../components/ui/Spinner';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import Pagination from '../../components/ui/Pagination';
import { adminUserApi } from '../../services/adminApi';
import { formatDateTime } from '../../utils/format';

export default function AdminUsersPage() {
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [appliedQuery, setAppliedQuery] = useState('');
  const [activeFilter, setActiveFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busyId, setBusyId] = useState(null);
  const [selected, setSelected] = useState(null);

  async function load() {
    setLoading(true);
    setError('');
    try {
      const res = await adminUserApi.search({
        q: appliedQuery || undefined,
        active: activeFilter === '' ? undefined : activeFilter === 'true',
        page,
        size: 15,
      });
      setData(res);
    } catch (err) {
      setError(err.message || 'Unable to load users.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); /* eslint-disable-next-line */ }, [appliedQuery, activeFilter, page]);

  async function toggleActive(user) {
    setBusyId(user.userId);
    setNotice('');
    try {
      await adminUserApi.setActive(user.userId, !user.active);
      setNotice(`${user.fullName} is now ${user.active ? 'deactivated' : 'active'}.`);
      await load();
    } catch (err) {
      setError(err.message || 'Unable to update account status.');
    } finally {
      setBusyId(null);
    }
  }

  async function toggleRole(user, role) {
    setBusyId(user.userId);
    setNotice('');
    try {
      if (user.roles?.includes(role)) {
        await adminUserApi.removeRole(user.userId, role);
        setNotice(`Removed ${role} from ${user.fullName}.`);
      } else {
        await adminUserApi.assignRole(user.userId, role);
        setNotice(`Assigned ${role} to ${user.fullName}.`);
      }
      await load();
    } catch (err) {
      setError(err.message || 'Unable to change role.');
    } finally {
      setBusyId(null);
    }
  }

  return (
    <>
      <PageHeader
        title="User Management"
        subtitle="Search users, manage account status and roles. Administrator protections are enforced by the backend."
      />

      {notice && <Alert variant="success" className="lumi-field">{notice}</Alert>}
      {error && <Alert variant="error" className="lumi-field">{error}</Alert>}

      <Card style={{ marginBottom: 18 }}>
        <form
          className="lumi-filter-row"
          onSubmit={(e) => { e.preventDefault(); setPage(0); setAppliedQuery(query.trim()); }}
        >
          <div style={{ position: 'relative', flex: 1, minWidth: 220 }}>
            <Search size={15} style={{ position: 'absolute', left: 12, top: '50%', transform: 'translateY(-50%)', color: 'var(--lumi-muted)' }} />
            <input
              className="lumi-input"
              style={{ paddingLeft: 34 }}
              placeholder="Search by name or email…"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>
          <select
            className="lumi-select"
            value={activeFilter}
            onChange={(e) => { setPage(0); setActiveFilter(e.target.value); }}
          >
            <option value="">All accounts</option>
            <option value="true">Active</option>
            <option value="false">Inactive</option>
          </select>
          <Button type="submit">Search</Button>
        </form>
      </Card>

      {loading && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: 20 }}>
          <Spinner /> <span className="lumi-muted">Loading users…</span>
        </div>
      )}

      {!loading && error && !data && (
        <Card><ErrorState message={error} onRetry={load} /></Card>
      )}

      {!loading && data && data.content.length === 0 && (
        <Card>
          <EmptyState icon={Users} title="No users found" description="Try a different search or filter." />
        </Card>
      )}

      {!loading && data && data.content.length > 0 && (
        <>
          <Card>
            <div className="lumi-table-wrap">
              <table className="lumi-table">
                <thead>
                  <tr>
                    <th>User</th>
                    <th>Roles</th>
                    <th>Status</th>
                    <th>Last login</th>
                    <th style={{ textAlign: 'right' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((u) => (
                    <tr key={u.userId} className="lumi-table__row">
                      <td>
                        <div style={{ fontWeight: 600 }}>{u.fullName}</div>
                        <div className="lumi-muted" style={{ fontSize: 12.5 }}>{u.email}</div>
                      </td>
                      <td>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {(u.roles || []).map((r) => (
                            <Badge key={r} tone={r === 'ADMIN' ? 'indigo' : 'default'}>{r}</Badge>
                          ))}
                        </div>
                      </td>
                      <td>
                        <Badge tone={u.active ? 'success' : 'danger'}>
                          {u.active ? 'Active' : 'Inactive'}
                        </Badge>
                      </td>
                      <td className="lumi-muted" style={{ fontSize: 12.5 }}>
                        {u.lastLoginAt ? formatDateTime(u.lastLoginAt) : '—'}
                      </td>
                      <td style={{ textAlign: 'right' }}>
                        <div style={{ display: 'inline-flex', gap: 6, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
                          <Button
                            size="sm"
                            variant="secondary"
                            loading={busyId === u.userId}
                            onClick={() => toggleActive(u)}
                          >
                            {u.active ? <UserX size={14} /> : <UserCheck size={14} />}
                            {u.active ? 'Deactivate' : 'Activate'}
                          </Button>
                          <Button
                            size="sm"
                            variant="ghost"
                            loading={busyId === u.userId}
                            onClick={() => toggleRole(u, 'ADMIN')}
                          >
                            <ShieldCheck size={14} />
                            {u.roles?.includes('ADMIN') ? 'Remove admin' : 'Make admin'}
                          </Button>
                          <Button size="sm" variant="ghost" onClick={() => setSelected(u)}>
                            Details
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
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
          <div className="lumi-card" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 520, width: '100%' }}>
            <h2>{selected.fullName}</h2>
            <p className="lumi-muted" style={{ fontSize: 13 }}>{selected.email}</p>
            <div className="lumi-divider" />
            <div className="lumi-kv"><span>User ID</span><span>{selected.userId}</span></div>
            <div className="lumi-kv"><span>Phone</span><span>{selected.phone || '—'}</span></div>
            <div className="lumi-kv"><span>Active</span><span>{selected.active ? 'Yes' : 'No'}</span></div>
            <div className="lumi-kv"><span>Email verified</span><span>{selected.emailVerified ? 'Yes' : 'No'}</span></div>
            <div className="lumi-kv"><span>Created</span><span>{formatDateTime(selected.createdAt)}</span></div>
            <div className="lumi-kv"><span>Last login</span><span>{selected.lastLoginAt ? formatDateTime(selected.lastLoginAt) : '—'}</span></div>
            <div className="lumi-kv"><span>Roles</span><span>{(selected.roles || []).join(', ') || '—'}</span></div>
            <div style={{ marginTop: 18, display: 'flex', justifyContent: 'flex-end' }}>
              <Button variant="secondary" onClick={() => setSelected(null)}>Close</Button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
