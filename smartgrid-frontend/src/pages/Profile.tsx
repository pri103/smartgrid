import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { metersApi } from '../api/meters';
import { Meter } from '../types';
import { Card, Button, Badge } from '../components';
import { parseJwt } from '../utils/jwt';
import {
  User,
  Shield,
  KeyRound,
  LogOut,
  Server,
  Zap,
  Activity,
  CheckCircle2,
  Clock,
  Gauge,
  ArrowRight,
} from 'lucide-react';
import './Profile.css';

export const Profile: React.FC = () => {
  const navigate = useNavigate();
  const { user, token, logout, isAdmin } = useAuth();
  const [tokenExpStr, setTokenExpStr] = useState<string>('Active');
  const [userMeters, setUserMeters] = useState<Meter[]>([]);
  const [loadingMeters, setLoadingMeters] = useState<boolean>(true);

  useEffect(() => {
    if (!token) return;
    const decoded = parseJwt(token);
    if (decoded && decoded.exp) {
      const expDate = new Date(decoded.exp * 1000);
      setTokenExpStr(expDate.toLocaleString());
    }
  }, [token]);

  useEffect(() => {
    metersApi
      .getAll()
      .then((data) => setUserMeters(data))
      .catch(() => setUserMeters([]))
      .finally(() => setLoadingMeters(false));
  }, []);

  return (
    <div className="cute-profile animate-fade-in">
      <div className="cute-profile-grid">
        {/* User Account Card */}
        <Card
          title="User Account Details"
          subtitle="Enterprise credentials and role permissions"
          icon={<User size={22} />}
        >
          <div className="cute-profile-card-body">
            <div className="cute-profile-avatar-row">
              <div className="cute-profile-big-avatar">
                {user?.username ? user.username.charAt(0).toUpperCase() : 'U'}
              </div>
              <div className="cute-profile-names">
                <h3 className="cute-profile-username">{user?.username}</h3>
                <span className="cute-profile-email">{user?.email || 'Registered Engineer'}</span>
                <div style={{ marginTop: 6, display: 'flex', gap: 6 }}>
                  <Badge variant={user?.role === 'ADMIN' ? 'lavender' : 'blue'} size="md">
                    <Shield size={12} style={{ display: 'inline', marginRight: 4 }} />
                    Role: {user?.role}
                  </Badge>
                  {user?.id && (
                    <Badge variant="mint" size="md">
                      ID #{user.id}
                    </Badge>
                  )}
                </div>
              </div>
            </div>

            <div className="cute-profile-details-list">
              <div className="cute-detail-row">
                <span className="cute-detail-row__label">User ID</span>
                <span className="cute-detail-row__val">#{user?.id || 'N/A'}</span>
              </div>
              <div className="cute-detail-row">
                <span className="cute-detail-row__label">Username</span>
                <span className="cute-detail-row__val">{user?.username}</span>
              </div>
              <div className="cute-detail-row">
                <span className="cute-detail-row__label">Assigned Clearance</span>
                <span className="cute-detail-row__val">{user?.role} (Role-Based Access Control)</span>
              </div>
              <div className="cute-detail-row">
                <span className="cute-detail-row__label">Authentication Scheme</span>
                <span className="cute-detail-row__val">HMAC-SHA256 Bearer JWT</span>
              </div>
              <div className="cute-detail-row">
                <span className="cute-detail-row__label">Session Expires</span>
                <span className="cute-detail-row__val">
                  <Clock size={13} style={{ display: 'inline', marginRight: 4 }} />
                  {tokenExpStr}
                </span>
              </div>
            </div>

            <div className="cute-profile-footer">
              <Button
                variant="danger"
                size="md"
                icon={<LogOut size={16} />}
                onClick={logout}
              >
                Sign Out of smartgrid
              </Button>
            </div>
          </div>
        </Card>

        {/* User's Owned Meters Card */}
        <Card
          title={isAdmin ? "Monitored Grid Meters 👑" : "My Assigned Smart Meters 🌸"}
          subtitle={
            isAdmin
              ? `System-wide registered smart meters (${userMeters.length} total)`
              : `Smart meters allocated to your account (${userMeters.length} assigned)`
          }
          icon={<Gauge size={22} />}
          action={
            <Button variant="ghost" size="sm" onClick={() => navigate('/meters')}>
              View All <ArrowRight size={14} style={{ marginLeft: 4 }} />
            </Button>
          }
        >
          {loadingMeters ? (
            <p style={{ color: 'var(--text-muted)', fontSize: 13, padding: 16 }}>Loading assigned meters...</p>
          ) : userMeters.length === 0 ? (
            <div style={{ textAlign: 'center', padding: '24px 16px', color: 'var(--text-muted)' }}>
              <span style={{ fontSize: 28, display: 'block', marginBottom: 8 }}>🌸</span>
              <p style={{ fontWeight: 700, margin: 0, color: 'var(--text-main)' }}>No Smart Meters Assigned</p>
              <p style={{ fontSize: 13, marginTop: 4 }}>
                {isAdmin
                  ? "No meters currently registered in the grid."
                  : "You do not have any smart meters assigned to your profile yet. Contact an administrator to allocate meters."}
              </p>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10, padding: '4px 0' }}>
              {userMeters.slice(0, 5).map((m) => (
                <div
                  key={m.meterId}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '10px 14px',
                    borderRadius: 14,
                    background: '#FFF9FB',
                    border: '1px solid #F5EBF0',
                  }}
                >
                  <div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 2 }}>
                      <strong style={{ color: 'var(--text-main)', fontSize: 14 }}>{m.meterNumber}</strong>
                      <Badge variant={m.status === 'ACTIVE' ? 'mint' : 'coral'} size="sm">
                        {m.status}
                      </Badge>
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                      📍 {m.location} • Safety Threshold: <strong>{m.threshold} kWh</strong>
                    </div>
                  </div>
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => navigate(`/meters/${m.meterId}`)}
                  >
                    Telemetry
                  </Button>
                </div>
              ))}
              {userMeters.length > 5 && (
                <p style={{ fontSize: 12, color: 'var(--text-muted)', textAlign: 'center', marginTop: 4 }}>
                  + {userMeters.length - 5} more meters in directory
                </p>
              )}
            </div>
          )}
        </Card>

        {/* System & Architecture Info Card */}
        <Card
          title="GridPulse System Architecture"
          subtitle="PS041: Enterprise Smart Grid Telemetry & Monitoring"
          icon={<Server size={22} />}
        >
          <div className="cute-arch-info">
            <div className="cute-arch-badge-row">
              <Badge variant="mint" size="sm">Spring Cloud 2025.1</Badge>
              <Badge variant="mint" size="sm">Spring Boot 4.1.1</Badge>
              <Badge variant="blue" size="sm">Java 25 (LTS)</Badge>
              <Badge variant="lavender" size="sm">PostgreSQL 18</Badge>
            </div>

            <div className="cute-microservices-status-list">
              <div className="cute-ms-item">
                <div className="cute-ms-item__name">
                  <span className="cute-pulse-dot" style={{ background: '#10B981' }} />
                  <strong>EUREKA-SERVER</strong>
                </div>
                <span className="cute-ms-item__port">Port 9000 • Dynamic Registry</span>
              </div>

              <div className="cute-ms-item">
                <div className="cute-ms-item__name">
                  <span className="cute-pulse-dot" style={{ background: '#10B981' }} />
                  <strong>API-GATEWAY</strong>
                </div>
                <span className="cute-ms-item__port">Port 8000 • Reverse Proxy & JWT Filter</span>
              </div>

              <div className="cute-ms-item">
                <div className="cute-ms-item__name">
                  <span className="cute-pulse-dot" style={{ background: '#10B981' }} />
                  <strong>AUTH-SERVICE</strong>
                </div>
                <span className="cute-ms-item__port">Port 8081 • BCrypt Security & Token Minting</span>
              </div>

              <div className="cute-ms-item">
                <div className="cute-ms-item__name">
                  <span className="cute-pulse-dot" style={{ background: '#10B981' }} />
                  <strong>METER-SERVICE</strong>
                </div>
                <span className="cute-ms-item__port">Port 8082 • Smart Meter Ingestion</span>
              </div>

              <div className="cute-ms-item">
                <div className="cute-ms-item__name">
                  <span className="cute-pulse-dot" style={{ background: '#10B981' }} />
                  <strong>USAGE-SERVICE</strong>
                </div>
                <span className="cute-ms-item__port">Port 8083 • OpenFeign Analytics & Dashboard</span>
              </div>

              <div className="cute-ms-item">
                <div className="cute-ms-item__name">
                  <span className="cute-pulse-dot" style={{ background: '#10B981' }} />
                  <strong>ALERT-SERVICE</strong>
                </div>
                <span className="cute-ms-item__port">Port 8084 • Autonomous Overload Detection</span>
              </div>
            </div>
          </div>
        </Card>
      </div>
    </div>
  );
};
