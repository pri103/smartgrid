export type Role = 'USER' | 'ADMIN';

export interface User {
  id?: number;
  username: string;
  email: string;
  role: Role;
}

export interface UserDto {
  id: number;
  username: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  id?: number;
  token: string;
  type: string;
  username: string;
  email: string;
  role: Role;
  message: string;
}

export interface Meter {
  meterId: number;
  meterNumber: string;
  location: string;
  owner: string;
  status: string;
  threshold: number;
  userId?: number;
}

export interface MeterRequest {
  meterNumber: string;
  location: string;
  owner: string;
  status?: string;
  threshold?: number;
  userId?: number;
}

export interface MeterReading {
  id?: number;
  meterId: number;
  timestamp: string;
  consumption: number;
}

export interface UsageRequest {
  meterId: number;
  consumption: number;
  timestamp?: string;
}

export interface UsageResponse {
  meterId: number;
  period: string;
  totalReadings: number;
  totalConsumption: number;
  averageConsumption: number;
  maxConsumption: number;
  minConsumption: number;
  readings: MeterReading[];
}

export type AlertStatus = 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';

export interface Alert {
  id: number;
  meterId: number;
  threshold: number;
  actualConsumption: number;
  message: string;
  status: AlertStatus;
  createdAt: string;
  resolutionNotes?: string;
  resolvedAt?: string;
}

export interface AlertRequest {
  meterId: number;
  threshold: number;
  actualConsumption: number;
  message?: string;
  status?: string;
}

export interface DashboardSummary {
  totalMeters: number;
  activeMeters: number;
  inactiveMeters: number;
  totalReadings: number;
  todayConsumption: number;
  totalConsumption: number;
  activeAlertsCount: number;
  recentAlerts: Alert[];
  recentReadings: MeterReading[];
}

export interface Toast {
  id: string;
  message: string;
  type: 'success' | 'warning' | 'error' | 'info';
}
