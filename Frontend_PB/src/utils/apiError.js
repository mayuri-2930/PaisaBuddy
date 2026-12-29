export const apiErrorMessage = (error, fallback) => {
  const data = error?.response?.data;
  if (data?.message && data.message !== 'Request validation failed') return data.message;
  if (data?.errors && typeof data.errors === 'object') {
    const first = Object.values(data.errors).find(Boolean);
    if (first) return first;
  }
  return fallback;
};
