import apiClient from './client';
import { DashboardSummary, MeterReading, UsageRequest, UsageResponse } from '../types';

export const usageApi = {
  async postUsage(data: UsageRequest): Promise<MeterReading> {
    const res = await apiClient.post<MeterReading>('/usage', data);
    return res.data;
  },

  async getByMeter(meterId: number, from?: string, to?: string): Promise<MeterReading[]> {
    const params: Record<string, string> = {};
    if (from) params.from = from;
    if (to) params.to = to;
    const res = await apiClient.get<MeterReading[]>(`/usage/${meterId}`, { params });
    return res.data;
  },

  async getSummary(meterId: number): Promise<UsageResponse> {
    const res = await apiClient.get<UsageResponse>(`/usage/${meterId}/summary`);
    return res.data;
  },

  async getDaily(meterId: number): Promise<UsageResponse> {
    const res = await apiClient.get<UsageResponse>(`/usage/${meterId}/daily`);
    return res.data;
  },

  async getWeekly(meterId: number): Promise<UsageResponse> {
    const res = await apiClient.get<UsageResponse>(`/usage/${meterId}/weekly`);
    return res.data;
  },

  async getMonthly(meterId: number): Promise<UsageResponse> {
    const res = await apiClient.get<UsageResponse>(`/usage/${meterId}/monthly`);
    return res.data;
  },

  async getAll(): Promise<MeterReading[]> {
    const res = await apiClient.get<MeterReading[]>('/usage/all');
    return res.data;
  },

  async getDashboardSummary(): Promise<DashboardSummary> {
    const res = await apiClient.get<DashboardSummary>('/usage/dashboard');
    return res.data;
  }
};
