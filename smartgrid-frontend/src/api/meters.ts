import apiClient from './client';
import { Meter, MeterReading, MeterRequest } from '../types';

export const metersApi = {
  async getAll(): Promise<Meter[]> {
    const res = await apiClient.get<Meter[]>('/meters');
    return res.data;
  },

  async getById(id: number): Promise<Meter> {
    const res = await apiClient.get<Meter>(`/meters/${id}`);
    return res.data;
  },

  async getByNumber(meterNumber: string): Promise<Meter> {
    const res = await apiClient.get<Meter>(`/meters/number/${meterNumber}`);
    return res.data;
  },

  async register(meter: MeterRequest): Promise<Meter> {
    const res = await apiClient.post<Meter>('/meters', meter);
    return res.data;
  },

  async update(id: number, meter: Partial<MeterRequest>): Promise<Meter> {
    const res = await apiClient.put<Meter>(`/meters/${id}`, meter);
    return res.data;
  },

  async delete(id: number): Promise<{ message: string }> {
    const res = await apiClient.delete<{ message: string }>(`/meters/${id}`);
    return res.data;
  },

  async getReadings(meterId: number, from?: string, to?: string): Promise<MeterReading[]> {
    const params: Record<string, string> = {};
    if (from) params.from = from;
    if (to) params.to = to;
    const res = await apiClient.get<MeterReading[]>(`/meters/${meterId}/readings`, { params });
    return res.data;
  },

  async getSummary(): Promise<{ totalMeters: number; activeMeters: number; inactiveMeters: number }> {
    const res = await apiClient.get<{ totalMeters: number; activeMeters: number; inactiveMeters: number }>('/meters/summary');
    return res.data;
  },

  async assign(id: number, userId: number, owner?: string): Promise<Meter> {
    const res = await apiClient.put<Meter>(`/meters/${id}/assign`, { userId, owner });
    return res.data;
  },

  async assignBatch(userId: number, owner: string, meterIds: number[]): Promise<Meter[]> {
    const res = await apiClient.post<Meter[]>('/meters/assign-batch', { userId, owner, meterIds });
    return res.data;
  },

  async updateStatus(id: number, status: 'ACTIVE' | 'INACTIVE'): Promise<Meter> {
    const res = await apiClient.patch<Meter>(`/meters/${id}/status`, { status });
    return res.data;
  },

  async getByUserId(userId: number): Promise<Meter[]> {
    const res = await apiClient.get<Meter[]>(`/meters/user/${userId}`);
    return res.data;
  }
};
