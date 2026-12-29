import api from './api';

export const getBudgets = async (month) => api.get('/budgets', { params: month ? { month } : {} });

export const saveBudget = async (budget) => api.put('/budgets', budget);

export const deleteBudget = async (id) => api.delete(`/budgets/${id}`);
