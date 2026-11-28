import axios from 'axios';
import { toastBus } from './toastBus';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8000';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 10000,
});

// Request Interceptor: Attach JWT Bearer Token
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('smartgrid_token') || localStorage.getItem('token');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: Redirect on 401, Friendly Toasts on 403/500
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response ? error.response.status : null;
    const errorData = error.response?.data;
    const serverMessage = errorData?.error || errorData?.message;

    const isAuthEndpoint = error.config?.url?.includes('/auth/');
    if (status === 401 && !isAuthEndpoint) {
      localStorage.removeItem('smartgrid_token');
      localStorage.removeItem('smartgrid_user');
      localStorage.removeItem('token');

      // Do not redirect if already on /login or /register
      const currentPath = window.location.pathname;
      if (currentPath !== '/login' && currentPath !== '/register') {
        toastBus.warning('Session expired or unauthorized. Please sign in again.');
        try {
          window.location.href = '/login';
        } catch {
          // jsdom navigation fallback
        }
      }
    } else if (status === 403) {
      const msg = serverMessage || 'Access restricted. You lack permission for this administrative action.';
      toastBus.warning(msg);
    } else if (status && status >= 500) {
      const msg = serverMessage || 'Internal server issue occurred. Downstream services may be busy.';
      toastBus.error(msg);
    }

    return Promise.reject(error);
  }
);

export default apiClient;
