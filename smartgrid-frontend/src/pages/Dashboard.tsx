import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { usageApi } from '../api/usage';
import { alertsApi } from '../api/alerts';
import { DashboardSummary, Alert } from '../types';
import { Card, Button, Badge, Loader, EmptyState, Modal } from '../components';
import { useAuth } from '../context/AuthContext';
import { toastBus } from '../api/toastBus';
import {
  Gauge,
  Zap,
  AlertTriangle,
  Activity,
  ArrowRight,
  PlusCircle,
  RefreshCw,
  Clock,
  ShieldCheck,
  CheckCircle2,
} from 'lucide-react';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import './Dashboard.css';

export const Dashboard: React.FC = () => {
  const navigate = useNavigate();
  const { user, isAdmin } = useAuth();

  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [refreshing, setRefreshing] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  // Alert resolution modal
  const [resolveModalOpen, setResolveModalOpen] = useState<boolean>(false);
  const [resolvingAlertId, setResolvingAlertId] = useState<number | null>(null);
  const [resolutionNotes, setResolutionNotes] = useState<string>('');
  const [resolvingLoading, setResolvingLoading] = useState<boolean>(false);

  const loadData = async (isSilent = false) => {
    if (!isSilent) setLoading(true);
    else setRefreshing(true);
    setError(null);

    try {
      const data = await usageApi.getDashboardSummary();
      setSummary(data);
    } catch (err: any) {
      setError(err.message || 'Could not fetch dashboard summary telemetry.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    loadData();
    const interval = setInterval(() => loadData(true), 20000);
    return () => clearInterval(interval);
  }, []);

  const handleAcknowledgeAlert = async (id: number) => {
    try {
      await alertsApi.acknowledge(id);
      toastBus.success(`Alert #${id} acknowledged.`);
      loadData(true);
    } catch {
      toastBus.error(`Failed to acknowledge alert #${id}.`);
    }
  };

  const handleOpenResolveModal = (id: number) => {
    setResolvingAlertId(id);
    setResolutionNotes('');
    setResolveModalOpen(true);
  };

  const handleConfirmResolve = async () => {
    if (!resolvingAlertId) return;
    setResolvingLoading(true);
    try {
      await alertsApi.resolve(resolvingAlertId, resolutionNotes.trim() || undefined);
      toastBus.success(`Alert #${resolvingAlertId} marked as resolved! ✨`);
      setResolveModalOpen(false);
      loadData(true);
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || `Failed to resolve alert #${resolvingAlertId}.`);
    } finally {
      setResolvingLoading(false);
    }
  };

  if (loading) {
    return <Loader message="Aggregating smart grid telemetry..." size="lg" />;
  }

  if (error || !summary) {
    return (
      <EmptyState
        icon="⚠️"
        title="Telemetry Offline"
        description={error || 'Unable to connect to the smart grid backend gateway.'}
        actionText="Retry Connection"
        onAction={() => loadData()}
      />
    );
  }

  // Format recent readings for chart
  const chartData = (summary.recentReadings || [])
    .slice()
    .reverse()
    .map((r, i) => {
      const timeStr = r.timestamp ? new Date(r.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : `T-${i}`;
      return {
        time: timeStr,
        consumption: r.consumption,
        meterId: r.meterId,
      };
    });

  return (
    <div className="cute-dashboard animate-fade-in">
      {/* Top action bar */}
      <div className="cute-dashboard__actions-bar">
        <div className="cute-dashboard__greeting">
          {isAdmin ? (
            <>
              <h2>Enterprise Grid Telemetry & Anomaly Overview 👑</h2>
              <p>Real-time energy telemetry and incident lifecycle across all monitored grid infrastructure</p>
            </>
          ) : (
            <>
              <h2>My Energy Telemetry Dashboard 🌸</h2>
              <p>Personal smart meter monitoring and real-time consumption telemetry for <strong>{user?.username}</strong></p>
            </>
          )}
        </div>
        <div className="cute-dashboard__btn-group">
          <Button
            variant="ghost"
            size="sm"
            icon={<RefreshCw size={14} className={refreshing ? 'cute-spin' : ''} />}
            onClick={() => loadData(true)}
            disabled={refreshing}
          >
            Refresh
          </Button>
          <Button
            variant="secondary"
            size="sm"
            icon={<Activity size={14} />}
            onClick={() => navigate('/usage')}
          >
            Post Reading
          </Button>
          {isAdmin && (
            <Button
              variant="primary"
              size="sm"
              icon={<PlusCircle size={14} />}
              onClick={() => navigate('/meters')}
            >
              Add Meter
            </Button>
          )}
        </div>
      </div>

      {/* 4 Stat Cards */}
      <div className="cute-stats-grid">
        <div className="cute-stat-card cute-stat-card--mint">
          <div className="cute-stat-card__icon-box">
            <Gauge size={22} />
          </div>
          <div className="cute-stat-card__content">
            <span className="cute-stat-card__label">{isAdmin ? 'Monitored Meters' : 'My Smart Meters'}</span>
            <div className="cute-stat-card__value-row">
              <span className="cute-stat-card__val">{summary.totalMeters}</span>
              <Badge variant="mint" size="sm">
                {summary.activeMeters} Active
              </Badge>
            </div>
            <span className="cute-stat-card__hint">
              {isAdmin ? 'Across all substations' : 'Assigned to your account'}
            </span>
          </div>
        </div>

        <div className="cute-stat-card cute-stat-card--blue">
          <div className="cute-stat-card__icon-box">
            <Zap size={22} />
          </div>
          <div className="cute-stat-card__content">
            <span className="cute-stat-card__label">{isAdmin ? "Today's Grid Load" : "Today's Consumption"}</span>
            <div className="cute-stat-card__value-row">
              <span className="cute-stat-card__val">{summary.todayConsumption.toFixed(2)}</span>
              <span className="cute-stat-card__unit">kWh</span>
            </div>
            <span className="cute-stat-card__hint">
              {isAdmin ? 'Calculated across all meters' : 'Your personal daily consumption'}
            </span>
          </div>
        </div>

        <div className="cute-stat-card cute-stat-card--coral">
          <div className="cute-stat-card__icon-box">
            <AlertTriangle size={22} />
          </div>
          <div className="cute-stat-card__content">
            <span className="cute-stat-card__label">{isAdmin ? 'Active Incidents' : 'My Active Alerts'}</span>
            <div className="cute-stat-card__value-row">
              <span className="cute-stat-card__val">{summary.activeAlertsCount}</span>
              <Badge variant={summary.activeAlertsCount > 0 ? 'coral' : 'mint'} size="sm">
                {summary.activeAlertsCount > 0 ? 'Action Needed' : 'Nominal'}
              </Badge>
            </div>
            <span className="cute-stat-card__hint">
              {isAdmin ? 'System-wide threshold overload breaches' : 'Breaches on your assigned meters'}
            </span>
          </div>
        </div>

        <div className="cute-stat-card cute-stat-card--lavender">
          <div className="cute-stat-card__icon-box">
            <Activity size={22} />
          </div>
          <div className="cute-stat-card__content">
            <span className="cute-stat-card__label">{isAdmin ? 'Cumulative Energy' : 'My Total Energy'}</span>
            <div className="cute-stat-card__value-row">
              <span className="cute-stat-card__val">{summary.totalConsumption.toFixed(2)}</span>
              <span className="cute-stat-card__unit">kWh</span>
            </div>
            <span className="cute-stat-card__hint">
              {isAdmin ? `${summary.totalReadings} total readings logged` : `${summary.totalReadings} readings on your meters`}
            </span>
          </div>
        </div>
      </div>

      {/* Chart Section */}
      <div className="cute-dashboard__chart-grid">
        <Card
          title="Recent Consumption Telemetry"
          subtitle="Real-time rolling power load (kWh) from smart meter telemetry stream"
          icon={<Zap size={20} />}
          action={
            <Button variant="ghost" size="sm" onClick={() => navigate('/usage')}>
              Full Analytics <ArrowRight size={14} style={{ marginLeft: 4 }} />
            </Button>
          }
        >
          {chartData.length === 0 ? (
            <div className="cute-chart-empty">
              <span>📊</span>
              <p>No recent telemetry readings logged. Submit a reading to see graph.</p>
              <Button variant="secondary" size="sm" onClick={() => navigate('/usage')}>
                Submit Reading
              </Button>
            </div>
          ) : (
            <div style={{ width: '100%', height: 280 }}>
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={chartData} margin={{ top: 10, right: 20, left: -10, bottom: 0 }}>
                  <defs>
                    <linearGradient id="pastelPinkGrad" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#FFB6D5" stopOpacity={0.65} />
                      <stop offset="95%" stopColor="#CDB4F6" stopOpacity={0.05} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F5EBF0" />
                  <XAxis dataKey="time" stroke="#8C84A0" fontSize={12} tickLine={false} />
                  <YAxis stroke="#8C84A0" fontSize={12} tickLine={false} unit=" kWh" />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: '#FFFFFF',
                      borderRadius: '16px',
                      border: '1px solid #F3EAF0',
                      boxShadow: '0 8px 24px rgba(180, 150, 170, 0.15)',
                      fontSize: '13px',
                      fontWeight: 700,
                    }}
                    formatter={(val: any) => [`${val} kWh`, 'Consumption']}
                    labelFormatter={(label, items) => {
                      const item = items?.[0]?.payload;
                      return `Time: ${label} | Meter ID: ${item?.meterId || 'N/A'}`;
                    }}
                  />
                  <Area
                    type="monotone"
                    dataKey="consumption"
                    stroke="#FF8EB8"
                    strokeWidth={3}
                    fillOpacity={1}
                    fill="url(#pastelPinkGrad)"
                    dot={{ fill: '#FF8EB8', strokeWidth: 2, r: 4 }}
                    activeDot={{ r: 6, fill: '#8C2A58' }}
                  />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>
      </div>

      {/* Recent Alerts List */}
      <div className="cute-dashboard__alerts-section">
        <Card
          title="Recent Anomaly Incidents & Alerts"
          subtitle="Threshold violations detected by the autonomous telemetry stream"
          icon={<AlertTriangle size={20} />}
          badge={
            summary.activeAlertsCount > 0 ? (
              <Badge variant="coral" size="sm">
                {summary.activeAlertsCount} Open
              </Badge>
            ) : (
              <Badge variant="mint" size="sm">
                All Safe
              </Badge>
            )
          }
          action={
            <Button variant="ghost" size="sm" onClick={() => navigate('/alerts')}>
              View All Alerts <ArrowRight size={14} style={{ marginLeft: 4 }} />
            </Button>
          }
        >
          {(!summary.recentAlerts || summary.recentAlerts.length === 0) ? (
            <div className="cute-chart-empty">
              <span>🌸</span>
              <p>No safety alerts detected. Grid is running smoothly under thresholds.</p>
            </div>
          ) : (
            <div className="cute-alert-list">
              {summary.recentAlerts.slice(0, 5).map((alert) => (
                <div key={alert.id} className={`cute-alert-row cute-alert-row--${alert.status.toLowerCase()}`}>
                  <div className="cute-alert-row__icon">
                    {alert.status === 'RESOLVED' ? (
                      <CheckCircle2 size={18} color="#166534" />
                    ) : (
                      <AlertTriangle size={18} color="#B31942" />
                    )}
                  </div>
                  <div className="cute-alert-row__info">
                    <div className="cute-alert-row__top">
                      <span className="cute-alert-row__meter">Meter ID #{alert.meterId}</span>
                      <Badge
                        variant={
                          alert.status === 'RESOLVED'
                            ? 'mint'
                            : alert.status === 'ACKNOWLEDGED'
                            ? 'butter'
                            : 'coral'
                        }
                        size="sm"
                      >
                        {alert.status}
                      </Badge>
                      <span className="cute-alert-row__time">
                        <Clock size={12} style={{ display: 'inline', marginRight: 4 }} />
                        {new Date(alert.createdAt).toLocaleString([], {
                          month: 'short',
                          day: 'numeric',
                          hour: '2-digit',
                          minute: '2-digit',
                        })}
                      </span>
                    </div>
                    <p className="cute-alert-row__msg">{alert.message}</p>
                    <div className="cute-alert-row__numbers">
                      <span>Threshold: <strong>{alert.threshold.toFixed(2)} kWh</strong></span>
                      <span>Actual: <strong style={{ color: '#B31942' }}>{alert.actualConsumption.toFixed(2)} kWh</strong></span>
                    </div>
                  </div>
                  <div className="cute-alert-row__actions">
                    {alert.status === 'OPEN' && (
                      <Button
                        variant="secondary"
                        size="sm"
                        onClick={() => handleAcknowledgeAlert(alert.id)}
                      >
                        Acknowledge
                      </Button>
                    )}
                    {alert.status !== 'RESOLVED' && isAdmin && (
                      <Button
                        variant="mint"
                        size="sm"
                        onClick={() => handleOpenResolveModal(alert.id)}
                      >
                        Resolve
                      </Button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      {/* Admin Alert Resolution Modal */}
      {isAdmin && (
        <Modal
          isOpen={resolveModalOpen}
          onClose={() => setResolveModalOpen(false)}
          title={`Resolve Incident Alert #${resolvingAlertId}`}
          subtitle="Document engineering resolution notes and close this grid anomaly"
          footer={
            <>
              <Button variant="ghost" onClick={() => setResolveModalOpen(false)} disabled={resolvingLoading}>
                Cancel
              </Button>
              <Button variant="mint" loading={resolvingLoading} onClick={handleConfirmResolve}>
                Confirm Resolution ✨
              </Button>
            </>
          }
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <p style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Provide engineering or operational notes describing how this threshold overload anomaly was addressed.
            </p>
            <div className="cute-form-group">
              <label style={{ fontSize: 13, fontWeight: 700, marginBottom: 6, display: 'block' }}>
                Resolution Notes (Optional)
              </label>
              <textarea
                value={resolutionNotes}
                onChange={(e) => setResolutionNotes(e.target.value)}
                placeholder="e.g. Load shed executed on feeder, auxiliary transformer brought online."
                rows={3}
                style={{
                  width: '100%',
                  padding: '10px 14px',
                  borderRadius: 12,
                  border: '1.5px solid #F3EAF0',
                  outline: 'none',
                  fontSize: 13,
                  fontFamily: 'inherit',
                  resize: 'vertical',
                }}
              />
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
};
