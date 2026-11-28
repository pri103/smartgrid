import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Button, Input } from '../components';
import { Zap, Sparkles, User, Lock, Eye, EyeOff, ShieldCheck, KeyRound } from 'lucide-react';
import './Auth.css';

export const Login: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const from = (location.state as any)?.from?.pathname || '/';

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !password.trim()) {
      setError('Please fill in both username and password.');
      return;
    }

    setError(null);
    setLoading(true);

    try {
      await login(username.trim(), password);
      navigate(from, { replace: true });
    } catch (err: any) {
      setError(err.message || 'Login failed. Please check your credentials.');
    } finally {
      setLoading(false);
    }
  };

  const handleFillDemo = (demoUser: string, demoPass: string) => {
    setUsername(demoUser);
    setPassword(demoPass);
    setError(null);
  };

  return (
    <div className="cute-auth-container">
      <div className="cute-auth-card">
        {/* Brand Header */}
        <div className="cute-auth-card__header">
          <div className="cute-auth-card__logo">
            <Zap size={26} className="cute-auth-card__zap" />
            <Sparkles size={14} className="cute-auth-card__sparkle" />
          </div>
          <h1 className="cute-auth-card__title">smartgrid</h1>
          <p className="cute-auth-card__subtitle">
            Enterprise Smart Grid Energy Telemetry & Anomaly Analytics
          </p>
        </div>

        {error && (
          <div className="cute-auth-alert cute-auth-alert--error">
            <span>⚠️</span>
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="cute-auth-form">
          <Input
            label="Username"
            type="text"
            placeholder="Enter username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            icon={<User size={16} />}
            required
            autoComplete="username"
          />

          <div style={{ position: 'relative' }}>
            <Input
              label="Password"
              type={showPassword ? 'text' : 'password'}
              placeholder="Enter password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              icon={<Lock size={16} />}
              required
              autoComplete="current-password"
            />
            <button
              type="button"
              className="cute-auth-password-toggle"
              onClick={() => setShowPassword(!showPassword)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
            >
              {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
            </button>
          </div>

          <Button
            type="submit"
            variant="primary"
            size="lg"
            loading={loading}
            className="cute-auth-submit"
          >
            Sign In to smartgrid ✨
          </Button>
        </form>

        {/* Demo Fast-fill Badges */}
        <div className="cute-auth-demo-box">
          <span className="cute-auth-demo-label">
            <KeyRound size={13} style={{ display: 'inline', marginRight: 4 }} />
            Quick Demo Credentials:
          </span>
          <div className="cute-auth-demo-buttons">
            <button
              type="button"
              className="cute-auth-demo-chip"
              onClick={() => handleFillDemo('student_user', 'password123')}
            >
              👤 User: student_user
            </button>
            <button
              type="button"
              className="cute-auth-demo-chip cute-auth-demo-chip--admin"
              onClick={() => handleFillDemo('faculty_admin', 'admin123')}
            >
              👑 Admin: faculty_admin
            </button>
          </div>
        </div>

        <div className="cute-auth-card__footer">
          <p>
            Don't have an account yet?{' '}
            <Link to="/register" className="cute-auth-link">
              Create an account 🌸
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
};
