import React, { useState } from 'react';
import { api } from '../api';

export default function AuthView({ onAuthenticated }) {
  const [tab, setTab] = useState('login');
  const [email, setEmail] = useState('alice@example.com');
  const [password, setPassword] = useState('password123');
  const [loginRole, setLoginRole] = useState('user');
  const [regForm, setRegForm] = useState({
    username: '',
    email: '',
    password: '',
    country: '',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function handleLogin(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const user = await api.login(email, password);
      const actualRole = user.role === 'ROLE_ADMIN' ? 'admin' : 'user';
      if (actualRole !== loginRole) {
        await api.logout().catch(() => {});
        setError('Invalid credentials or role.');
        return;
      }
      onAuthenticated(user);
    } catch {
      setError('Invalid credentials or role.');
    } finally {
      setLoading(false);
    }
  }

  function handleRoleSelect(nextRole) {
    setLoginRole(nextRole);
    setError('');
    if (nextRole === 'admin' && email === 'alice@example.com') {
      setEmail('admin@example.com');
    } else if (nextRole === 'user' && email === 'admin@example.com') {
      setEmail('alice@example.com');
    }
  }

  async function handleRegister(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await api.register(regForm);
      const user = await api.login(regForm.email, regForm.password);
      onAuthenticated(user);
    } catch (err) {
      setError(err.message || 'An account with this email already exists.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div id="auth-view" className="flex flex-col md:flex-row items-center justify-center min-h-[70vh] gap-8 md:gap-16 px-4">
      <div className="w-full max-w-md animated-card rounded-xl shadow-lg p-8">
        <div className="flex justify-center mb-6">
          <button
            type="button"
            id="login-tab-btn"
            onClick={() => { setTab('login'); setError(''); }}
            className={`px-6 py-2 text-lg font-semibold border-b-2 ${
              tab === 'login' ? 'border-blue-500 text-white' : 'border-transparent text-gray-400'
            }`}
          >
            Login
          </button>
          <button
            type="button"
            id="register-tab-btn"
            onClick={() => { setTab('register'); setError(''); }}
            className={`px-6 py-2 text-lg font-semibold border-b-2 ${
              tab === 'register' ? 'border-blue-500 text-white' : 'border-transparent text-gray-400'
            }`}
          >
            Register
          </button>
        </div>

        {tab === 'login' ? (
          <form id="login-form" onSubmit={handleLogin}>
            <div className="mb-4">
              <label htmlFor="login-email" className="block mb-2 text-sm font-medium text-gray-300">
                Email
              </label>
              <input
                type="email"
                id="login-email"
                className="w-full p-3 rounded-lg form-input"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
            <div className="mb-6">
              <label htmlFor="login-password" className="block mb-2 text-sm font-medium text-gray-300">
                Password
              </label>
              <input
                type="password"
                id="login-password"
                className="w-full p-3 rounded-lg form-input"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>
            <div className="mb-4">
              <label htmlFor="login-role" className="block mb-2 text-sm font-medium text-gray-300">
                Role
              </label>
              <select
                id="login-role"
                className="w-full p-3 rounded-lg form-input"
                value={loginRole}
                onChange={(e) => handleRoleSelect(e.target.value)}
              >
                <option value="user">User</option>
                <option value="admin">Admin</option>
              </select>
            </div>
            <button
              type="submit"
              className="w-full btn-primary text-white font-bold py-3 px-4 rounded-lg"
              disabled={loading}
            >
              {loading ? 'Logging in...' : 'Login'}
            </button>
          </form>
        ) : (
          <form id="register-form" onSubmit={handleRegister}>
            <div className="mb-4">
              <label htmlFor="register-username" className="block mb-2 text-sm font-medium text-gray-300">
                Username
              </label>
              <input
                type="text"
                id="register-username"
                className="w-full p-3 rounded-lg form-input"
                value={regForm.username}
                onChange={(e) => setRegForm({ ...regForm, username: e.target.value })}
                required
              />
            </div>
            <div className="mb-4">
              <label htmlFor="register-email" className="block mb-2 text-sm font-medium text-gray-300">
                Email
              </label>
              <input
                type="email"
                id="register-email"
                className="w-full p-3 rounded-lg form-input"
                value={regForm.email}
                onChange={(e) => setRegForm({ ...regForm, email: e.target.value })}
                required
              />
            </div>
            <div className="mb-4">
              <label htmlFor="register-password" className="block mb-2 text-sm font-medium text-gray-300">
                Password
              </label>
              <input
                type="password"
                id="register-password"
                className="w-full p-3 rounded-lg form-input"
                value={regForm.password}
                onChange={(e) => setRegForm({ ...regForm, password: e.target.value })}
                minLength={6}
                required
              />
            </div>
            <div className="mb-6">
              <label htmlFor="register-country" className="block mb-2 text-sm font-medium text-gray-300">
                Country
              </label>
              <input
                type="text"
                id="register-country"
                className="w-full p-3 rounded-lg form-input"
                placeholder="e.g., USA"
                value={regForm.country}
                onChange={(e) => setRegForm({ ...regForm, country: e.target.value })}
                required
              />
            </div>
            <button
              type="submit"
              className="w-full btn-primary text-white font-bold py-3 px-4 rounded-lg"
              disabled={loading}
            >
              {loading ? 'Creating Account...' : 'Create Account'}
            </button>
          </form>
        )}

        {error && <p id="auth-error" className="text-red-500 text-center mt-4">{error}</p>}
      </div>

      <div className="w-full max-w-md text-center md:text-left">
        <h2 className="text-4xl font-bold text-white mb-4">Secure &amp; Seamless</h2>
        <p className="text-gray-300 text-lg">
          Our advanced system monitors transactions in real-time, using intelligent rules to flag suspicious activity instantly. Keep your finances safe with role-based access, AES-256 encrypted storage, and a clear, intuitive interface.
        </p>
      </div>
    </div>
  );
}
