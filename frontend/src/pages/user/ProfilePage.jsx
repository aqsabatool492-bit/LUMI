
import { useEffect, useState } from 'react';
import { Eye, EyeOff } from 'lucide-react';
import PageHeader from '../../components/ui/PageHeader';
import Card from '../../components/ui/Card';
import Field from '../../components/ui/Field';
import Button from '../../components/ui/Button';
import Alert from '../../components/ui/Alert';
import Spinner from '../../components/ui/Spinner';
import { userApi } from '../../services/authApi';
import { useAuth } from '../../contexts/AuthContext';

export default function ProfilePage() {
  const { user, refreshProfile } = useAuth();
  const [form, setForm] = useState({ fullName: '', phone: '', bio: '', avatarUrl: '' });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const me = await userApi.me();
        if (!cancelled) {
          setForm({
            fullName: me.fullName || '',
            phone: me.phone || '',
            bio: me.bio || '',
            avatarUrl: me.avatarUrl || '',
          });
        }
      } catch (err) {
        if (!cancelled) setError(err.message || 'Unable to load your profile.');
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setFieldErrors({});
    setSaving(true);
    try {
      await userApi.updateProfile({
        fullName: form.fullName.trim(),
        phone: form.phone.trim() || null,
        bio: form.bio.trim() || null,
        avatarUrl: form.avatarUrl.trim() || null,
      });
      await refreshProfile();
      setSuccess('Profile updated.');
    } catch (err) {
      setError(err.message || 'Unable to update your profile.');
      if (err.fieldErrors) setFieldErrors(err.fieldErrors);
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader title="Profile" subtitle="Your account details" />
      <Card style={{ maxWidth: 620, marginBottom: 18 }}>
        {loading ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <Spinner /> <span className="lumi-muted">Loading your profile…</span>
          </div>
        ) : (
          <>
            {error && (
              <Alert variant="error" className="lumi-field">{error}</Alert>
            )}
            {success && (
              <Alert variant="success" className="lumi-field">{success}</Alert>
            )}
            <form onSubmit={handleSubmit} noValidate>
              <Field label="Email">
                <input className="lumi-input" value={user?.email || ''} disabled />
              </Field>
              <Field label="Full name" htmlFor="profile-name" error={fieldErrors.fullName}>
                <input
                  id="profile-name"
                  className={`lumi-input ${fieldErrors.fullName ? 'is-invalid' : ''}`}
                  value={form.fullName}
                  onChange={update('fullName')}
                />
              </Field>
              <Field label="Phone" htmlFor="profile-phone" error={fieldErrors.phone}>
                <input
                  id="profile-phone"
                  className={`lumi-input ${fieldErrors.phone ? 'is-invalid' : ''}`}
                  value={form.phone}
                  onChange={update('phone')}
                />
              </Field>
              <Field label="Bio" htmlFor="profile-bio" error={fieldErrors.bio}>
                <textarea
                  id="profile-bio"
                  className={`lumi-textarea ${fieldErrors.bio ? 'is-invalid' : ''}`}
                  value={form.bio}
                  onChange={update('bio')}
                />
              </Field>
              <Field label="Avatar URL" htmlFor="profile-avatar" error={fieldErrors.avatarUrl}>
                <input
                  id="profile-avatar"
                  className={`lumi-input ${fieldErrors.avatarUrl ? 'is-invalid' : ''}`}
                  value={form.avatarUrl}
                  onChange={update('avatarUrl')}
                />
              </Field>
              <Button type="submit" loading={saving}>Save changes</Button>
            </form>
          </>
        )}
      </Card>

      <ChangePasswordCard />
    </>
  );
}

function PasswordInput({ id, value, onChange, autoComplete, invalid }) {
  const [visible, setVisible] = useState(false);

  return (
    <div style={{ position: 'relative' }}>
      <input
        id={id}
        type={visible ? 'text' : 'password'}
        autoComplete={autoComplete}
        className={`lumi-input ${invalid ? 'is-invalid' : ''}`}
        style={{ paddingRight: 46 }}
        value={value}
        onChange={onChange}
      />
      <button
        type="button"
        onClick={() => setVisible((v) => !v)}
        aria-label={visible ? 'Hide password' : 'Show password'}
        title={visible ? 'Hide password' : 'Show password'}
        style={{
          position: 'absolute',
          right: 10,
          top: '50%',
          transform: 'translateY(-50%)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          border: 'none',
          background: 'transparent',
          color: 'var(--text-muted, #6b7280)',
          cursor: 'pointer',
          padding: 5,
        }}
      >
        {visible ? <EyeOff size={18} /> : <Eye size={18} />}
      </button>
    </div>
  );
}

function ChangePasswordCard() {
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirm: '' });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setFieldErrors({});

    if (!form.currentPassword || !form.newPassword) {
      setFieldErrors({
        currentPassword: form.currentPassword ? undefined : 'Current password is required',
        newPassword: form.newPassword ? undefined : 'New password is required',
      });
      return;
    }

    if (form.newPassword !== form.confirm) {
      setFieldErrors({ confirm: 'Passwords do not match' });
      return;
    }

    setSaving(true);
    try {
      await userApi.changePassword(form.currentPassword, form.newPassword);
      setForm({ currentPassword: '', newPassword: '', confirm: '' });
      setSuccess('Password changed.');
    } catch (err) {
      setError(err.message || 'Unable to change your password.');
      if (err.fieldErrors) setFieldErrors(err.fieldErrors);
    } finally {
      setSaving(false);
    }
  };

  return (
    <Card style={{ maxWidth: 620 }}>
      <h3 style={{ marginTop: 0 }}>Change password</h3>

      {error && <Alert variant="error" className="lumi-field">{error}</Alert>}
      {success && <Alert variant="success" className="lumi-field">{success}</Alert>}

      <form onSubmit={submit} noValidate>
        <Field label="Current password" htmlFor="pw-current" error={fieldErrors.currentPassword}>
          <PasswordInput
            id="pw-current"
            autoComplete="current-password"
            value={form.currentPassword}
            onChange={update('currentPassword')}
            invalid={fieldErrors.currentPassword}
          />
        </Field>

        <Field label="New password" htmlFor="pw-new" error={fieldErrors.newPassword}>
          <PasswordInput
            id="pw-new"
            autoComplete="new-password"
            value={form.newPassword}
            onChange={update('newPassword')}
            invalid={fieldErrors.newPassword}
          />
        </Field>

        <Field label="Confirm new password" htmlFor="pw-confirm" error={fieldErrors.confirm}>
          <PasswordInput
            id="pw-confirm"
            autoComplete="new-password"
            value={form.confirm}
            onChange={update('confirm')}
            invalid={fieldErrors.confirm}
          />
        </Field>

        <Button type="submit" loading={saving}>Change password</Button>
      </form>
    </Card>
  );
}
