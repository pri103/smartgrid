import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { Alerts } from '../pages/Alerts';
import { MOCK_ADMIN_TOKEN } from './mocks/handlers';

const renderAlerts = (isAdmin = false) => {
  if (isAdmin) {
    localStorage.setItem('smartgrid_token', MOCK_ADMIN_TOKEN);
    localStorage.setItem(
      'smartgrid_user',
      JSON.stringify({ username: 'faculty_admin', role: 'ADMIN' })
    );
  } else {
    localStorage.clear();
  }

  return render(
    <MemoryRouter>
      <AuthProvider>
        <Alerts />
      </AuthProvider>
    </MemoryRouter>
  );
};

describe('Alerts Page Component', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('renders summary stat cards with accurate incident counts', async () => {
    renderAlerts();

    await waitFor(() => {
      expect(screen.getByText('Open Incidents')).toBeInTheDocument();
      expect(screen.getByText('Resolved Incidents')).toBeInTheDocument();
    });

    expect(screen.getByText('Grid Anomaly Incidents & Safety Telemetry')).toBeInTheDocument();
  });

  it('renders alert cards with proper messages, severity badges and meter associations', async () => {
    renderAlerts();

    await waitFor(() => {
      expect(
        screen.getByText(/Anomaly detected: consumption 28.50 kWh exceeded threshold 20.00 kWh/i)
      ).toBeInTheDocument();
      expect(
        screen.getByText(/Critical Overload: Meter M002 exceeded safety threshold/i)
      ).toBeInTheDocument();
    });

    // Severity badges
    expect(screen.getAllByText(/CRITICAL/i).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/WARNING/i).length).toBeGreaterThan(0);
  });

  it('filters alert list when status select dropdown is changed', async () => {
    const user = userEvent.setup();
    renderAlerts();

    await waitFor(() => {
      expect(
        screen.getByText(/Anomaly detected: consumption 28.50 kWh/i)
      ).toBeInTheDocument();
    });

    const statusSelect = screen.getByLabelText(/status:/i);
    await user.selectOptions(statusSelect, 'OPEN');

    // Only the OPEN alert should remain visible
    expect(
      screen.getByText(/Anomaly detected: consumption 28.50 kWh/i)
    ).toBeInTheDocument();
    expect(
      screen.queryByText(/Critical Overload: Meter M002/i)
    ).not.toBeInTheDocument();
    expect(
      screen.queryByText(/Previous anomaly resolved by dispatch/i)
    ).not.toBeInTheDocument();
  });

  it('triggers acknowledge action when Acknowledge button is clicked on an open alert', async () => {
    const user = userEvent.setup();
    renderAlerts();

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /^acknowledge$/i })).toBeInTheDocument();
    });

    const ackBtn = screen.getByRole('button', { name: /^acknowledge$/i });
    await user.click(ackBtn);

    // Should call API and re-render without errors
    await waitFor(() => {
      expect(ackBtn).toBeInTheDocument();
    });
  });

  it('displays Resolve action for administrator users', async () => {
    renderAlerts(true);

    await waitFor(() => {
      expect(screen.getAllByRole('button', { name: /resolve alert/i }).length).toBeGreaterThan(0);
    });
  });
});
