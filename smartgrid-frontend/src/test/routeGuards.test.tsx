import React from 'react';
import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { ProtectedRoute } from '../components/ProtectedRoute';
import { RoleRoute } from '../components/RoleRoute';
import { MOCK_USER_TOKEN, MOCK_ADMIN_TOKEN } from './mocks/handlers';

describe('Route Security Guards', () => {
  it('redirects unauthenticated users to /login', () => {
    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>Login Page</div>} />
            <Route element={<ProtectedRoute />}>
              <Route path="/dashboard" element={<div>Protected Dashboard</div>} />
            </Route>
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('Login Page')).toBeInTheDocument();
    expect(screen.queryByText('Protected Dashboard')).not.toBeInTheDocument();
  });

  it('permits authenticated users into protected routes', () => {
    localStorage.setItem('smartgrid_token', MOCK_USER_TOKEN);
    localStorage.setItem('smartgrid_user', JSON.stringify({ username: 'student_user', role: 'USER' }));

    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>Login Page</div>} />
            <Route element={<ProtectedRoute />}>
              <Route path="/dashboard" element={<div>Protected Dashboard</div>} />
            </Route>
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('Protected Dashboard')).toBeInTheDocument();
  });

  it('blocks standard USER from ADMIN routes and displays Access Restricted alert', () => {
    localStorage.setItem('smartgrid_token', MOCK_USER_TOKEN);
    localStorage.setItem('smartgrid_user', JSON.stringify({ username: 'student_user', role: 'USER' }));

    render(
      <MemoryRouter initialEntries={['/admin-meters']}>
        <AuthProvider>
          <Routes>
            <Route
              path="/admin-meters"
              element={
                <RoleRoute requiredRole="ADMIN">
                  <div>Admin Secret Meters</div>
                </RoleRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('Access Restricted')).toBeInTheDocument();
    expect(screen.getByText(/Administrative privileges/)).toBeInTheDocument();
    expect(screen.queryByText('Admin Secret Meters')).not.toBeInTheDocument();
  });

  it('grants ADMIN role access to administrative sections', () => {
    localStorage.setItem('smartgrid_token', MOCK_ADMIN_TOKEN);
    localStorage.setItem('smartgrid_user', JSON.stringify({ username: 'faculty_admin', role: 'ADMIN' }));

    render(
      <MemoryRouter initialEntries={['/admin-meters']}>
        <AuthProvider>
          <Routes>
            <Route
              path="/admin-meters"
              element={
                <RoleRoute requiredRole="ADMIN">
                  <div>Admin Secret Meters</div>
                </RoleRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('Admin Secret Meters')).toBeInTheDocument();
  });
});
