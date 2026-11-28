import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { Login } from '../pages/Login';

const renderLogin = () => {
  return render(
    <MemoryRouter initialEntries={['/login']}>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/" element={<div data-testid="dashboard-page">Dashboard Landing</div>} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>
  );
};

describe('Login Page Component', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('renders login form elements and demo buttons correctly', () => {
    renderLogin();

    expect(screen.getByRole('heading', { name: /smartgrid/i })).toBeInTheDocument();
    expect(screen.getByPlaceholderText(/enter username/i)).toBeInTheDocument();
    expect(screen.getByPlaceholderText(/enter password/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /sign in to smartgrid/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /user: student_user/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /admin: faculty_admin/i })).toBeInTheDocument();
  });

  it('populates username and password inputs when demo button is clicked', async () => {
    const user = userEvent.setup();
    renderLogin();

    const demoUserBtn = screen.getByRole('button', { name: /user: student_user/i });
    await user.click(demoUserBtn);

    const usernameInput = screen.getByPlaceholderText(/enter username/i) as HTMLInputElement;
    const passwordInput = screen.getByPlaceholderText(/enter password/i) as HTMLInputElement;

    expect(usernameInput.value).toBe('student_user');
    expect(passwordInput.value).toBe('password123');
  });

  it('populates admin credentials when demo admin button is clicked', async () => {
    const user = userEvent.setup();
    renderLogin();

    const demoAdminBtn = screen.getByRole('button', { name: /admin: faculty_admin/i });
    await user.click(demoAdminBtn);

    const usernameInput = screen.getByPlaceholderText(/enter username/i) as HTMLInputElement;
    const passwordInput = screen.getByPlaceholderText(/enter password/i) as HTMLInputElement;

    expect(usernameInput.value).toBe('faculty_admin');
    expect(passwordInput.value).toBe('admin123');
  });

  it('successfully logs in with valid credentials and redirects to dashboard', async () => {
    const user = userEvent.setup();
    renderLogin();

    const demoUserBtn = screen.getByRole('button', { name: /user: student_user/i });
    await user.click(demoUserBtn);

    const submitBtn = screen.getByRole('button', { name: /sign in to smartgrid/i });
    await user.click(submitBtn);

    await waitFor(() => {
      expect(screen.getByTestId('dashboard-page')).toBeInTheDocument();
    });

    expect(localStorage.getItem('smartgrid_token')).toBeTruthy();
  });

  it('displays error alert when login credentials are invalid', async () => {
    const user = userEvent.setup();
    renderLogin();

    const usernameInput = screen.getByPlaceholderText(/enter username/i);
    const passwordInput = screen.getByPlaceholderText(/enter password/i);

    await user.type(usernameInput, 'wrong_user');
    await user.type(passwordInput, 'wrong_password');

    const submitBtn = screen.getByRole('button', { name: /sign in to smartgrid/i });
    await user.click(submitBtn);

    await waitFor(() => {
      expect(screen.getByText(/invalid username or password/i)).toBeInTheDocument();
    });
  });
});
