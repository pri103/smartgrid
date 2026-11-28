import React, { useState, useEffect } from 'react';
import { metersApi } from '../api/meters';
import { usageApi } from '../api/usage';
import { Meter, MeterReading, UsageRequest, UsageResponse } from '../types';
import { Card, Button, Input, Select, Badge, Table, Loader, EmptyState } from '../components';
import { useAuth } from '../context/AuthContext';
import { toastBus } from '../api/toastBus';
import {
  Activity,
  PlusCircle,
  BarChart3,
  Download,
  Calendar,
  Filter,
  RefreshCw,
  Gauge,
  Sparkles,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import './Usage.css';

export const Usage: React.FC = () => {
  const { user, isAdmin } = useAuth();
  const [activeTab, setActiveTab] = useState<'submit' | 'report'>('report');

  const [meters, setMeters] = useState<Meter[]>([]);
  const [selectedMeterId, setSelectedMeterId] = useState<string>('ALL');
  const [period, setPeriod] = useState<'ALL' | 'DAILY' | 'WEEKLY' | 'MONTHLY'>('ALL');
  const [fromDate, setFromDate] = useState<string>('');
  const [toDate, setToDate] = useState<string>('');

  const [readings, setReadings] = useState<MeterReading[]>([]);
  const [summary, setSummary] = useState<UsageResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [submitting, setSubmitting] = useState<boolean>(false);

  // Form State for Submit Reading
  const [formMeterId, setFormMeterId] = useState<string>('');
  const [formConsumption, setFormConsumption] = useState<string>('');
  const [formTimestamp, setFormTimestamp] = useState<string>('');
  const [formErrors, setFormErrors] = useState<Record<string, string>>({});

  // Load Meters
  useEffect(() => {
    metersApi.getAll().then((data) => {
      setMeters(data);
      if (data.length > 0 && !formMeterId) {
        setFormMeterId(data[0].meterId.toString());
      }
    });
  }, []);

  // Fetch report data
  const loadReportData = async () => {
    setLoading(true);
    try {
      if (selectedMeterId === 'ALL') {
        const all = await usageApi.getAll();
        setReadings(all);
        setSummary(null);
      } else {
        const id = parseInt(selectedMeterId, 10);
        if (period === 'DAILY') {
          const res = await usageApi.getDaily(id);
          setSummary(res);
          setReadings(res.readings || []);
        } else if (period === 'WEEKLY') {
          const res = await usageApi.getWeekly(id);
          setSummary(res);
          setReadings(res.readings || []);
        } else if (period === 'MONTHLY') {
          const res = await usageApi.getMonthly(id);
          setSummary(res);
          setReadings(res.readings || []);
        } else {
          // All for this meter or with date range
          const [summaryData, listData] = await Promise.all([
            usageApi.getSummary(id),
            usageApi.getByMeter(id, fromDate || undefined, toDate || undefined),
          ]);
          setSummary(summaryData);
          setReadings(listData);
        }
      }
    } catch (err: any) {
      toastBus.error('Failed to load usage report telemetry.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReportData();
  }, [selectedMeterId, period]);

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errs: Record<string, string> = {};

    const mId = parseInt(formMeterId, 10);
    const consumptionVal = parseFloat(formConsumption);

    if (isNaN(mId)) errs.meterId = 'Please select a smart meter.';
    if (isNaN(consumptionVal) || consumptionVal < 0) {
      errs.consumption = 'Consumption must be a non-negative number (kWh).';
    }

    setFormErrors(errs);
    if (Object.keys(errs).length > 0) return;

    setSubmitting(true);
    try {
      const payload: UsageRequest = {
        meterId: mId,
        consumption: consumptionVal,
        timestamp: formTimestamp ? new Date(formTimestamp).toISOString() : undefined,
      };

      await usageApi.postUsage(payload);

      // Check if threshold was breached
      const targetMeter = meters.find((m) => m.meterId === mId);
      if (targetMeter && consumptionVal > (targetMeter.threshold || 50)) {
        toastBus.warning(
          `Overload Detected: Reading ${consumptionVal} kWh exceeded threshold of ${targetMeter.threshold} kWh! Anomaly alert generated in ALERT-SERVICE. ⚠️`
        );
      } else {
        toastBus.success(`Telemetry reading of ${consumptionVal} kWh saved successfully! ✨`);
      }

      setFormConsumption('');
      setFormTimestamp('');
      setActiveTab('report');
      loadReportData();
    } catch (err: any) {
      const msg = err.response?.data?.error || 'Failed to submit usage reading.';
      toastBus.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  // Export to CSV
  const handleExportCSV = () => {
    if (readings.length === 0) {
      toastBus.warning('No readings available to export.');
      return;
    }

    const headers = ['Reading ID', 'Meter ID', 'Timestamp', 'Consumption (kWh)'];
    const rows = readings.map((r) => [
      r.id || '',
      r.meterId,
      r.timestamp ? `"${new Date(r.timestamp).toISOString()}"` : '',
      r.consumption,
    ]);

    const csvContent =
      'data:text/csv;charset=utf-8,' +
      [headers.join(','), ...rows.map((e) => e.join(','))].join('\n');

    const encodedUri = encodeURI(csvContent);
    const link = document.createElement('a');
    link.setAttribute('href', encodedUri);
    link.setAttribute(
      'download',
      `smartgrid_usage_export_${selectedMeterId}_${new Date().toISOString().slice(0, 10)}.csv`
    );
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    toastBus.success('Telemetry readings exported to CSV! 📥');
  };

  // Statistics calculation for ALL view
  const totalKWh = summary
    ? summary.totalConsumption
    : readings.reduce((sum, r) => sum + r.consumption, 0);

  const avgKWh = summary
    ? summary.averageConsumption
    : readings.length > 0
    ? totalKWh / readings.length
    : 0;

  const peakKWh = summary
    ? summary.maxConsumption
    : readings.length > 0
    ? Math.max(...readings.map((r) => r.consumption))
    : 0;

  // Chart data
  const chartData = readings
    .slice()
    .reverse()
    .map((r, i) => ({
      name: r.timestamp
        ? new Date(r.timestamp).toLocaleDateString([], { month: 'numeric', day: 'numeric', hour: '2-digit' })
        : `T-${i}`,
      kWh: r.consumption,
      meter: `Meter #${r.meterId}`,
    }));

  const columns = [
    { key: 'id', header: 'ID', width: '70px' },
    {
      key: 'meterId',
      header: 'Meter ID',
      render: (r: MeterReading) => {
        const m = meters.find((meter) => meter.meterId === r.meterId);
        return (
          <span>
            <strong>#{r.meterId}</strong> {m ? `(${m.meterNumber})` : ''}
          </span>
        );
      },
    },
    {
      key: 'timestamp',
      header: 'Recorded Timestamp',
      render: (r: MeterReading) => <span>{new Date(r.timestamp).toLocaleString()}</span>,
    },
    {
      key: 'consumption',
      header: 'Consumption (kWh)',
      render: (r: MeterReading) => {
        const m = meters.find((meter) => meter.meterId === r.meterId);
        const isOver = m && r.consumption > (m.threshold || 50);
        return (
          <strong style={{ color: isOver ? '#B31942' : 'var(--text-main)' }}>
            {r.consumption.toFixed(2)} kWh
          </strong>
        );
      },
    },
    {
      key: 'status',
      header: 'Status',
      render: (r: MeterReading) => {
        const m = meters.find((meter) => meter.meterId === r.meterId);
        const isOver = m && r.consumption > (m.threshold || 50);
        return (
          <Badge variant={isOver ? 'coral' : 'mint'} size="sm">
            {isOver ? 'Overload' : 'Normal'}
          </Badge>
        );
      },
    },
  ];

  return (
    <div className="cute-usage animate-fade-in">
      {/* Top Mode Tabs */}
      <div className="cute-usage-tabs">
        <button
          className={`cute-usage-tab ${activeTab === 'report' ? 'cute-usage-tab--active' : ''}`}
          onClick={() => setActiveTab('report')}
        >
          <BarChart3 size={16} />
          <span>Telemetry & Analytics Report</span>
        </button>
        <button
          className={`cute-usage-tab ${activeTab === 'submit' ? 'cute-usage-tab--active' : ''}`}
          onClick={() => setActiveTab('submit')}
        >
          <PlusCircle size={16} />
          <span>Submit New Reading</span>
        </button>
      </div>

      {activeTab === 'submit' ? (
        /* TAB 1: SUBMIT TELEMETRY FORM */
        <div className="cute-usage-submit-wrapper">
          <Card
            title="Submit Smart Meter Telemetry"
            subtitle="Ingests real-time power consumption data via API Gateway with automated anomaly detection"
            icon={<Activity size={22} />}
          >
            {meters.length === 0 ? (
              <EmptyState
                icon="🌸"
                title="No Meters Available"
                description={
                  isAdmin
                    ? 'No smart meters are registered in the system yet. Please register a meter first.'
                    : 'No smart meters are assigned to your account. You can only record telemetry for your own assigned meters.'
                }
              />
            ) : (
              <form onSubmit={handleFormSubmit} className="cute-usage-form">
                <Select
                  label="Select Smart Meter"
                  value={formMeterId}
                  onChange={(e) => setFormMeterId(e.target.value)}
                  options={meters.map((m) => ({
                    value: m.meterId.toString(),
                    label: `Meter #${m.meterId} — ${m.meterNumber} (${m.location}) • Safety Limit: ${m.threshold || 50} kWh`,
                  }))}
                  error={formErrors.meterId}
                  hint={isAdmin ? 'Target meter must be registered in the grid directory.' : 'You can only submit readings for your assigned smart meters.'}
                  required
                />

                <Input
                  label="Consumption Reading (kWh)"
                  type="number"
                  step="0.01"
                  min="0"
                  placeholder="e.g. 52.40"
                  value={formConsumption}
                  onChange={(e) => setFormConsumption(e.target.value)}
                  error={formErrors.consumption}
                  icon={<Activity size={16} />}
                  hint="Values exceeding the meter's threshold automatically alert operators."
                  required
                />

                <Input
                  label="Timestamp (Optional, defaults to current time)"
                  type="datetime-local"
                  value={formTimestamp}
                  onChange={(e) => setFormTimestamp(e.target.value)}
                  icon={<Calendar size={16} />}
                />

                <div className="cute-usage-form-actions">
                  <Button
                    type="submit"
                    variant="primary"
                    size="lg"
                    loading={submitting}
                    icon={<Sparkles size={16} />}
                  >
                    Record Telemetry Point 🌸
                  </Button>
                </div>
              </form>
            )}
          </Card>
        </div>
      ) : (
        /* TAB 2: ANALYTICS & REPORT */
        <div className="cute-usage-report-wrapper">
          {/* Filter Bar */}
          <Card className="cute-usage-filter-card">
            <div className="cute-usage-filters">
              <div className="cute-filter-item">
                <label className="cute-filter-label">Filter by Meter:</label>
                <select
                  className="cute-filter-select"
                  value={selectedMeterId}
                  onChange={(e) => setSelectedMeterId(e.target.value)}
                >
                  <option value="ALL">All Smart Meters</option>
                  {meters.map((m) => (
                    <option key={m.meterId} value={m.meterId.toString()}>
                      Meter #{m.meterId} — {m.meterNumber}
                    </option>
                  ))}
                </select>
              </div>

              {selectedMeterId !== 'ALL' && (
                <div className="cute-filter-item">
                  <label className="cute-filter-label">Aggregation Window:</label>
                  <div className="cute-period-buttons">
                    {(['ALL', 'DAILY', 'WEEKLY', 'MONTHLY'] as const).map((p) => (
                      <button
                        key={p}
                        className={`cute-period-btn ${period === p ? 'cute-period-btn--active' : ''}`}
                        onClick={() => setPeriod(p)}
                      >
                        {p}
                      </button>
                    ))}
                  </div>
                </div>
              )}

              <div className="cute-filter-actions">
                <Button
                  variant="outline"
                  size="sm"
                  icon={<RefreshCw size={14} className={loading ? 'cute-spin' : ''} />}
                  onClick={loadReportData}
                  disabled={loading}
                >
                  Refresh
                </Button>
                <Button
                  variant="secondary"
                  size="sm"
                  icon={<Download size={14} />}
                  onClick={handleExportCSV}
                >
                  Export CSV
                </Button>
              </div>
            </div>
          </Card>

          {/* Metric Stats Cards */}
          <div className="cute-usage-stats-grid">
            <div className="cute-usage-stat-box">
              <span className="cute-usage-stat-label">Total Consumption</span>
              <span className="cute-usage-stat-val">{totalKWh.toFixed(2)} <small>kWh</small></span>
              <span className="cute-usage-stat-sub">Across {readings.length} readings</span>
            </div>
            <div className="cute-usage-stat-box">
              <span className="cute-usage-stat-label">Average Consumption</span>
              <span className="cute-usage-stat-val">{avgKWh.toFixed(2)} <small>kWh</small></span>
              <span className="cute-usage-stat-sub">Per telemetry reading</span>
            </div>
            <div className="cute-usage-stat-box">
              <span className="cute-usage-stat-label">Peak Reading</span>
              <span className="cute-usage-stat-val" style={{ color: '#B31942' }}>
                {peakKWh.toFixed(2)} <small>kWh</small>
              </span>
              <span className="cute-usage-stat-sub">Maximum observed load</span>
            </div>
          </div>

          {/* Chart Card */}
          <Card
            title={
              selectedMeterId === 'ALL'
                ? 'All Meters Consumption Distribution'
                : `Consumption Trend for Meter #${selectedMeterId} (${period})`
            }
            subtitle="Bar representation of electrical load across readings"
            icon={<BarChart3 size={20} />}
          >
            {chartData.length === 0 ? (
              <div className="cute-chart-empty">
                <span>📊</span>
                <p>No usage telemetry points found for this selection.</p>
              </div>
            ) : (
              <div style={{ width: '100%', height: 280 }}>
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={chartData} margin={{ top: 10, right: 20, left: -10, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#F5EBF0" />
                    <XAxis dataKey="name" stroke="#8C84A0" fontSize={11} tickLine={false} />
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
                    <Bar
                      dataKey="kWh"
                      fill="#FFB6D5"
                      radius={[8, 8, 0, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </Card>

          {/* Detailed Readings Table */}
          <Card
            title="Telemetry Records Log"
            subtitle={`${readings.length} readings loaded`}
            icon={<Activity size={20} />}
          >
            {loading ? (
              <Loader message="Loading usage records..." />
            ) : (
              <Table<MeterReading>
                columns={columns}
                data={readings}
                keyExtractor={(r, idx) => r.id || idx}
                emptyMessage="No usage records match the current filter selection."
              />
            )}
          </Card>
        </div>
      )}
    </div>
  );
};
