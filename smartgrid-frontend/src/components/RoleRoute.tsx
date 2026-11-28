import React from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Role } from '../types';
import { Card } from './Card';
import { Button } from './Button';
import { ShieldAlert } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

export interface RoleRouteProps {
  requiredRole: Role;
  children?: React.ReactNode;
}

export const RoleRoute: React.FC<RoleRouteProps> = ({ requiredRole, children }) => {
  const { user, loading } = useAuth();
  const navigate = useNavigate();

  if (loading) return null;

  if (!user || user.role !== requiredRole) {
    return (
      <div style={{ padding: '40px 24px', maxWidth: '580px', margin: '60px auto' }}>
        <Card
          title="Access Restricted"
          subtitle="Enterprise Authorization Guard"
          icon={<ShieldAlert size={22} color="#B31942" />}
        >
          <div style={{ padding: '8px 0', lineHeight: 1.6 }}>
            <p style={{ color: 'var(--text-main)', marginBottom: '12px' }}>
              You are currently signed in as <strong>{user?.username || 'Guest'}</strong> with role{' '}
              <span style={{ color: 'var(--status-info-text)', fontWeight: 700 }}>{user?.role || 'None'}</span>.
            </p>
            <p style={{ color: 'var(--text-muted)', marginBottom: '24px' }}>
              Administrative privileges (role <strong>{requiredRole}</strong>) are required to access this section.
              Standard users can monitor real-time dashboards, usage telemetry, and incident alerts.
            </p>
            <Button variant="primary" onClick={() => navigate('/')}>
              Return to Dashboard 🌸
            </Button>
          </div>
        </Card>
      </div>
    );
  }

  return children ? <>{children}</> : <Outlet />;
};
