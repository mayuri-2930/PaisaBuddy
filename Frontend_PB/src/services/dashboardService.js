import api from './api';

// GET DASHBOARD (single source of truth)
export const getDashboard = async () => {
  return await api.get('/dashboard');
};

export const getDashboardAnalytics = async () => api.get('/dashboard/analytics');

export const getMoneyInsights = async () => api.get('/dashboard/insights');
