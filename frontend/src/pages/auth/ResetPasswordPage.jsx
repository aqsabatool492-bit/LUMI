import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { KeyRound } from 'lucide-react';
import { authApi } from '../../services/authApi';
import Button from '../../components/ui/Button';
import Field from '../../components/ui/Field';
import Alert from '../../components/ui/Alert';

export default function ResetPasswordPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [token, setToken] = useState(params.get('token') || '');
  const [newPassword, setNewPassword] = useState('');
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!token.trim() || !newPassword) {
      setError('Enter the reset token and your new password.');
      return;
    }
    setSubmitting(true);
    try {
      await authApi.resetPassword(token.trim(), newPassword);
      setDone(true);
      setTimeout(() => navigate('/login', { replace: true }), 1500);
    } catch (err) {
      setError(err.message || 'Unable to reset your password.');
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
          <h1 style={{ marginTop: 40 }}>Choose a new password</h1>
          <p>Your reset link is single-use and expires automatically.</p>
        </div>
        <p style={{ fontSize: 12.5 }}>LUMI — Your Intelligent Multi-Service Assistant</p>
      </aside>

      <div className="lumi-auth__panel">
        <div className="lumi-auth__card">
          <h2>Reset password</h2>
          <p className="lumi-muted" style={{ marginTop: 4, marginBottom: 22 }}>
            Paste your reset token and choose a new password.
          </p>

          {done && (
            <Alert variant="success" className="lumi-field">
              Password has been reset. Redirecting to sign in…
            </Alert>
          )}
          {error && (
            <Alert variant="error" className="lumi-field">
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <Field label="Reset token" htmlFor="reset-token">
              <input
                id="reset-token"
                className="lumi-input"
                value={token}
                onChange={(e) => setToken(e.target.value)}
                placeholder="Paste the token from your email"
              />
            </Field>
            <Field
              label="New password"
              htmlFor="reset-password"
              hint="8–72 characters, at least one letter and one number."
            >
              <input
                id="reset-password"
                className="lumi-input"
                type="password"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                autoComplete="new-password"
                placeholder="••••••••"
              />
            </Field>
            <Button type="submit" block loading={submitting}>
              <KeyRound size={16} /> Reset password
            </Button>
          </form>

          <div className="lumi-divider" />
          <p className="lumi-muted" style={{ fontSize: 13, textAlign: 'center' }}>
            <Link to="/login">Back to sign in</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
