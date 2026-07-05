// src/services/reservedService.js
import api from './api';

export const getReservedList = async () => api.get('/reserved');

export const checkReservedFit = async (payload) => api.post('/reserved/check', payload);

export const addReserved = async (reserved, deferToNextMonth = false) =>
  api.post(`/reserved?deferToNextMonth=${deferToNextMonth}`, reserved);

export const markReservedPaid = async (id) => api.put(`/reserved/${id}/pay`);

export const deleteReserved = async (id) => api.delete(`/reserved/${id}`);