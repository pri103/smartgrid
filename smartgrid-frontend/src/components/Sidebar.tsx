import React from 'react';
import { NavLink } from 'react-router-dom';
import { LayoutDashboard, Gauge, Activity, Bell, User as UserIcon, Users, LogOut, Zap, Sparkles } from 'lucide-react';
import { Badge } from './Badge';
import './Sidebar.css';

export interface SidebarProps {
  username?: string;
  role?: string;
  onLogout?: () => void;
  activeAlertCount?: number;
}

export const Sidebar: React.FC<SidebarProps> = ({
  username = 'Guest',
  role = 'USER',
  onLogout,
  activeAlertCount = 0,
}) => {
  const isAdmin = role === 'ADMIN';

  const navItems = [
    {
      to: '/',
      label: isAdmin ? 'System Dashboard' : 'My Dashboard',
      icon: <LayoutDashboard size={18} />
    },
    {
      to: '/meters',
      label: isAdmin ? 'Meter Management' : 'My Meters',
      icon: <Gauge size={18} />
    },
    {
      to: '/usage',
      label: isAdmin ? 'All Telemetry' : 'Usage & Readings',
      icon: <Activity size={18} />
    },
    {
      to: '/alerts',
      label: isAdmin ? 'Incident Alerts' : 'My Alerts',
      icon: <Bell size={18} />,
      badge: activeAlertCount > 0 ? (
        <Badge variant="coral" size="sm">
          {activeAlertCount}
        </Badge>
      ) : null,
    },
    ...(isAdmin ? [
      {
        to: '/users',
        label: 'User Management',
        icon: <Users size={18} />
      }
    ] : []),
    {
      to: '/profile',
      label: isAdmin ? 'Admin Profile' : 'My Profile',
      icon: <UserIcon size={18} />
    },
  ];

  return (
    <aside className="cute-sidebar">
      <div className="cute-sidebar__brand">
        <div className="cute-sidebar__logo">
          <Zap size={20} className="cute-sidebar__zap" />
          <Sparkles size={12} className="cute-sidebar__sparkle" />
        </div>
        <div className="cute-sidebar__brand-text">
          <span className="cute-sidebar__title">smartgrid</span>
          <span className="cute-sidebar__tag">energy telemetry</span>
        </div>
      </div>

      <nav className="cute-sidebar__nav">
        <div className="cute-sidebar__section-title">Navigation</div>
        {navItems.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.to === '/'}
            className={({ isActive }) =>
              `cute-nav-item ${isActive ? 'cute-nav-item--active' : ''}`
            }
          >
            <span className="cute-nav-item__icon">{item.icon}</span>
            <span className="cute-nav-item__label">{item.label}</span>
            {item.badge && <span className="cute-nav-item__badge">{item.badge}</span>}
          </NavLink>
        ))}
      </nav>

      <div className="cute-sidebar__footer">
        <div className="cute-user-card">
          <div className="cute-user-card__avatar">
            {username.charAt(0).toUpperCase()}
          </div>
          <div className="cute-user-card__info">
            <span className="cute-user-card__name">{username}</span>
            <Badge variant={role === 'ADMIN' ? 'lavender' : 'blue'} size="sm">
              {role}
            </Badge>
          </div>
        </div>

        {onLogout && (
          <button className="cute-logout-btn" onClick={onLogout} title="Sign Out">
            <LogOut size={16} />
            <span>Sign Out</span>
          </button>
        )}
      </div>
    </aside>
  );
};
