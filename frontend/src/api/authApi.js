import { authClient } from './httpClients';

export const authApi = {
  async register(payload) {
    const response = await authClient.post('/api/auth/register', payload);
    return response.data;
  },

  async login(payload) {
    const response = await authClient.post('/api/auth/login', payload);
    return response.data;
  },

  async getCurrentUser() {
    const response = await authClient.get('/api/auth/me');
    return response.data;
  },
};
