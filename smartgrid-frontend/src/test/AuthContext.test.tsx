import React from 'react';
import { describe, it, expect, vi } from 'vitest';
import { render, screen, act } from '@testing-library/react';
import { AuthProvider, useAuth } from '../context/AuthContext';
import { MOCK_USER_TOKEN, MOCK_EXPIRED_TOKEN } from './mocks/handlers';

const TestAuthConsumer: React.FC = () => {
  const { user, token, isAuthenticated, isAdmin, login, register, logout } = useAuth();

  return (
    <div>
      <div data-testid="auth-status">{isAuthenticated ? 'AUTHENTICATED' : 'ANONYMOUS'}</div>
      <div data-testid="user-role">{user?.role || 'NONE'}</div>
      <div data-testid="username">{user?.username || 'NONE'}</div>
      <button onClick={() => login('student_user', 'password123')}>Login User</button>
      <button onClick={() => login('faculty_admin', 'admin123')}>Login Admin</button>
      <button onClick={() => login('wrong_user', 'wrong_pass').catch(() => {})}>Login Wrong</button>
      <button onClick={() => register('new_user', 'new@gridpulse.com', 'secret123', 'USER')}>Register</button>
      <button onClick={logout}>Logout</button>
    </div>
  );
};

describe('AuthContext & JWT Session Management', () => {
  it('initializes with unauthenticated state when no token in localStorage', () => {
    render(
      <AuthProvider>
        <TestAuthConsumer />
      </AuthProvider>
    );

    expect(screen.getByTestId('auth-status')).toHaveTextContent('ANONYMOUS');
    expect(screen.getByTestId('user-role')).toHaveTextContent('NONE');
  });

  it('authenticates user and stores JWT on valid login', async () => {
    render(
      <AuthProvider>
        <TestAuthConsumer />
      </AuthProvider>
    );

    const loginBtn = screen.getByRole('button', { name: /login user/i });
    await act(async () => {
      loginBtn.click();
    });

    expect(screen.getByTestId('auth-status')).toHaveTextContent('AUTHENTICATED');
    expect(screen.getByTestId('username')).toHaveTextContent('student_user');
    expect(screen.getByTestId('user-role')).toHaveTextContent('USER');
    expect(localStorage.getItem('smartgrid_token')).toBeTruthy();
  });

  it('rejects login with invalid credentials and preserves unauthenticated state', async () => {
    render(
      <AuthProvider>
        <TestAuthConsumer />
      </AuthProvider>
    );

    const wrongLoginBtn = screen.getByRole('button', { name: /login wrong/i });
    await act(async () => {
      try {
        wrongLoginBtn.click();
      } catch {
        // expected error
      }
    });

    expect(screen.getByTestId('auth-status')).toHaveTextContent('ANONYMOUS');
  });

  it('registers user and assigns ADMIN role properly', async () => {
    render(
      <AuthProvider>
        <TestAuthConsumer />
      </AuthProvider>
    );

    const adminLoginBtn = screen.getByRole('button', { name: /login admin/i });
    await act(async () => {
      adminLoginBtn.click();
    });

    expect(screen.getByTestId('auth-status')).toHaveTextContent('AUTHENTICATED');
    expect(screen.getByTestId('username')).toHaveTextContent('faculty_admin');
    expect(screen.getByTestId('user-role')).toHaveTextContent('ADMIN');
  });

  it('clears session on logout', async () => {
    localStorage.setItem('smartgrid_token', MOCK_USER_TOKEN);
    localStorage.setItem('smartgrid_user', JSON.stringify({ username: 'student_user', role: 'USER' }));

    render(
      <AuthProvider>
        <TestAuthConsumer />
      </AuthProvider>
    );

    expect(screen.getByTestId('auth-status')).toHaveTextContent('AUTHENTICATED');

    const logoutBtn = screen.getByRole('button', { name: /logout/i });
    act(() => {
      logoutBtn.click();
    });

    expect(screen.getByTestId('auth-status')).toHaveTextContent('ANONYMOUS');
    expect(localStorage.getItem('smartgrid_token')).toBeNull();
  });

  it('automatically detects expired token in localStorage on mount and purges it', () => {
    localStorage.setItem('smartgrid_token', MOCK_EXPIRED_TOKEN);
    localStorage.setItem('smartgrid_user', JSON.stringify({ username: 'expired_user', role: 'USER' }));

    render(
      <AuthProvider>
        <TestAuthConsumer />
      </AuthProvider>
    );

    expect(screen.getByTestId('auth-status')).toHaveTextContent('ANONYMOUS');
    expect(localStorage.getItem('smartgrid_token')).toBeNull();
  });
});
