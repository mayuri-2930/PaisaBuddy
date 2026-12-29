// src/services/transactionService.js
import api from './api';

export const getTransactions = async (filters = {}) => api.get('/transaction', { params: filters });

export const addTransaction  = async (transaction) => api.post('/transaction', transaction);

export const addCredit = async (credit) => api.post('/transaction/credit', credit);

export const updateTransaction = async (id, transaction) => api.put(`/transaction/${id}`, transaction);

export const deleteTransaction = async (id) => api.delete(`/transaction/${id}`);
