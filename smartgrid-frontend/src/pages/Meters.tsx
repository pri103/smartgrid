import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { metersApi } from '../api/meters';
import { authApi } from '../api/auth';
import { Meter, MeterRequest, UserDto } from '../types';
import { Card, Button, Input, Select, Badge, Table, Modal, Loader, EmptyState } from '../components';
import { useAuth } from '../context/AuthContext';
import { toastBus } from '../api/toastBus';
import {
  Gauge,
  Plus,
  Search,
  Filter,
  Eye,
  Edit2,
  Trash2,
  RefreshCw,
  AlertTriangle,
  Power,
  UserCheck,
} from 'lucide-react';
import './Meters.css';

export const Meters: React.FC = () => {
  const navigate = useNavigate();
  const { user, isAdmin } = useAuth();

  const [meters, setMeters] = useState<Meter[]>([]);
  const [users, setUsers] = useState<UserDto[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  // Filters
  const [search, setSearch] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');

  // Modals state
  const [isRegisterOpen, setIsRegisterOpen] = useState<boolean>(false);
  const [isEditOpen, setIsEditOpen] = useState<boolean>(false);
  const [isDeleteOpen, setIsDeleteOpen] = useState<boolean>(false);
  const [selectedMeter, setSelectedMeter] = useState<Meter | null>(null);

  // Form State
  const [formData, setFormData] = useState<MeterRequest>({
    meterNumber: '',
    location: '',
    owner: '',
    status: 'ACTIVE',
    threshold: 50.0,
    userId: undefined,
  });
  const [formErrors, setFormErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState<boolean>(false);

  const loadMeters = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await metersApi.getAll();
      setMeters(data);
      if (isAdmin) {
        try {
          const userList = await authApi.getUsers();
          setUsers(userList);
        } catch {
          // Non-critical if user list fails
        }
      }
    } catch (err: any) {
      setError(err.message || 'Failed to load smart meters directory.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMeters();
  }, []);

  const validateForm = () => {
    const errs: Record<string, string> = {};
    if (!formData.meterNumber.trim()) errs.meterNumber = 'Meter Number is required.';
    if (!formData.location.trim()) errs.location = 'Location is required.';
    if (!formData.owner.trim()) errs.owner = 'Owner is required.';
    if (formData.threshold === undefined || formData.threshold <= 0) {
      errs.threshold = 'Safety threshold must be a positive number greater than 0.';
    }
    setFormErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleOpenRegister = () => {
    setFormData({
      meterNumber: '',
      location: '',
      owner: '',
      status: 'ACTIVE',
      threshold: 50.0,
      userId: undefined,
    });
    setFormErrors({});
    setIsRegisterOpen(true);
  };

  const handleOpenEdit = (meter: Meter) => {
    setSelectedMeter(meter);
    setFormData({
      meterNumber: meter.meterNumber,
      location: meter.location,
      owner: meter.owner,
      status: meter.status,
      threshold: meter.threshold || 50.0,
      userId: meter.userId,
    });
    setFormErrors({});
    setIsEditOpen(true);
  };

  const handleToggleStatus = async (meter: Meter) => {
    const nextStatus = meter.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await metersApi.updateStatus(meter.meterId, nextStatus);
      toastBus.success(`Meter #${meter.meterId} status changed to ${nextStatus}.`);
      loadMeters();
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || 'Failed to update meter status.');
    }
  };

  const handleOpenDelete = (meter: Meter) => {
    setSelectedMeter(meter);
    setIsDeleteOpen(true);
  };

  const handleRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validateForm()) return;

    setSubmitting(true);
    try {
      await metersApi.register(formData);
      toastBus.success(`Smart meter ${formData.meterNumber} registered successfully! ✨`);
      setIsRegisterOpen(false);
      loadMeters();
    } catch (err: any) {
      const msg = err.response?.data?.error || 'Registration failed.';
      toastBus.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleEditSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedMeter || !validateForm()) return;

    setSubmitting(true);
    try {
      await metersApi.update(selectedMeter.meterId, formData);
      toastBus.success(`Meter #${selectedMeter.meterId} updated! ✨`);
      setIsEditOpen(false);
      loadMeters();
    } catch (err: any) {
      const msg = err.response?.data?.error || 'Update failed.';
      toastBus.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteSubmit = async () => {
    if (!selectedMeter) return;
    setSubmitting(true);
    try {
      await metersApi.delete(selectedMeter.meterId);
      toastBus.success(`Meter #${selectedMeter.meterId} (${selectedMeter.meterNumber}) deleted.`);
      setIsDeleteOpen(false);
      loadMeters();
    } catch (err: any) {
      const msg = err.response?.data?.error || 'Delete failed.';
      toastBus.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  // Filtered List
  const filteredMeters = meters.filter((m) => {
    const matchesSearch =
      m.meterNumber.toLowerCase().includes(search.toLowerCase()) ||
      m.location.toLowerCase().includes(search.toLowerCase()) ||
      m.owner.toLowerCase().includes(search.toLowerCase());

    const matchesStatus =
      statusFilter === 'ALL' || m.status.toUpperCase() === statusFilter.toUpperCase();

    return matchesSearch && matchesStatus;
  });

  const columns = [
    { key: 'meterId', header: 'ID', width: '70px' },
    {
      key: 'meterNumber',
      header: 'Meter Number',
      render: (m: Meter) => <strong>{m.meterNumber}</strong>,
    },
    { key: 'location', header: 'Location' },
    {
      key: 'owner',
      header: isAdmin ? 'Owner / Assigned User' : 'Owner',
      render: (m: Meter) => {
        const assigned = users.find((u) => u.id === m.userId);
        return (
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
            <span>{m.owner}</span>
            {isAdmin && assigned && (
              <Badge variant="lavender" size="sm">
                @{assigned.username}
              </Badge>
            )}
            {isAdmin && !m.userId && (
              <Badge variant="butter" size="sm">
                Unassigned
              </Badge>
            )}
          </div>
        );
      },
    },
    {
      key: 'status',
      header: 'Status',
      render: (m: Meter) => (
        <Badge variant={m.status.toUpperCase() === 'ACTIVE' ? 'mint' : 'coral'} size="sm" dot>
          {m.status}
        </Badge>
      ),
    },
    {
      key: 'threshold',
      header: 'Safety Threshold',
      render: (m: Meter) => (
        <span>
          <strong>{m.threshold ? m.threshold.toFixed(1) : '50.0'}</strong> kWh
        </span>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right' as const,
      render: (m: Meter) => (
        <div className="cute-table-actions">
          <Button
            variant="ghost"
            size="sm"
            icon={<Eye size={14} />}
            onClick={() => navigate(`/meters/${m.meterId}`)}
            title="Inspect Telemetry"
          >
            Telemetry
          </Button>
          {isAdmin && (
            <>
              <Button
                variant="ghost"
                size="sm"
                icon={<Power size={14} color={m.status === 'ACTIVE' ? '#D97706' : '#10B981'} />}
                onClick={() => handleToggleStatus(m)}
                title={m.status === 'ACTIVE' ? 'Deactivate Meter' : 'Activate Meter'}
              />
              <Button
                variant="ghost"
                size="sm"
                icon={<Edit2 size={14} />}
                onClick={() => handleOpenEdit(m)}
                title="Edit Meter"
              />
              <Button
                variant="ghost"
                size="sm"
                icon={<Trash2 size={14} color="#B31942" />}
                onClick={() => handleOpenDelete(m)}
                title="Delete Meter"
              />
            </>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="cute-meters animate-fade-in">
      {/* Top Header Card */}
      <Card
        title={isAdmin ? 'Smart Meter Telemetry Directory 👑' : 'My Smart Meters 🌸'}
        subtitle={
          isAdmin
            ? 'Manage, configure, toggle status, and allocate smart meters across grid substations and registered users'
            : `Your assigned smart meters, locations, safety thresholds, and real-time telemetry (${meters.length} meters)`
        }
        icon={<Gauge size={22} />}
        action={
          <div className="cute-meters__top-actions">
            <Button
              variant="outline"
              size="sm"
              icon={<RefreshCw size={14} className={loading ? 'cute-spin' : ''} />}
              onClick={loadMeters}
              disabled={loading}
            >
              Refresh
            </Button>
            {isAdmin && (
              <Button
                variant="primary"
                size="md"
                icon={<Plus size={16} />}
                onClick={handleOpenRegister}
              >
                Register Meter 🌸
              </Button>
            )}
          </div>
        }
      >
        {/* Search & Filter Bar */}
        <div className="cute-meters__filters-bar">
          <div className="cute-meters__search-input">
            <Input
              placeholder="Search by meter #, location, or owner..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              icon={<Search size={16} />}
            />
          </div>
          <div className="cute-meters__filter-select">
            <Select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              options={[
                { value: 'ALL', label: 'All Statuses' },
                { value: 'ACTIVE', label: 'Active Only' },
                { value: 'INACTIVE', label: 'Inactive Only' },
              ]}
            />
          </div>
        </div>

        {/* Meters Table */}
        {loading ? (
          <Loader message="Loading smart meters..." />
        ) : error ? (
          <EmptyState
            icon="⚠️"
            title="Failed to Load Meters"
            description={error}
            actionText="Try Again"
            onAction={loadMeters}
          />
        ) : (
          <Table<Meter>
            columns={columns}
            data={filteredMeters}
            keyExtractor={(m) => m.meterId}
            emptyMessage={
              search || statusFilter !== 'ALL'
                ? 'No meters matched your filters 🔍'
                : isAdmin
                ? 'No smart meters registered yet. Add one to get started!'
                : 'No smart meters are assigned to your account yet. Contact an administrator to allocate meters.'
            }
          />
        )}
      </Card>

      {/* Modal: Register Meter */}
      <Modal
        isOpen={isRegisterOpen}
        onClose={() => setIsRegisterOpen(false)}
        title="Register New Smart Meter"
        subtitle="Deploy a new telemetry collection endpoint into the smart grid"
        footer={
          <>
            <Button variant="ghost" onClick={() => setIsRegisterOpen(false)}>
              Cancel
            </Button>
            <Button
              variant="primary"
              loading={submitting}
              onClick={handleRegisterSubmit}
            >
              Register Meter ✨
            </Button>
          </>
        }
      >
        <form onSubmit={handleRegisterSubmit} className="cute-form-stack">
          <Input
            label="Meter Number"
            placeholder="e.g. M600"
            value={formData.meterNumber}
            onChange={(e) => setFormData({ ...formData, meterNumber: e.target.value })}
            error={formErrors.meterNumber}
            required
          />
          <Input
            label="Grid Location / Substation"
            placeholder="e.g. Substation Omega Plot 4"
            value={formData.location}
            onChange={(e) => setFormData({ ...formData, location: e.target.value })}
            error={formErrors.location}
            required
          />
          <Input
            label="Infrastructure Owner"
            placeholder="e.g. GridPulse Operations"
            value={formData.owner}
            onChange={(e) => setFormData({ ...formData, owner: e.target.value })}
            error={formErrors.owner}
            required
          />
          {isAdmin && (
            <Select
              label="Assign Meter to User Account"
              value={formData.userId ? formData.userId.toString() : ''}
              onChange={(e) => {
                const uid = e.target.value ? parseInt(e.target.value, 10) : undefined;
                const matched = users.find((u) => u.id === uid);
                setFormData({
                  ...formData,
                  userId: uid,
                  owner: matched ? matched.username : formData.owner,
                });
              }}
              options={[
                { value: '', label: 'Unassigned (General Grid)' },
                ...users.map((u) => ({
                  value: u.id.toString(),
                  label: `${u.username} (${u.role}) - ID #${u.id}`,
                })),
              ]}
              hint="Only the assigned user and administrators will have access to this meter's telemetry."
            />
          )}
          <Input
            label="Safety Consumption Threshold (kWh)"
            type="number"
            step="0.1"
            min="1"
            placeholder="e.g. 50.0"
            value={formData.threshold !== undefined ? formData.threshold : ''}
            onChange={(e) => setFormData({ ...formData, threshold: parseFloat(e.target.value) || 0 })}
            error={formErrors.threshold}
            hint="Telemetry readings crossing this limit will automatically generate anomaly alerts."
            required
          />
          <Select
            label="Operational Status"
            value={formData.status}
            onChange={(e) => setFormData({ ...formData, status: e.target.value })}
            options={[
              { value: 'ACTIVE', label: 'ACTIVE' },
              { value: 'INACTIVE', label: 'INACTIVE' },
            ]}
          />
        </form>
      </Modal>

      {/* Modal: Edit Meter */}
      <Modal
        isOpen={isEditOpen}
        onClose={() => setIsEditOpen(false)}
        title={`Edit Meter #${selectedMeter?.meterId} (${selectedMeter?.meterNumber})`}
        subtitle="Modify location, owner, status, or safety threshold"
        footer={
          <>
            <Button variant="ghost" onClick={() => setIsEditOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" loading={submitting} onClick={handleEditSubmit}>
              Save Changes
            </Button>
          </>
        }
      >
        <form onSubmit={handleEditSubmit} className="cute-form-stack">
          <Input
            label="Grid Location"
            value={formData.location}
            onChange={(e) => setFormData({ ...formData, location: e.target.value })}
            error={formErrors.location}
            required
          />
          <Input
            label="Infrastructure Owner"
            value={formData.owner}
            onChange={(e) => setFormData({ ...formData, owner: e.target.value })}
            error={formErrors.owner}
            required
          />
          {isAdmin && (
            <Select
              label="Assign Meter to User Account"
              value={formData.userId ? formData.userId.toString() : ''}
              onChange={(e) => {
                const uid = e.target.value ? parseInt(e.target.value, 10) : undefined;
                const matched = users.find((u) => u.id === uid);
                setFormData({
                  ...formData,
                  userId: uid,
                  owner: matched ? matched.username : formData.owner,
                });
              }}
              options={[
                { value: '', label: 'Unassigned (General Grid)' },
                ...users.map((u) => ({
                  value: u.id.toString(),
                  label: `${u.username} (${u.role}) - ID #${u.id}`,
                })),
              ]}
              hint="Only the assigned user and administrators will have access to this meter's telemetry."
            />
          )}
          <Input
            label="Safety Threshold (kWh)"
            type="number"
            step="0.1"
            min="1"
            value={formData.threshold !== undefined ? formData.threshold : ''}
            onChange={(e) => setFormData({ ...formData, threshold: parseFloat(e.target.value) || 0 })}
            error={formErrors.threshold}
            required
          />
          <Select
            label="Operational Status"
            value={formData.status}
            onChange={(e) => setFormData({ ...formData, status: e.target.value })}
            options={[
              { value: 'ACTIVE', label: 'ACTIVE' },
              { value: 'INACTIVE', label: 'INACTIVE' },
            ]}
          />
        </form>
      </Modal>

      {/* Modal: Delete Confirmation */}
      <Modal
        isOpen={isDeleteOpen}
        onClose={() => setIsDeleteOpen(false)}
        title="Delete Smart Meter?"
        subtitle="Permanent removal from grid infrastructure"
        footer={
          <>
            <Button variant="ghost" onClick={() => setIsDeleteOpen(false)}>
              Cancel
            </Button>
            <Button variant="danger" loading={submitting} onClick={handleDeleteSubmit}>
              Confirm Delete
            </Button>
          </>
        }
      >
        <div style={{ display: 'flex', gap: 14, alignItems: 'flex-start' }}>
          <div style={{ padding: 10, background: '#FFF0F3', borderRadius: '50%', color: '#B31942' }}>
            <AlertTriangle size={24} />
          </div>
          <div>
            <p style={{ color: 'var(--text-main)', marginBottom: 8, fontWeight: 700 }}>
              Are you sure you want to delete smart meter #{selectedMeter?.meterId} ({selectedMeter?.meterNumber})?
            </p>
            <p style={{ color: 'var(--text-muted)', fontSize: 13, lineHeight: 1.4 }}>
              Deleting this meter will cascade-delete its historical telemetry readings and linked safety alerts from the database.
            </p>
          </div>
        </div>
      </Modal>
    </div>
  );
};
