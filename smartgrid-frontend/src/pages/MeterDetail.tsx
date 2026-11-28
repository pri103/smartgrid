import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { metersApi } from '../api/meters';
import { alertsApi } from '../api/alerts';
import { usageApi } from '../api/usage';
import { Meter, MeterReading, Alert } from '../types';
import { Card, Button, Input, Badge, Table, Modal, Loader, EmptyState } from '../components';
import { useAuth } from '../context/AuthContext';
import { toastBus } from '../api/toastBus';
import {
  ArrowLeft,
  Gauge,
  Activity,
  AlertTriangle,
  Calendar,
  Plus,
  Clock,
  CheckCircle2,
  Filter,
  RefreshCw,
} from 'lucide-react';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  ReferenceLine,
} from 'recharts';
import './MeterDetail.css';

export const MeterDetail: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { isAdmin } = useAuth();
  const meterId = id ? parseInt(id, 10) : null;

  const [meter, setMeter] = useState<Meter | null>(null);
  const [readings, setReadings] = useState<MeterReading[]>([]);
  const [alerts, setAlerts] = useState<Alert[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [isForbidden, setIsForbidden] = useState<boolean>(false);

  // Date range filter
  const [fromDate, setFromDate] = useState<string>('');
  const [toDate, setToDate] = useState<string>('');

  // Quick submit reading modal
  const [isSubmitOpen, setIsSubmitOpen] = useState<boolean>(false);
  const [newConsumption, setNewConsumption] = useState<string>('');
  const [submitting, setSubmitting] = useState<boolean>(false);

  const loadData = async () => {
    if (!meterId) return;
    setLoading(true);
    setError(null);
    setIsForbidden(false);

    try {
      const [meterData, readingsData, alertsData] = await Promise.all([
        metersApi.getById(meterId),
        metersApi.getReadings(meterId, fromDate || undefined, toDate || undefined),
        alertsApi.getByMeter(meterId),
      ]);
      setMeter(meterData);
      setReadings(readingsData);
      setAlerts(alertsData);
    } catch (err: any) {
      if (err.response?.status === 403 || err.message?.includes('403') || err.message?.toLowerCase().includes('denied') || err.message?.toLowerCase().includes('forbidden')) {
        setIsForbidden(true);
        setError('Access Restricted: You do not have permission to view telemetry for this smart meter. Only the assigned owner or an administrator can access this meter.');
      } else {
        setError(err.message || `Failed to fetch data for meter #${meterId}`);
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [meterId]);

  const handleApplyFilter = () => {
    loadData();
  };

  const handleResetFilter = () => {
    setFromDate('');
    setToDate('');
    if (meterId) {
      metersApi.getReadings(meterId).then(setReadings);
    }
  };

  const handleQuickSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const val = parseFloat(newConsumption);
    if (isNaN(val) || val < 0) {
      toastBus.warning('Please enter a valid non-negative consumption value.');
      return;
    }

    if (!meterId) return;

    setSubmitting(true);
    try {
      await usageApi.postUsage({
        meterId,
        consumption: val,
      });

      if (meter && val > (meter.threshold || 50)) {
        toastBus.warning(`Reading ${val} kWh exceeded safety threshold ${meter.threshold} kWh! Anomaly alert triggered. ⚠️`);
      } else {
        toastBus.success(`Telemetry reading of ${val} kWh recorded successfully! ✨`);
      }

      setIsSubmitOpen(false);
      setNewConsumption('');
      loadData();
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || 'Failed to submit telemetry reading.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleAcknowledgeAlert = async (alertId: number) => {
    try {
      await alertsApi.acknowledge(alertId);
      toastBus.success(`Alert #${alertId} acknowledged.`);
      if (meterId) alertsApi.getByMeter(meterId).then(setAlerts);
    } catch {
      toastBus.error('Failed to acknowledge alert.');
    }
  };

  const handleResolveAlert = async (alertId: number) => {
    try {
      await alertsApi.resolve(alertId);
      toastBus.success(`Alert #${alertId} resolved! ✨`);
      if (meterId) alertsApi.getByMeter(meterId).then(setAlerts);
    } catch {
      toastBus.error('Failed to resolve alert.');
    }
  };

  if (loading) {
    return <Loader message={`Loading telemetry stream for meter #${meterId}...`} size="lg" />;
  }

  if (isForbidden) {
    return (
      <EmptyState
        icon="🔒"
        title="Access Restricted"
        description={error || 'You do not have permission to view telemetry for this smart meter.'}
        actionText="Back to My Meters"
        onAction={() => navigate('/meters')}
      />
    );
  }

  if (error || !meter) {
    return (
      <EmptyState
        icon="⚠️"
        title="Meter Not Found"
        description={error || `Meter #${meterId} could not be located in the grid registry.`}
        actionText="Back to Meters"
        onAction={() => navigate('/meters')}
      />
    );
  }

  // Chart data
  const chartData = readings
    .slice()
    .reverse()
    .map((r, i) => ({
      time: r.timestamp ? new Date(r.timestamp).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' }) : `T-${i}`,
      consumption: r.consumption,
    }));

  const readingColumns = [
    {
      key: 'timestamp',
      header: 'Timestamp',
      render: (r: MeterReading) => (
        <span>{new Date(r.timestamp).toLocaleString()}</span>
      ),
    },
    {
      key: 'consumption',
      header: 'Consumption (kWh)',
      render: (r: MeterReading) => (
        <strong style={{ color: r.consumption > (meter.threshold || 50) ? '#B31942' : 'var(--text-main)' }}>
          {r.consumption.toFixed(2)} kWh
        </strong>
      ),
    },
    {
      key: 'status',
      header: 'Threshold Status',
      render: (r: MeterReading) => {
        const threshold = meter.threshold || 50;
        const isBreached = r.consumption > threshold;
        return (
          <Badge variant={isBreached ? 'coral' : 'mint'} size="sm">
            {isBreached ? `Overload (+${(r.consumption - threshold).toFixed(1)})` : 'Nominal'}
          </Badge>
        );
      },
    },
  ];

  return (
    <div className="cute-meter-detail animate-fade-in">
      {/* Top back button */}
      <div className="cute-meter-detail__nav">
        <Button
          variant="outline"
          size="sm"
          icon={<ArrowLeft size={16} />}
          onClick={() => navigate('/meters')}
        >
          Back to Directory
        </Button>
      </div>

      {/* Meter Overview Card */}
      <Card
        title={`Smart Meter: ${meter.meterNumber}`}
        subtitle={`Database ID #${meter.meterId} • Registered endpoint`}
        icon={<Gauge size={22} />}
        badge={
          <Badge variant={meter.status.toUpperCase() === 'ACTIVE' ? 'mint' : 'coral'} size="md" dot>
            {meter.status}
          </Badge>
        }
        action={
          <Button
            variant="primary"
            size="md"
            icon={<Plus size={16} />}
            onClick={() => setIsSubmitOpen(true)}
          >
            Submit Reading 🌸
          </Button>
        }
      >
        <div className="cute-meter-meta-grid">
          <div className="cute-meta-item">
            <span className="cute-meta-label">Grid Location</span>
            <span className="cute-meta-value">{meter.location}</span>
          </div>
          <div className="cute-meta-item">
            <span className="cute-meta-label">Operating Entity</span>
            <span className="cute-meta-value">{meter.owner}</span>
          </div>
          <div className="cute-meta-item">
            <span className="cute-meta-label">Safety Threshold</span>
            <span className="cute-meta-value cute-meta-value--highlight">
              {meter.threshold ? meter.threshold.toFixed(2) : '50.00'} kWh
            </span>
          </div>
          <div className="cute-meta-item">
            <span className="cute-meta-label">Total Readings Logged</span>
            <span className="cute-meta-value">{readings.length} telemetry points</span>
          </div>
        </div>
      </Card>

      {/* Timeseries Chart Card */}
      <Card
        title="Consumption Telemetry History"
        subtitle="Time-series load profile with configured threshold boundary line"
        icon={<Activity size={20} />}
      >
        {/* Date Filter Bar */}
        <div className="cute-detail-filter-bar">
          <div className="cute-date-group">
            <span className="cute-date-label">From:</span>
            <input
              type="datetime-local"
              className="cute-date-input"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
            />
          </div>
          <div className="cute-date-group">
            <span className="cute-date-label">To:</span>
            <input
              type="datetime-local"
              className="cute-date-input"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
            />
          </div>
          <div className="cute-date-btn-group">
            <Button variant="secondary" size="sm" onClick={handleApplyFilter} icon={<Filter size={14} />}>
              Filter Range
            </Button>
            {(fromDate || toDate) && (
              <Button variant="ghost" size="sm" onClick={handleResetFilter}>
                Reset
              </Button>
            )}
          </div>
        </div>

        {chartData.length === 0 ? (
          <div className="cute-chart-empty">
            <span>📈</span>
            <p>No telemetry recorded within this filter range.</p>
          </div>
        ) : (
          <div style={{ width: '100%', height: 300, marginTop: 12 }}>
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={chartData} margin={{ top: 10, right: 20, left: -10, bottom: 0 }}>
                <defs>
                  <linearGradient id="meterPinkGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#CDB4F6" stopOpacity={0.6} />
                    <stop offset="95%" stopColor="#FFB6D5" stopOpacity={0.05} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#F5EBF0" />
                <XAxis dataKey="time" stroke="#8C84A0" fontSize={11} tickLine={false} />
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
                />
                <ReferenceLine
                  y={meter.threshold || 50}
                  stroke="#FF6B8B"
                  strokeDasharray="4 4"
                  strokeWidth={2}
                  label={{
                    value: `Threshold (${meter.threshold} kWh)`,
                    fill: '#B31942',
                    fontSize: 12,
                    fontWeight: 700,
                    position: 'insideTopRight',
                  }}
                />
                <Area
                  type="monotone"
                  dataKey="consumption"
                  stroke="#8C5AB5"
                  strokeWidth={3}
                  fillOpacity={1}
                  fill="url(#meterPinkGrad)"
                  dot={{ fill: '#8C5AB5', strokeWidth: 2, r: 4 }}
                  activeDot={{ r: 6, fill: '#552B88' }}
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        )}
      </Card>

      {/* Two Column Section: Readings Table & Specific Alerts */}
      <div className="cute-meter-split-grid">
        {/* Readings Table */}
        <Card
          title="Telemetry Readings"
          subtitle={`${readings.length} raw readings stored`}
          icon={<Clock size={20} />}
        >
          <Table<MeterReading>
            columns={readingColumns}
            data={readings}
            keyExtractor={(r, idx) => r.id || idx}
            emptyMessage="No telemetry readings recorded for this meter yet."
          />
        </Card>

        {/* Meter's Specific Alerts */}
        <Card
          title="Linked Safety Alerts"
          subtitle={`${alerts.length} incident records for this meter`}
          icon={<AlertTriangle size={20} />}
        >
          {alerts.length === 0 ? (
            <div className="cute-chart-empty">
              <span>🌸</span>
              <p>No threshold violations recorded for this meter.</p>
            </div>
          ) : (
            <div className="cute-meter-alerts-list">
              {alerts.map((alert) => (
                <div key={alert.id} className={`cute-alert-row cute-alert-row--${alert.status.toLowerCase()}`}>
                  <div className="cute-alert-row__info">
                    <div className="cute-alert-row__top">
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
                      <span>Reading: <strong style={{ color: '#B31942' }}>{alert.actualConsumption.toFixed(2)} kWh</strong></span>
                    </div>
                  </div>
                  <div className="cute-alert-row__actions">
                    {alert.status === 'OPEN' && (
                      <Button
                        variant="secondary"
                        size="sm"
                        onClick={() => handleAcknowledgeAlert(alert.id)}
                      >
                        Ack
                      </Button>
                    )}
                    {alert.status !== 'RESOLVED' && isAdmin && (
                      <Button
                        variant="mint"
                        size="sm"
                        onClick={() => handleResolveAlert(alert.id)}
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

      {/* Submit Reading Modal */}
      <Modal
        isOpen={isSubmitOpen}
        onClose={() => setIsSubmitOpen(false)}
        title={`Record Reading for ${meter.meterNumber}`}
        subtitle={`Current safety threshold: ${meter.threshold} kWh`}
        footer={
          <>
            <Button variant="ghost" onClick={() => setIsSubmitOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" loading={submitting} onClick={handleQuickSubmit}>
              Submit Telemetry ✨
            </Button>
          </>
        }
      >
        <form onSubmit={handleQuickSubmit} className="cute-form-stack">
          <Input
            label="Energy Consumption (kWh)"
            type="number"
            step="0.01"
            min="0"
            placeholder="e.g. 48.75"
            value={newConsumption}
            onChange={(e) => setNewConsumption(e.target.value)}
            hint={`If consumption exceeds ${meter.threshold} kWh, an anomaly alert will automatically be dispatched to ALERT-SERVICE.`}
            required
            autoFocus
          />
        </form>
      </Modal>
    </div>
  );
};
