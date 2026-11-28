import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { Meters } from '../pages/Meters';
import { MOCK_ADMIN_TOKEN } from './mocks/handlers';

const renderMeters = (isAdmin = false) => {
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
        <Meters />
      </AuthProvider>
    </MemoryRouter>
  );
};

describe('Meters Page Component', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('renders list of meters fetched from MSW endpoint', async () => {
    renderMeters();

    await waitFor(() => {
      expect(screen.getByText('M001')).toBeInTheDocument();
      expect(screen.getByText('M002')).toBeInTheDocument();
      expect(screen.getByText('M003')).toBeInTheDocument();
    });

    expect(screen.getByText('HQ Substation Alpha')).toBeInTheDocument();
    expect(screen.getByText('Apex Manufacturing')).toBeInTheDocument();
  });

  it('filters meters table rows when searching by keyword', async () => {
    const user = userEvent.setup();
    renderMeters();

    await waitFor(() => {
      expect(screen.getByText('M001')).toBeInTheDocument();
    });

    const searchInput = screen.getByPlaceholderText(/search by meter #/i);
    await user.type(searchInput, 'Alpha');

    expect(screen.getByText('M001')).toBeInTheDocument();
    expect(screen.queryByText('M002')).not.toBeInTheDocument();
    expect(screen.queryByText('M003')).not.toBeInTheDocument();
  });

  it('allows ADMIN to open Register Meter modal and submit new meter', async () => {
    const user = userEvent.setup();
    renderMeters(true);

    await waitFor(() => {
      expect(screen.getByText('M001')).toBeInTheDocument();
    });

    const registerBtn = screen.getByRole('button', { name: /register meter/i });
    expect(registerBtn).toBeInTheDocument();
    await user.click(registerBtn);

    // Modal should now be open
    expect(screen.getByText('Register New Smart Meter')).toBeInTheDocument();

    const meterNumInput = screen.getByPlaceholderText('e.g. M600');
    const locationInput = screen.getByPlaceholderText('e.g. Substation Omega Plot 4');
    const ownerInput = screen.getByPlaceholderText('e.g. GridPulse Operations');

    await user.type(meterNumInput, 'M004');
    await user.type(locationInput, 'Solar Farm Gamma');
    await user.type(ownerInput, 'EcoGrid Power');

    const submitBtn = screen.getByRole('button', { name: /register meter ✨/i });
    await user.click(submitBtn);

    await waitFor(() => {
      expect(screen.queryByText('Register New Smart Meter')).not.toBeInTheDocument();
    });
  });

  it('hides Register Meter action for unauthenticated or non-admin users', async () => {
    renderMeters(false);

    await waitFor(() => {
      expect(screen.getByText('M001')).toBeInTheDocument();
    });

    expect(screen.queryByRole('button', { name: /register meter/i })).not.toBeInTheDocument();
  });
});
