import React from 'react';
import { Activity, ShieldCheck, Sparkles } from 'lucide-react';
import { Badge } from './Badge';
import './Navbar.css';

export interface NavbarProps {
  title: string;
  subtitle?: string;
  role?: string;
  children?: React.ReactNode;
}

export const Navbar: React.FC<NavbarProps> = ({
  title,
  subtitle,
  role = 'USER',
  children,
}) => {
  return (
    <header className="cute-navbar">
      <div className="cute-navbar__left">
        <div>
          <h1 className="cute-navbar__title">{title}</h1>
          {subtitle && <p className="cute-navbar__subtitle">{subtitle}</p>}
        </div>
      </div>

      <div className="cute-navbar__right">
        <div className="cute-navbar__status-pill">
          <Activity size={14} className="cute-navbar__pulse-icon" />
          <span>Grid Telemetry Live</span>
          <span className="cute-navbar__green-dot" />
        </div>

        <Badge variant={role === 'ADMIN' ? 'lavender' : 'blue'} size="md">
          <ShieldCheck size={13} style={{ marginRight: 4, display: 'inline' }} />
          {role} Access
        </Badge>

        {children}
      </div>
    </header>
  );
};
