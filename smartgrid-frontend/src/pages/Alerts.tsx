import React, { useState, useEffect } from 'react';
import { alertsApi } from '../api/alerts';
import { metersApi } from '../api/meters';
import { Alert, Meter } from '../types';
import { Card, Button, Badge, Loader, EmptyState, Select, Modal } from '../components';
import { useAuth } from '../context/AuthContext';
import { toastBus } from '../api/toastBus';
import {
  Bell,
  AlertTriangle,
  CheckCircle2,
  Clock,
  RefreshCw,
  Gauge,
  Filter,
  Check,
  ShieldAlert,
} from 'lucide-react';
import './Alerts.css';

export const Alerts: React.FC = () => {
  const { user, isAdmin } = useAuth();

  const [alerts, setAlerts] = useState<Alert[]>([]);
  const [meters, setMeters] = useState<Meter[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [refreshing, setRefreshing] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  // Filters
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [severityFilter, setSeverityFilter] = useState<string>('ALL');
  const [meterFilter, setMeterFilter] = useState<string>('ALL');

  // Auto-refresh timer state
  const [autoRefresh, setAutoRefresh] = useState<boolean>(true);
  const [countdown, setCountdown] = useState<number>(15);

  // Admin resolution modal
  const [resolveModalOpen, setResolveModalOpen] = useState<boolean>(false);
  const [selectedAlertId, setSelectedAlertId] = useState<number | null>(null);
  const [resolutionNotes, setResolutionNotes] = useState<string>('');
  const [resolving, setResolving] = useState<boolean>(false);

  const loadAlerts = async (isSilent = false) => {
    if (!isSilent) setLoading(true);
    else setRefreshing(true);
    setError(null);

    try {
      const [alertsData, metersData] = await Promise.all([
        alertsApi.getAll(),
        metersApi.getAll(),
      ]);
      setAlerts(alertsData);
      setMeters(metersData);
    } catch (err: any) {
      setError(err.message || 'Failed to fetch incident alerts.');
    } finally {
      setLoading(false);
      setRefreshing(false);
      setCountdown(15);
    }
  };

  useEffect(() => {
    loadAlerts();
  }, []);

  // 15s auto-refresh interval
  useEffect(() => {
    if (!autoRefresh) return;

    const timer = setInterval(() => {
      setCountdown((prev) => {
        if (prev <= 1) {
          loadAlerts(true);
          return 15;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [autoRefresh]);

  const handleAcknowledge = async (id: number) => {
    try {
      await alertsApi.acknowledge(id);
      toastBus.success(`Alert #${id} marked as Acknowledged.`);
      loadAlerts(true);
    } catch {
      toastBus.error(`Failed to acknowledge alert #${id}.`);
    }
  };

  const handleOpenResolveModal = (id: number) => {
    setSelectedAlertId(id);
    setResolutionNotes('');
    setResolveModalOpen(true);
  };

  const handleConfirmResolve = async () => {
    if (!selectedAlertId) return;
    setResolving(true);
    try {
      await alertsApi.resolve(selectedAlertId, resolutionNotes.trim() || undefined);
      toastBus.success(`Alert #${selectedAlertId} resolved successfully! ✨`);
      setResolveModalOpen(false);
      loadAlerts(true);
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || `Failed to resolve alert #${selectedAlertId}.`);
    } finally {
      setResolving(false);
    }
  };

  // Severity helper
  const getSeverity = (alert: Alert): 'CRITICAL' | 'WARNING' => {
    if (alert.actualConsumption >= alert.threshold * 1.5) {
      return 'CRITICAL';
    }
    return 'WARNING';
  };

  // Filtering
  const filteredAlerts = alerts.filter((a) => {
    const matchesStatus =
      statusFilter === 'ALL' || a.status.toUpperCase() === statusFilter.toUpperCase();

    const severity = getSeverity(a);
    const matchesSeverity =
      severityFilter === 'ALL' || severity === severityFilter;

    const matchesMeter =
      meterFilter === 'ALL' || a.meterId.toString() === meterFilter;

    return matchesStatus && matchesSeverity && matchesMeter;
  });

  const openCount = alerts.filter((a) => a.status === 'OPEN').length;
  const acknowledgedCount = alerts.filter((a) => a.status === 'ACKNOWLEDGED').length;
  const resolvedCount = alerts.filter((a) => a.status === 'RESOLVED').length;

  return (
    <div className="cute-alerts animate-fade-in">
      {/* Top Banner Stat Bar */}
      <div className="cute-alerts-summary-grid">
        <div className="cute-alert-stat cute-alert-stat--open">
          <div className="cute-alert-stat__icon">
            <AlertTriangle size={20} />
          </div>
          <div>
            <span className="cute-alert-stat__label">Open Incidents</span>
            <span className="cute-alert-stat__val">{openCount}</span>
          </div>
        </div>

        <div className="cute-alert-stat cute-alert-stat--ack">
          <div className="cute-alert-stat__icon">
            <Clock size={20} />
          </div>
          <div>
            <span className="cute-alert-stat__label">Acknowledged</span>
            <span className="cute-alert-stat__val">{acknowledgedCount}</span>
          </div>
        </div>

        <div className="cute-alert-stat cute-alert-stat--resolved">
          <div className="cute-alert-stat__icon">
            <CheckCircle2 size={20} />
          </div>
          <div>
            <span className="cute-alert-stat__label">Resolved Incidents</span>
            <span className="cute-alert-stat__val">{resolvedCount}</span>
          </div>
        </div>
      </div>

      {/* Main Alert List Card */}
      <Card
        title={isAdmin ? 'Grid Anomaly Incidents & Safety Telemetry 👑' : 'Grid Anomaly Incidents & Safety Telemetry'}
        subtitle={
          isAdmin
            ? 'Automatic threshold breach detection, operator acknowledgment, and administrative resolution notes'
            : 'Threshold breach incident alerts detected on your assigned smart meters'
        }
        icon={<Bell size={22} />}
        action={
          <div className="cute-alerts-top-actions">
            <div className="cute-auto-refresh-pill">
              <span className="cute-pulse-dot" style={{ background: autoRefresh ? '#10B981' : '#8C84A0' }} />
              <span>{autoRefresh ? `Auto-refresh: ${countdown}s` : 'Auto-refresh paused'}</span>
              <button
                type="button"
                className="cute-auto-refresh-btn"
                onClick={() => setAutoRefresh(!autoRefresh)}
              >
                {autoRefresh ? 'Pause' : 'Resume'}
              </button>
            </div>
            <Button
              variant="outline"
              size="sm"
              icon={<RefreshCw size={14} className={refreshing ? 'cute-spin' : ''} />}
              onClick={() => loadAlerts(true)}
              disabled={refreshing}
            >
              Refresh
            </Button>
          </div>
        }
      >
        {/* Filters */}
        <div className="cute-alerts-filter-bar">
          <div className="cute-filter-control">
            <label htmlFor="alert-status-filter">Status:</label>
            <select
              id="alert-status-filter"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="cute-alert-select"
            >
              <option value="ALL">All Statuses ({alerts.length})</option>
              <option value="OPEN">Open ({openCount})</option>
              <option value="ACKNOWLEDGED">Acknowledged ({acknowledgedCount})</option>
              <option value="RESOLVED">Resolved ({resolvedCount})</option>
            </select>
          </div>

          <div className="cute-filter-control">
            <label>Severity:</label>
            <select
              value={severityFilter}
              onChange={(e) => setSeverityFilter(e.target.value)}
              className="cute-alert-select"
            >
              <option value="ALL">All Severities</option>
              <option value="CRITICAL">Critical (&gt; 150% threshold)</option>
              <option value="WARNING">Warning (&gt; 100% threshold)</option>
            </select>
          </div>

          <div className="cute-filter-control">
            <label>Smart Meter:</label>
            <select
              value={meterFilter}
              onChange={(e) => setMeterFilter(e.target.value)}
              className="cute-alert-select"
            >
              <option value="ALL">All Meters</option>
              {meters.map((m) => (
                <option key={m.meterId} value={m.meterId.toString()}>
                  Meter #{m.meterId} ({m.meterNumber})
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* List Content */}
        {loading ? (
          <Loader message="Scanning grid incident telemetry..." />
        ) : error ? (
          <EmptyState
            icon="⚠️"
            title="Failed to Load Alerts"
            description={error}
            actionText="Retry"
            onAction={() => loadAlerts()}
          />
        ) : filteredAlerts.length === 0 ? (
          <EmptyState
            icon="🌸"
            title="No Anomaly Alerts Found"
            description={
              statusFilter !== 'ALL' || severityFilter !== 'ALL' || meterFilter !== 'ALL'
                ? 'No incident alerts match your filter criteria 🔍'
                : 'All monitored meters are operating within normal energy thresholds. Clean telemetry! ✨'
            }
          />
        ) : (
          <div className="cute-alerts-card-list">
            {filteredAlerts.map((alert) => {
              const severity = getSeverity(alert);
              const m = meters.find((item) => item.meterId === alert.meterId);

              return (
                <div
                  key={alert.id}
                  className={`cute-alert-card cute-alert-card--${alert.status.toLowerCase()} cute-alert-card--sev-${severity.toLowerCase()}`}
                >
                  <div className="cute-alert-card__header">
                    <div className="cute-alert-card__tags">
                      <Badge
                        variant={severity === 'CRITICAL' ? 'coral' : 'butter'}
                        size="sm"
                      >
                        {severity === 'CRITICAL' ? '🔥 CRITICAL' : '⚡ WARNING'}
                      </Badge>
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
                      <span className="cute-alert-card__meter-chip">
                        <Gauge size={13} style={{ display: 'inline', marginRight: 4 }} />
                        Meter #{alert.meterId} {m ? `(${m.meterNumber})` : ''}
                      </span>
                    </div>

                    <span className="cute-alert-card__timestamp">
                      <Clock size={12} style={{ display: 'inline', marginRight: 4 }} />
                      {new Date(alert.createdAt).toLocaleString()}
                    </span>
                  </div>

                  <p className="cute-alert-card__message">{alert.message}</p>

                  {alert.status === 'RESOLVED' && (alert.resolutionNotes || alert.resolvedAt) && (
                    <div
                      style={{
                        marginTop: 10,
                        marginBottom: 12,
                        padding: '10px 14px',
                        background: '#ECFDF5',
                        borderRadius: 12,
                        fontSize: 13,
                        color: '#065F46',
                        border: '1px solid #A7F3D0',
                        display: 'flex',
                        flexDirection: 'column',
                        gap: 4,
                      }}
                    >
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 700 }}>
                        <CheckCircle2 size={15} color="#059669" />
                        <span>Resolution Record:</span>
                        {alert.resolvedAt && (
                          <span style={{ fontSize: 11, fontWeight: 500, color: '#047857' }}>
                            Resolved on {new Date(alert.resolvedAt).toLocaleString()}
                          </span>
                        )}
                      </div>
                      {alert.resolutionNotes ? (
                        <p style={{ margin: 0, fontStyle: 'italic', color: '#047857' }}>
                          "{alert.resolutionNotes}"
                        </p>
                      ) : (
                        <p style={{ margin: 0, fontStyle: 'italic', color: '#059669' }}>
                          Resolved without additional notes.
                        </p>
                      )}
                    </div>
                  )}

                  <div className="cute-alert-card__footer">
                    <div className="cute-alert-card__metrics">
                      <span className="cute-metric-chip">
                        Threshold: <strong>{alert.threshold.toFixed(2)} kWh</strong>
                      </span>
                      <span className="cute-metric-chip cute-metric-chip--actual">
                        Observed Consumption: <strong>{alert.actualConsumption.toFixed(2)} kWh</strong>
                      </span>
                      <span className="cute-metric-chip">
                        Excess: <strong>+{(alert.actualConsumption - alert.threshold).toFixed(2)} kWh</strong>
                      </span>
                    </div>

                    <div className="cute-alert-card__actions">
                      {alert.status === 'OPEN' && (
                        <Button
                          variant="secondary"
                          size="sm"
                          icon={<Check size={14} />}
                          onClick={() => handleAcknowledge(alert.id)}
                        >
                          Acknowledge
                        </Button>
                      )}
                      {alert.status !== 'RESOLVED' && isAdmin && (
                        <Button
                          variant="mint"
                          size="sm"
                          icon={<CheckCircle2 size={14} />}
                          onClick={() => handleOpenResolveModal(alert.id)}
                        >
                          Resolve Alert ✨
                        </Button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </Card>

      {/* Admin Resolve Alert Modal */}
      {isAdmin && (
        <Modal
          isOpen={resolveModalOpen}
          onClose={() => setResolveModalOpen(false)}
          title={`Resolve Grid Incident Alert #${selectedAlertId}`}
          subtitle="Record operator actions taken and close this threshold violation"
          footer={
            <>
              <Button variant="ghost" onClick={() => setResolveModalOpen(false)} disabled={resolving}>
                Cancel
              </Button>
              <Button variant="mint" loading={resolving} onClick={handleConfirmResolve}>
                Confirm Resolution ✨
              </Button>
            </>
          }
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <p style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Enter resolution notes describing the corrective actions taken (e.g. transformer load rebalancing, circuit inspection, or false surge verification).
            </p>
            <div className="cute-form-group">
              <label style={{ fontSize: 13, fontWeight: 700, marginBottom: 6, display: 'block' }}>
                Resolution Notes (Optional)
              </label>
              <textarea
                value={resolutionNotes}
                onChange={(e) => setResolutionNotes(e.target.value)}
                placeholder="e.g. Substation engineer inspected breaker; auxiliary line online, load stabilized below 50 kWh."
                rows={4}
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
