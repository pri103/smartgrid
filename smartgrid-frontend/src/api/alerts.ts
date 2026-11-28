import apiClient from './client';
import { Alert, AlertRequest } from '../types';

export const alertsApi = {
  async getAll(): Promise<Alert[]> {
    const res = await apiClient.get<Alert[]>('/alerts');
    return res.data;
  },

  async getById(id: number): Promise<Alert> {
    const res = await apiClient.get<Alert>(`/alerts/${id}`);
    return res.data;
  },

  async getByMeter(meterId: number): Promise<Alert[]> {
    const res = await apiClient.get<Alert[]>(`/alerts/meter/${meterId}`);
    return res.data;
  },

  async getByStatus(status: string): Promise<Alert[]> {
    const res = await apiClient.get<Alert[]>(`/alerts/status/${status}`);
    return res.data;
  },

  async acknowledge(id: number): Promise<Alert> {
    const res = await apiClient.put<Alert>(`/alerts/${id}/acknowledge`);
    return res.data;
  },

  async resolve(id: number, resolutionNotes?: string): Promise<Alert> {
    const res = await apiClient.put<Alert>(`/alerts/${id}/resolve`, { resolutionNotes });
    return res.data;
  },

  async create(alert: AlertRequest): Promise<Alert> {
    const res = await apiClient.post<Alert>('/alerts', alert);
    return res.data;
  }
};
