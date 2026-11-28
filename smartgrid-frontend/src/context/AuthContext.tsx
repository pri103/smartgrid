import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { Role, User } from '../types';
import { authApi } from '../api/auth';
import { parseJwt, isTokenExpired } from '../utils/jwt';
import { toastBus } from '../api/toastBus';

interface AuthContextType {
  user: User | null;
  token: string | null;
  isAuthenticated: boolean;
  isAdmin: boolean;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  register: (username: string, email: string, password: string, role?: Role) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [token, setToken] = useState<string | null>(null);
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  const logout = useCallback(() => {
    localStorage.removeItem('smartgrid_token');
    localStorage.removeItem('smartgrid_user');
    localStorage.removeItem('token');
    setToken(null);
    setUser(null);
  }, []);

  // Setup auto-logout timer on valid token
  const scheduleAutoLogout = useCallback((authToken: string) => {
    const decoded = parseJwt(authToken);
    if (!decoded || !decoded.exp) return;

    const remainingMs = decoded.exp * 1000 - Date.now();
    if (remainingMs <= 0) {
      logout();
      toastBus.warning('Your session has expired. Please log in again.');
      return;
    }

    // Cap delay to 32-bit signed integer (~24.8 days) to avoid Node/browser setTimeout overflow
    const maxDelay = 2147483647;
    const delay = Math.min(remainingMs, maxDelay);

    const timer = setTimeout(() => {
      if (isTokenExpired(authToken)) {
        logout();
        toastBus.warning('Session expired. You have been logged out.');
      }
    }, delay);

    return () => clearTimeout(timer);
  }, [logout]);

  // Initial load from localStorage
  useEffect(() => {
    const savedToken = localStorage.getItem('smartgrid_token');
    const savedUserStr = localStorage.getItem('smartgrid_user');

    if (savedToken) {
      if (isTokenExpired(savedToken)) {
        logout();
      } else {
        setToken(savedToken);
        if (savedUserStr) {
          try {
            setUser(JSON.parse(savedUserStr));
          } catch {
            const decoded = parseJwt(savedToken);
            if (decoded) {
              setUser({ id: decoded.userId, username: decoded.sub, email: '', role: decoded.role });
            }
          }
        } else {
          const decoded = parseJwt(savedToken);
          if (decoded) {
            setUser({ id: decoded.userId, username: decoded.sub, email: '', role: decoded.role });
          }
        }
        scheduleAutoLogout(savedToken);
      }
    }
    setLoading(false);
  }, [logout, scheduleAutoLogout]);

  const login = async (username: string, password: string) => {
    try {
      const response = await authApi.login({ username, password });
      const authToken = response.token;

      setToken(authToken);
      const decoded = parseJwt(authToken);
      const currentUser: User = {
        id: response.id || decoded?.userId,
        username: response.username,
        email: response.email,
        role: response.role,
      };
      setUser(currentUser);

      localStorage.setItem('smartgrid_token', authToken);
      localStorage.setItem('smartgrid_user', JSON.stringify(currentUser));
      localStorage.setItem('token', authToken);

      scheduleAutoLogout(authToken);
      toastBus.success(`Welcome back, ${response.username}! ✨`);
    } catch (err: any) {
      const msg = err.response?.data?.error || 'Invalid username or password. Please try again.';
      throw new Error(msg);
    }
  };

  const register = async (username: string, email: string, password: string, role?: Role) => {
    try {
      const response = await authApi.register({ username, email, password, role });
      const authToken = response.token;

      setToken(authToken);
      const decoded = parseJwt(authToken);
      const currentUser: User = {
        id: response.id || decoded?.userId,
        username: response.username,
        email: response.email,
        role: response.role,
      };
      setUser(currentUser);

      localStorage.setItem('smartgrid_token', authToken);
      localStorage.setItem('smartgrid_user', JSON.stringify(currentUser));
      localStorage.setItem('token', authToken);

      scheduleAutoLogout(authToken);
      toastBus.success(`Account registered successfully as ${currentUser.role}! 🎉`);
    } catch (err: any) {
      const msg = err.response?.data?.error || 'Registration failed. Please check your details.';
      throw new Error(msg);
    }
  };

  const isAuthenticated = !!token && !!user;
  const isAdmin = user?.role === 'ADMIN';

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated,
        isAdmin,
        loading,
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
