import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { LogIn } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import Button from '../../components/ui/Button';
import Field from '../../components/ui/Field';
import Alert from '../../components/ui/Alert';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!email.trim() || !password) {
      setError('Enter your email and password.');
      return;
    }
    setSubmitting(true);
    try {
      const user = await login(email.trim(), password);
      const isAdmin = (user?.roles ?? []).includes('ADMIN');
      const from = location.state?.from;
      navigate(from || (isAdmin ? '/admin' : '/app'), { replace: true });
    } catch (err) {
      setError(err.message || 'Unable to sign in.');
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
          <h1 style={{ marginTop: 40 }}>Your Intelligent Multi-Service Assistant</h1>
          <p>
            Ask questions, explore services, raise support tickets and share feedback — all in one
            secure workspace.
          </p>
        </div>
        <p style={{ fontSize: 12.5 }}>
          LUMI — Your Intelligent Multi-Service Assistant
        </p>
      </aside>

      <div className="lumi-auth__panel">
        <div className="lumi-auth__card">
          <h2>Welcome back</h2>
          <p className="lumi-muted" style={{ marginTop: 4, marginBottom: 22 }}>
            Sign in to continue to your workspace.
          </p>

          {error && (
            <Alert variant="error" className="lumi-field">
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <Field label="Email" htmlFor="login-email">
              <input
                id="login-email"
                className="lumi-input"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
              />
            </Field>
            <Field label="Password" htmlFor="login-password">
              <input
                id="login-password"
                className="lumi-input"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
              />
            </Field>

            <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 16 }}>
              <Link to="/forgot-password" style={{ fontSize: 12.5 }}>
                Forgot password?
              </Link>
            </div>

            <Button type="submit" block loading={submitting}>
              <LogIn size={16} /> Sign in
            </Button>
          </form>

          <div className="lumi-divider" />
          <p className="lumi-muted" style={{ fontSize: 13, textAlign: 'center' }}>
            New to LUMI? <Link to="/register">Create an account</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
