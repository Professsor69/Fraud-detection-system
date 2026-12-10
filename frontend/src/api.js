async function request(url, options = {}) {
  const res = await fetch(url, {
    credentials: 'same-origin',
    ...options,
  });

  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const contentType = res.headers.get('content-type') || '';
      if (contentType.includes('application/json')) {
        const data = await res.json();
        message = data.error || data.message || message;
      } else {
        const text = await res.text();
        if (text) message = text;
      }
    } catch {
      // ignore parse errors
    }
    throw new Error(message);
  }

  if (res.status === 204) return null;
  const contentType = res.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    return res.json();
  }
  return res.text();
}

export const api = {
  getMe: () => request('/api/auth/me'),

  login: async (email, password) => {
    const body = new URLSearchParams({ username: email, password });
    const res = await fetch('/api/auth/login', {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: body.toString(),
    });
    if (!res.ok) {
      throw new Error('Invalid credentials or account frozen.');
    }
    return api.getMe();
  },

  register: (payload) =>
    request('/api/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),

  logout: () => request('/api/auth/logout', { method: 'POST' }),

  updateProfile: (payload) =>
    request('/api/user/profile', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),

  getDashboardSummary: () => request('/api/dashboard/summary'),
  getMetrics: () => request('/api/dashboard/metrics'),

  getMyTransactions: () => request('/api/transactions/my-history'),
  submitTransaction: (payload) =>
    request('/api/transactions/request', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),

  disputeTransaction: (id, reason) =>
    request(`/api/transactions/${id}/dispute`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ reason }),
    }),

  getAdminTransactions: ({ status = '', query = '', disputedOnly = false } = {}) => {
    const params = new URLSearchParams();
    if (status) params.set('status', status);
    if (query) params.set('query', query);
    if (disputedOnly) params.set('disputedOnly', 'true');
    const qs = params.toString();
    return request(`/api/admin/transactions${qs ? `?${qs}` : ''}`);
  },

  reviewTransaction: (id, status, notes) =>
    request(`/api/admin/transactions/${id}/review`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status, notes }),
    }),

  generateRandomTransaction: () =>
    request('/api/admin/transactions/random', { method: 'POST' }),

  getAuditLogs: (action = '', actor = '') => {
    const params = new URLSearchParams();
    if (action) params.set('action', action);
    if (actor) params.set('actor', actor);
    const qs = params.toString();
    return request(`/api/admin/audit-logs${qs ? `?${qs}` : ''}`);
  },

  getAnalytics: () => request('/api/admin/analytics'),
  getAdminUsers: () => request('/api/admin/users'),
  setUserLock: (id, locked, reason) =>
    request(`/api/admin/users/${id}/lock`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ locked, reason }),
    }),

  getWatchlist: () => request('/api/admin/watchlist'),
  addWatchlistEntry: (payload) =>
    request('/api/admin/watchlist', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),
  toggleWatchlistEntry: (id, active) =>
    request(`/api/admin/watchlist/${id}`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ active }),
    }),
  deleteWatchlistEntry: (id) =>
    request(`/api/admin/watchlist/${id}`, { method: 'DELETE' }),

  getRules: () => request('/api/admin/rules'),
  updateRules: (payload) =>
    request('/api/admin/rules', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),

  runSimulation: (count = 200) =>
    request(`/api/admin/simulate?count=${count}`, { method: 'POST' }),
};
