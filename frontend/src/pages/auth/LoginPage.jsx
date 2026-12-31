
import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  LogIn,
  UserRound,
  ShieldCheck,
  Sparkles,
  CheckCircle2,
  Eye,
  EyeOff,
} from 'lucide-react';

import { useAuth } from '../../contexts/AuthContext';
import Button from '../../components/ui/Button';
import Field from '../../components/ui/Field';
import Alert from '../../components/ui/Alert';

const DEMO_ACCOUNTS = [
  {
    label: 'User Demo',
    email: 'demo@lumi.local',
    password: 'LumiUser@123',
    description: 'Explore your personal dashboard and services.',
    icon: UserRound,
    theme: 'user',
  },
  {
    label: 'Admin Demo',
    email: 'admin@lumi.local',
    password: 'Lumi@12345',
    description: 'Explore the LUMI administration workspace.',
    icon: ShieldCheck,
    theme: 'admin',
  },
];

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [selectedDemo, setSelectedDemo] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const chooseDemo = (account) => {
    setEmail(account.email);
    setPassword(account.password);
    setSelectedDemo(account.email);
    setError('');
  };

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

      navigate(from || (isAdmin ? '/admin' : '/app'), {
        replace: true,
      });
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

          <h1 style={{ marginTop: 40 }}>
            Your Intelligent Multi-Service Assistant
          </h1>

          <p>
            Ask questions, explore services, raise support tickets and share
            feedback — all in one secure workspace.
          </p>
        </div>

        <p style={{ fontSize: 12.5 }}>
          LUMI — Your Intelligent Multi-Service Assistant
        </p>
      </aside>

      <div className="lumi-auth__panel">
        <div className="lumi-auth__card lumi-login-card">
          <div className="lumi-login-heading">
            <span className="lumi-login-sparkle">
              <Sparkles size={20} />
            </span>

            <h2>Welcome back</h2>

            <p className="lumi-muted" style={{ marginTop: 5 }}>
              Your little workspace is waiting for you.
            </p>
          </div>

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
                onChange={(e) => {
                  setEmail(e.target.value);
                  setSelectedDemo('');
                }}
                placeholder="you@example.com"
              />
            </Field>

            <Field label="Password" htmlFor="login-password">
              <div className="lumi-password-wrapper">
                <input
                  id="login-password"
                  className="lumi-input lumi-password-input"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => {
                    setPassword(e.target.value);
                    setSelectedDemo('');
                  }}
                  placeholder="Enter your password"
                />

                <button
                  type="button"
                  className="lumi-password-toggle"
                  onClick={() => setShowPassword((previous) => !previous)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  title={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff size={19} /> : <Eye size={19} />}
                </button>
              </div>
            </Field>

            <div className="lumi-login-forgot">
              <Link to="/forgot-password">Forgot password?</Link>
            </div>

            <Button type="submit" block loading={submitting}>
              <LogIn size={16} />
              Sign in
            </Button>
          </form>

          <div className="lumi-divider" />

          <div className="lumi-demo-heading">
            <div>
              <h3>Explore Demo Accounts ✨</h3>
              <p className="lumi-muted">
                Choose your workspace to fill in the login details.
              </p>
            </div>
          </div>

          <div className="lumi-demo-list">
            {DEMO_ACCOUNTS.map((account) => {
              const Icon = account.icon;
              const isSelected = selectedDemo === account.email;

              return (
                <button
                  key={account.email}
                  type="button"
                  className={`lumi-demo-card lumi-demo-card--${account.theme} ${
                    isSelected ? 'is-selected' : ''
                  }`}
                  onClick={() => chooseDemo(account)}
                  aria-pressed={isSelected}
                >
                  <span className="lumi-demo-icon">
                    <Icon size={21} />
                  </span>

                  <span className="lumi-demo-details">
                    <strong>{account.label}</strong>
                    <span>{account.description}</span>
                    <small>
                      <CheckCircle2 size={12} />
                      Email and password filled automatically
                    </small>
                  </span>

                  <span className="lumi-demo-check">
                    {isSelected ? (
                      <CheckCircle2 size={19} />
                    ) : (
                      <Sparkles size={17} />
                    )}
                  </span>
                </button>
              );
            })}
          </div>

          <div className="lumi-divider" />

          <p className="lumi-muted lumi-login-register">
            New to LUMI? <Link to="/register">Create an account</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
