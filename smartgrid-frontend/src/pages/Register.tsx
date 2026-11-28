import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Role } from '../types';
import { Button, Input, Select } from '../components';
import { Zap, Sparkles, User, Mail, Lock, ShieldCheck } from 'lucide-react';
import './Auth.css';

export const Register: React.FC = () => {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Role>('USER');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!username.trim() || !email.trim() || !password.trim()) {
      setError('Please fill in all required fields.');
      return;
    }

    if (!email.includes('@') || !email.includes('.')) {
      setError('Please provide a valid email address.');
      return;
    }

    if (password.length < 6) {
      setError('Password must be at least 6 characters.');
      return;
    }

    setError(null);
    setLoading(true);

    try {
      await register(username.trim(), email.trim(), password, role);
      navigate('/', { replace: true });
    } catch (err: any) {
      setError(err.message || 'Registration failed. Username or email may already be registered.');
    } finally {
      setLoading(false);
    }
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
            Create an enterprise account for telemetry access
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
            placeholder="e.g. jdoe_engineer"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            icon={<User size={16} />}
            required
            autoComplete="username"
          />

          <Input
            label="Email Address"
            type="email"
            placeholder="engineer@gridpulse.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            icon={<Mail size={16} />}
            required
            autoComplete="email"
          />

          <Input
            label="Password"
            type="password"
            placeholder="At least 6 characters"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            icon={<Lock size={16} />}
            required
            autoComplete="new-password"
          />

          <Select
            label="System Role"
            value={role}
            onChange={(e) => setRole(e.target.value as Role)}
            options={[
              { value: 'USER', label: 'USER — Telemetry, Usage Reports & Anomaly Monitoring' },
              { value: 'FACILITY_MANAGER', label: 'FACILITY MANAGER — Thresholds & Alert Resolution' },
              { value: 'ADMIN', label: 'ADMIN — Full Management & Incident Resolution' },
            ]}
            hint="Admins can register new meters and resolve grid anomaly alerts."
          />

          <Button
            type="submit"
            variant="primary"
            size="lg"
            loading={loading}
            className="cute-auth-submit"
          >
            Create smartgrid Account 🌸
          </Button>
        </form>

        <div className="cute-auth-card__footer">
          <p>
            Already have an account?{' '}
            <Link to="/login" className="cute-auth-link">
              Sign In ✨
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
};
