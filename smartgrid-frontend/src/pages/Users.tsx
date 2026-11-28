import React, { useState, useEffect } from 'react';
import { authApi } from '../api/auth';
import { metersApi } from '../api/meters';
import { UserDto, Meter, Role } from '../types';
import { Card, Button, Input, Select, Badge, Table, Modal, Loader, EmptyState } from '../components';
import { toastBus } from '../api/toastBus';
import {
  Users as UsersIcon,
  UserPlus,
  ShieldCheck,
  UserCheck,
  Gauge,
  RefreshCw,
  Trash2,
  Sliders,
  Sparkles,
} from 'lucide-react';
import './Users.css';

export const Users: React.FC = () => {
  const [users, setUsers] = useState<UserDto[]>([]);
  const [meters, setMeters] = useState<Meter[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  // Modals
  const [isRegisterOpen, setIsRegisterOpen] = useState(false);
  const [isAssignOpen, setIsAssignOpen] = useState(false);
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);
  const [selectedUser, setSelectedUser] = useState<UserDto | null>(null);

  // Register user form
  const [regForm, setRegForm] = useState({
    username: '',
    email: '',
    password: '',
    role: 'USER' as Role,
  });
  const [submitting, setSubmitting] = useState(false);

  // Assign meters state
  const [selectedMeterIds, setSelectedMeterIds] = useState<number[]>([]);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [uData, mData] = await Promise.all([authApi.getUsers(), metersApi.getAll()]);
      setUsers(uData);
      setMeters(mData);
    } catch (err: any) {
      setError(err.message || 'Failed to fetch users and meters directory.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleOpenAssign = (user: UserDto) => {
    setSelectedUser(user);
    // Find all meters currently assigned to this user
    const currentlyAssigned = meters
      .filter((m) => m.userId === user.id)
      .map((m) => m.meterId);
    setSelectedMeterIds(currentlyAssigned);
    setIsAssignOpen(true);
  };

  const toggleMeterSelection = (meterId: number) => {
    setSelectedMeterIds((prev) =>
      prev.includes(meterId) ? prev.filter((id) => id !== meterId) : [...prev, meterId]
    );
  };

  const handleSaveAssignments = async () => {
    if (!selectedUser) return;
    setSubmitting(true);
    try {
      await metersApi.assignBatch(selectedUser.id, selectedUser.username, selectedMeterIds);
      toastBus.success(`Successfully assigned ${selectedMeterIds.length} meter(s) to ${selectedUser.username}! ✨`);
      setIsAssignOpen(false);
      loadData();
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || 'Failed to update meter assignments.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!regForm.username.trim() || !regForm.email.trim() || !regForm.password.trim()) {
      toastBus.warning('Please fill in all required fields.');
      return;
    }
    setSubmitting(true);
    try {
      await authApi.register(regForm);
      toastBus.success(`User ${regForm.username} registered successfully as ${regForm.role}! 🎉`);
      setIsRegisterOpen(false);
      setRegForm({ username: '', email: '', password: '', role: 'USER' });
      loadData();
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || 'User registration failed.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggleRole = async (user: UserDto) => {
    const newRole: Role = user.role === 'ADMIN' ? 'USER' : 'ADMIN';
    try {
      await authApi.updateUserRole(user.id, newRole);
      toastBus.success(`Updated ${user.username}'s role to ${newRole}! ✨`);
      loadData();
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || 'Failed to update role.');
    }
  };

  const handleDeleteUser = async () => {
    if (!selectedUser) return;
    setSubmitting(true);
    try {
      await authApi.deleteUser(selectedUser.id);
      toastBus.success(`User ${selectedUser.username} removed.`);
      setIsDeleteOpen(false);
      loadData();
    } catch (err: any) {
      toastBus.error(err.response?.data?.error || 'Failed to delete user.');
    } finally {
      setSubmitting(false);
    }
  };

  // Stats
  const totalUsers = users.length;
  const adminCount = users.filter((u) => u.role === 'ADMIN').length;
  const standardCount = users.filter((u) => u.role === 'USER').length;
  const totalMeters = meters.length;

  const columns = [
    { key: 'id', header: 'ID', width: '60px' },
    {
      key: 'username',
      header: 'Username',
      render: (u: UserDto) => <strong>{u.username}</strong>,
    },
    { key: 'email', header: 'Email Address' },
    {
      key: 'role',
      header: 'Role',
      render: (u: UserDto) => (
        <Badge variant={u.role === 'ADMIN' ? 'lavender' : 'mint'} size="sm" dot>
          {u.role}
        </Badge>
      ),
    },
    {
      key: 'meters',
      header: 'Assigned Smart Meters',
      render: (u: UserDto) => {
        const userMeters = meters.filter((m) => m.userId === u.id);
        if (userMeters.length === 0) {
          return <span className="cute-meter-tag--none">No meters assigned</span>;
        }
        return (
          <div className="cute-meters-badge-list">
            {userMeters.map((m) => (
              <span key={m.meterId} className="cute-meter-tag" title={m.location}>
                ⚡ {m.meterNumber}
              </span>
            ))}
          </div>
        );
      },
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right' as const,
      render: (u: UserDto) => (
        <div className="cute-table-actions">
          <Button
            variant="secondary"
            size="sm"
            icon={<Sliders size={13} />}
            onClick={() => handleOpenAssign(u)}
            title="Assign / Reassign Meters"
          >
            Assign Meters
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={() => handleToggleRole(u)}
            title={`Switch to ${u.role === 'ADMIN' ? 'USER' : 'ADMIN'}`}
          >
            {u.role === 'ADMIN' ? 'Set USER' : 'Set ADMIN'}
          </Button>
          <Button
            variant="ghost"
            size="sm"
            icon={<Trash2 size={13} />}
            onClick={() => {
              setSelectedUser(u);
              setIsDeleteOpen(true);
            }}
            title="Delete User"
          />
        </div>
      ),
    },
  ];

  return (
    <div className="cute-users animate-fade-in">
      {/* Stat Cards */}
      <div className="cute-users__stats">
        <div className="cute-user-stat-card cute-user-stat-card--total">
          <div className="cute-user-stat-card__icon">
            <UsersIcon size={22} />
          </div>
          <div className="cute-user-stat-card__content">
            <span className="cute-user-stat-card__label">Total Registered</span>
            <span className="cute-user-stat-card__val">{totalUsers}</span>
          </div>
        </div>

        <div className="cute-user-stat-card cute-user-stat-card--admin">
          <div className="cute-user-stat-card__icon">
            <ShieldCheck size={22} />
          </div>
          <div className="cute-user-stat-card__content">
            <span className="cute-user-stat-card__label">Admins</span>
            <span className="cute-user-stat-card__val">{adminCount}</span>
          </div>
        </div>

        <div className="cute-user-stat-card cute-user-stat-card--user">
          <div className="cute-user-stat-card__icon">
            <UserCheck size={22} />
          </div>
          <div className="cute-user-stat-card__content">
            <span className="cute-user-stat-card__label">Standard Users</span>
            <span className="cute-user-stat-card__val">{standardCount}</span>
          </div>
        </div>

        <div className="cute-user-stat-card cute-user-stat-card--meters">
          <div className="cute-user-stat-card__icon">
            <Gauge size={22} />
          </div>
          <div className="cute-user-stat-card__content">
            <span className="cute-user-stat-card__label">Grid Meters</span>
            <span className="cute-user-stat-card__val">{totalMeters}</span>
          </div>
        </div>
      </div>

      {/* Main Table Card */}
      <Card
        title="User Accounts & Meter Ownership Management"
        subtitle="View all registered users, manage permissions, and assign multiple smart meters per user"
        icon={<UsersIcon size={22} />}
        action={
          <div className="cute-users__top-actions">
            <Button
              variant="outline"
              size="sm"
              icon={<RefreshCw size={14} className={loading ? 'cute-spin' : ''} />}
              onClick={loadData}
              disabled={loading}
            >
              Refresh
            </Button>
            <Button
              variant="primary"
              size="md"
              icon={<UserPlus size={16} />}
              onClick={() => setIsRegisterOpen(true)}
            >
              Register New User 🌸
            </Button>
          </div>
        }
      >
        {loading ? (
          <Loader message="Loading user directory and meter ownership..." />
        ) : error ? (
          <EmptyState
            icon="⚠️"
            title="Unable to Load Users"
            description={error}
            actionText="Try Again"
            onAction={loadData}
          />
        ) : (
          <Table<UserDto>
            columns={columns}
            data={users}
            keyExtractor={(u) => u.id}
            emptyMessage="No registered users found."
          />
        )}
      </Card>

      {/* Modal: Register New User */}
      <Modal
        isOpen={isRegisterOpen}
        onClose={() => setIsRegisterOpen(false)}
        title="Register New User Account"
        subtitle="Provision a new credential in the smartgrid authentication service"
        footer={
          <>
            <Button variant="ghost" onClick={() => setIsRegisterOpen(false)}>
              Cancel
            </Button>
            <Button variant="primary" loading={submitting} onClick={handleRegisterSubmit}>
              Create Account ✨
            </Button>
          </>
        }
      >
        <form onSubmit={handleRegisterSubmit} className="cute-form-stack">
          <Input
            label="Username"
            placeholder="e.g. priya_ops"
            value={regForm.username}
            onChange={(e) => setRegForm({ ...regForm, username: e.target.value })}
            required
          />
          <Input
            label="Email Address"
            type="email"
            placeholder="e.g. priya@gridpulse.com"
            value={regForm.email}
            onChange={(e) => setRegForm({ ...regForm, email: e.target.value })}
            required
          />
          <Input
            label="Password"
            type="password"
            placeholder="Min 6 characters"
            value={regForm.password}
            onChange={(e) => setRegForm({ ...regForm, password: e.target.value })}
            required
          />
          <Select
            label="Account Role"
            value={regForm.role}
            onChange={(e) => setRegForm({ ...regForm, role: e.target.value as Role })}
            options={[
              { value: 'USER', label: 'USER (Can view only own assigned meters & alerts)' },
              { value: 'FACILITY_MANAGER', label: 'FACILITY_MANAGER (Thresholds and alert resolution)' },
              { value: 'ADMIN', label: 'ADMIN (Full system control & incident resolution)' },
            ]}
          />
        </form>
      </Modal>

      {/* Modal: Assign Meters to User */}
      <Modal
        isOpen={isAssignOpen}
        onClose={() => setIsAssignOpen(false)}
        title={`Assign Smart Meters to ${selectedUser?.username}`}
        subtitle={`Select one or multiple meters to allocate ownership to user #${selectedUser?.id}`}
        footer={
          <>
            <Button variant="ghost" onClick={() => setIsAssignOpen(false)}>
              Cancel
            </Button>
            <Button variant="mint" loading={submitting} onClick={handleSaveAssignments}>
              Save Meter Allocations ✨
            </Button>
          </>
        }
      >
        <div style={{ marginBottom: 12 }}>
          <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)' }}>
            Check the meters you want to link to <strong>{selectedUser?.username}</strong>. Unchecking a meter will unassign it from this user.
          </p>
        </div>

        <div className="cute-meter-checkbox-grid">
          {meters.map((meter) => {
            const isSelected = selectedMeterIds.includes(meter.meterId);
            const otherOwner = meter.userId && meter.userId !== selectedUser?.id
              ? users.find((u) => u.id === meter.userId)?.username
              : null;

            return (
              <label
                key={meter.meterId}
                className={`cute-meter-checkbox-item ${
                  isSelected ? 'cute-meter-checkbox-item--selected' : ''
                }`}
              >
                <input
                  type="checkbox"
                  checked={isSelected}
                  onChange={() => toggleMeterSelection(meter.meterId)}
                />
                <div className="cute-meter-checkbox-item__info">
                  <span className="cute-meter-checkbox-item__number">
                    ⚡ {meter.meterNumber}
                  </span>
                  <span className="cute-meter-checkbox-item__meta">
                    📍 {meter.location} ({meter.threshold} kWh)
                  </span>
                  {otherOwner && !isSelected && (
                    <span style={{ fontSize: '0.7rem', color: '#c2410c' }}>
                      Currently owned by: {otherOwner}
                    </span>
                  )}
                </div>
              </label>
            );
          })}
        </div>
      </Modal>

      {/* Modal: Delete User */}
      <Modal
        isOpen={isDeleteOpen}
        onClose={() => setIsDeleteOpen(false)}
        title="Delete User Account?"
        subtitle="This action cannot be undone."
        footer={
          <>
            <Button variant="ghost" onClick={() => setIsDeleteOpen(false)}>
              Cancel
            </Button>
            <Button variant="danger" loading={submitting} onClick={handleDeleteUser}>
              Delete User
            </Button>
          </>
        }
      >
        <p>
          Are you sure you want to delete user <strong>{selectedUser?.username}</strong>? Any meters currently owned by this user will become unassigned.
        </p>
      </Modal>
    </div>
  );
};

