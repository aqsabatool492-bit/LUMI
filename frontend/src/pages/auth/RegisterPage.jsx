import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { UserPlus } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import Button from '../../components/ui/Button';
import Field from '../../components/ui/Field';
import Alert from '../../components/ui/Alert';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ fullName: '', email: '', password: '', phone: '' });
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    setSubmitting(true);
    try {
      await register({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
        phone: form.phone.trim() || undefined,
      });
      navigate('/app', { replace: true });
    } catch (err) {
      setError(err.message || 'Unable to create your account.');
      if (err.fieldErrors) setFieldErrors(err.fieldErrors);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="lumi-auth">
      <aside className="lumi-auth__aside">
        <div>
          <div className="lumi-sidebar__brand" style={{ padding: 0 }}>
            <span className="lumi-sidebar__brand-mark">L</span>
            <span>LUMI</span>
          </div>
          <h1 style={{ marginTop: 40 }}>One assistant. Every service.</h1>
          <p>
            Create your LUMI account to chat with the assistant, browse services, track support
            tickets and send feedback.
          </p>
        </div>
        <p style={{ fontSize: 12.5 }}>LUMI — Your Intelligent Multi-Service Assistant</p>
      </aside>

      <div className="lumi-auth__panel">
        <div className="lumi-auth__card">
          <h2>Create your account</h2>
          <p className="lumi-muted" style={{ marginTop: 4, marginBottom: 22 }}>
            It only takes a minute.
          </p>

          {error && (
            <Alert variant="error" className="lumi-field">
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <Field label="Full name" htmlFor="reg-name" error={fieldErrors.fullName}>
              <input
                id="reg-name"
                className={`lumi-input ${fieldErrors.fullName ? 'is-invalid' : ''}`}
                value={form.fullName}
                onChange={update('fullName')}
                autoComplete="name"
                placeholder="Your full name"
              />
            </Field>
            <Field label="Email" htmlFor="reg-email" error={fieldErrors.email}>
              <input
                id="reg-email"
                className={`lumi-input ${fieldErrors.email ? 'is-invalid' : ''}`}
                type="email"
                value={form.email}
                onChange={update('email')}
                autoComplete="email"
                placeholder="you@example.com"
              />
            </Field>
            <Field
              label="Password"
              htmlFor="reg-password"
              error={fieldErrors.password}
              hint="8–72 characters, at least one letter and one number."
            >
              <input
                id="reg-password"
                className={`lumi-input ${fieldErrors.password ? 'is-invalid' : ''}`}
                type="password"
                value={form.password}
                onChange={update('password')}
                autoComplete="new-password"
                placeholder="••••••••"
              />
            </Field>
            <Field label="Phone (optional)" htmlFor="reg-phone" error={fieldErrors.phone}>
              <input
                id="reg-phone"
                className={`lumi-input ${fieldErrors.phone ? 'is-invalid' : ''}`}
                value={form.phone}
                onChange={update('phone')}
                autoComplete="tel"
                placeholder="+1 555 000 0000"
              />
            </Field>

            <Button type="submit" block loading={submitting}>
              <UserPlus size={16} /> Create account
            </Button>
          </form>

          <div className="lumi-divider" />
          <p className="lumi-muted" style={{ fontSize: 13, textAlign: 'center' }}>
            Already have an account? <Link to="/login">Sign in</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
