import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastContainer } from './components/Toast';
import { useToast } from './hooks/useToast';
import { Layout } from './components/Layout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { RoleRoute } from './components/RoleRoute';

import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { Dashboard } from './pages/Dashboard';
import { Meters } from './pages/Meters';
import { MeterDetail } from './pages/MeterDetail';
import { Usage } from './pages/Usage';
import { Alerts } from './pages/Alerts';
import { Profile } from './pages/Profile';
import { Users } from './pages/Users';

function AppContent() {
  const { toasts, removeToast } = useToast();

  return (
    <>
      <Routes>
        {/* Public Authentication Routes */}
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />

        {/* Protected Dashboard & Operations Routes */}
        <Route element={<ProtectedRoute />}>
          <Route element={<Layout />}>
            <Route path="/" element={<Navigate to="/dashboard" replace />} />
            <Route path="/dashboard" element={<Dashboard />} />
            <Route path="/meters" element={<Meters />} />
            <Route path="/meters/:id" element={<MeterDetail />} />
            <Route path="/usage" element={<Usage />} />
            <Route path="/alerts" element={<Alerts />} />
            <Route path="/users" element={<RoleRoute requiredRole="ADMIN"><Users /></RoleRoute>} />
            <Route path="/profile" element={<Profile />} />
          </Route>
        </Route>

        {/* Catch-all redirect */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>

      <ToastContainer toasts={toasts} onDismiss={removeToast} />
    </>
  );
}

export default function App() {
  return (
    <Router>
      <AuthProvider>
        <AppContent />
      </AuthProvider>
    </Router>
  );
}
