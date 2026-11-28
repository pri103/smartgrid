import React, { useState, useEffect } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { Sidebar } from './Sidebar';
import { Navbar } from './Navbar';
import { useAuth } from '../context/AuthContext';
import { alertsApi } from '../api/alerts';
import './Layout.css';

export const Layout: React.FC = () => {
  const { user, logout } = useAuth();
  const location = useLocation();
  const [activeAlertCount, setActiveAlertCount] = useState<number>(0);

  // Poll for open alert counts to badge the sidebar
  useEffect(() => {
    const fetchOpenAlerts = async () => {
      try {
        const openAlerts = await alertsApi.getByStatus('OPEN');
        setActiveAlertCount(openAlerts.length);
      } catch {
        // Non-blocking
      }
    };
    fetchOpenAlerts();
    const interval = setInterval(fetchOpenAlerts, 15000);
    return () => clearInterval(interval);
  }, []);

  // Determine page title based on current path
  const getPageInfo = () => {
    const path = location.pathname;
    if (path === '/' || path.startsWith('/dashboard')) {
      return { title: 'Energy Telemetry Dashboard', subtitle: 'Real-time grid consumption & telemetry overview' };
    }
    if (path.startsWith('/meters')) {
      if (path.length > 8) {
        return { title: 'Meter Telemetry Details', subtitle: 'In-depth consumption history and incident alerts' };
      }
      return { title: 'Smart Meter Directory', subtitle: 'Monitor, inspect, and configure smart grid endpoints' };
    }
    if (path.startsWith('/usage')) {
      return { title: 'Energy Telemetry & Usage Analytics', subtitle: 'Submit meter readings and analyze consumption trends' };
    }
    if (path.startsWith('/alerts')) {
      return { title: 'Anomaly Incidents & Safety Alerts', subtitle: 'Real-time overload detection and administrative resolution' };
    }
    if (path.startsWith('/profile')) {
      return { title: 'User Account & System Settings', subtitle: 'Manage active session and grid connectivity' };
    }
    return { title: 'smartgrid', subtitle: 'Energy Analytics' };
  };

  const { title, subtitle } = getPageInfo();

  return (
    <div className="cute-layout">
      <Sidebar
        username={user?.username || 'Guest'}
        role={user?.role || 'USER'}
        onLogout={logout}
        activeAlertCount={activeAlertCount}
      />
      <div className="cute-layout__main">
        <Navbar title={title} subtitle={subtitle} role={user?.role || 'USER'} />
        <main className="cute-layout__content">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
