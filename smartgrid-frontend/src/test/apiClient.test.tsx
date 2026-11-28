import { describe, it, expect, vi, beforeEach } from 'vitest';
import apiClient from '../api/client';
import { toastBus } from '../api/toastBus';
import { http, HttpResponse } from 'msw';
import { server } from './mocks/server';

describe('apiClient Axios Interceptors', () => {
  const API = 'http://localhost:8000';

  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('attaches Authorization Bearer token header when token exists in localStorage', async () => {
    localStorage.setItem('smartgrid_token', 'test_bearer_token_xyz');

    let interceptedAuthHeader: string | null = null;
    server.use(
      http.get(`${API}/test-auth-header`, ({ request }) => {
        interceptedAuthHeader = request.headers.get('Authorization');
        return HttpResponse.json({ success: true });
      })
    );

    const res = await apiClient.get('/test-auth-header');
    expect(res.status).toBe(200);
    expect(interceptedAuthHeader).toBe('Bearer test_bearer_token_xyz');
  });

  it('does not attach Authorization header if no token is stored', async () => {
    let interceptedAuthHeader: string | null = null;
    server.use(
      http.get(`${API}/test-no-auth`, ({ request }) => {
        interceptedAuthHeader = request.headers.get('Authorization');
        return HttpResponse.json({ success: true });
      })
    );

    await apiClient.get('/test-no-auth');
    expect(interceptedAuthHeader).toBeNull();
  });

  it('handles 401 response: clears localStorage and emits warning toast', async () => {
    localStorage.setItem('smartgrid_token', 'expired_token');
    localStorage.setItem('smartgrid_user', JSON.stringify({ username: 'user1' }));

    const toastWarningSpy = vi.fn();
    const unsub = toastBus.subscribe((t) => {
      if (t.type === 'warning') toastWarningSpy(t.message);
    });

    server.use(
      http.get(`${API}/test-401`, () => {
        return HttpResponse.json({ error: 'Token expired' }, { status: 401 });
      })
    );

    try {
      await apiClient.get('/test-401');
    } catch {
      // Expected rejection
    }

    expect(localStorage.getItem('smartgrid_token')).toBeNull();
    expect(localStorage.getItem('smartgrid_user')).toBeNull();
    expect(toastWarningSpy).toHaveBeenCalledWith(
      expect.stringContaining('Session expired or unauthorized')
    );
    unsub();
  });

  it('handles 403 response: triggers permission restriction toast message', async () => {
    const toastWarningSpy = vi.fn();
    const unsub = toastBus.subscribe((t) => {
      if (t.type === 'warning') toastWarningSpy(t.message);
    });

    server.use(
      http.post(`${API}/test-403`, () => {
        return HttpResponse.json(
          { error: 'Access denied: Requires ADMIN role' },
          { status: 403 }
        );
      })
    );

    try {
      await apiClient.post('/test-403', {});
    } catch {
      // Expected rejection
    }

    expect(toastWarningSpy).toHaveBeenCalledWith(
      'Access denied: Requires ADMIN role'
    );
    unsub();
  });

  it('handles 500 response: triggers friendly server error toast message', async () => {
    const toastErrorSpy = vi.fn();
    const unsub = toastBus.subscribe((t) => {
      if (t.type === 'error') toastErrorSpy(t.message);
    });

    server.use(
      http.get(`${API}/test-500`, () => {
        return HttpResponse.json(
          { message: 'Database connection failure downstream' },
          { status: 500 }
        );
      })
    );

    try {
      await apiClient.get('/test-500');
    } catch {
      // Expected rejection
    }

    expect(toastErrorSpy).toHaveBeenCalledWith(
      'Database connection failure downstream'
    );
    unsub();
  });
});
