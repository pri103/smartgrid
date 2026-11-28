import apiClient from './client';
import { AuthResponse, UserDto } from '../types';

export const authApi = {
  async register(data: { username: string; email: string; password: string; role?: string }): Promise<AuthResponse> {
    const res = await apiClient.post<AuthResponse>('/auth/register', data);
    return res.data;
  },

  async login(data: { username: string; password: string }): Promise<AuthResponse> {
    const res = await apiClient.post<AuthResponse>('/auth/login', data);
    return res.data;
  },

  async validateToken(): Promise<{ valid: boolean; userId?: number; username: string; role: string }> {
    const res = await apiClient.get<{ valid: boolean; userId?: number; username: string; role: string }>('/auth/validate');
    return res.data;
  },

  async getUsers(): Promise<UserDto[]> {
    const res = await apiClient.get<UserDto[]>('/auth/users');
    return res.data;
  },

  async getUser(id: number): Promise<UserDto> {
    const res = await apiClient.get<UserDto>(`/auth/users/${id}`);
    return res.data;
  },

  async updateUserRole(id: number, role: string): Promise<UserDto> {
    const res = await apiClient.put<UserDto>(`/auth/users/${id}/role`, { role });
    return res.data;
  },

  async deleteUser(id: number): Promise<{ message: string }> {
    const res = await apiClient.delete<{ message: string }>(`/auth/users/${id}`);
    return res.data;
  }
};
