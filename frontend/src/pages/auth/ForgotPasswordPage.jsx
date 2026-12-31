import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Mail } from 'lucide-react';
import { authApi } from '../../services/authApi';
import Button from '../../components/ui/Button';
import Field from '../../components/ui/Field';
import Alert from '../../components/ui/Alert';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!email.trim()) {
      setError('Enter your email address.');
      return;
    }
    setSubmitting(true);
    try {
      await authApi.forgotPassword(email.trim());
      setMessage('If an account exists for that email, a password reset link has been sent.');
    } catch (err) {
      setError(err.message || 'Unable to request a password reset.');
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
          <h1 style={{ marginTop: 40 }}>Reset your password</h1>
          <p>We will email you a secure link to choose a new password.</p>
        </div>
        <p style={{ fontSize: 12.5 }}>LUMI — Your Intelligent Multi-Service Assistant</p>
      </aside>

      <div className="lumi-auth__panel">
        <div className="lumi-auth__card">
          <h2>Forgot password</h2>
          <p className="lumi-muted" style={{ marginTop: 4, marginBottom: 22 }}>
            Enter the email address linked to your account.
          </p>

          {message && (
            <Alert variant="success" className="lumi-field">
              {message}
            </Alert>
          )}
          {error && (
            <Alert variant="error" className="lumi-field">
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <Field label="Email" htmlFor="forgot-email">
              <input
                id="forgot-email"
                className="lumi-input"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                autoComplete="email"
                placeholder="you@example.com"
              />
            </Field>
            <Button type="submit" block loading={submitting}>
              <Mail size={16} /> Send reset link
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
