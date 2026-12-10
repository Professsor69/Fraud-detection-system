import React, { useState } from 'react';
import { api } from '../api';

export default function ProfileView({ user, onProfileUpdated, onBack }) {
  const [form, setForm] = useState({
    username: user.username || '',
    fullName: user.fullName || '',
    phoneNumber: user.phoneNumber || '',
    country: user.country || '',
    currentPassword: '',
    newPassword: '',
  });
  const [message, setMessage] = useState({ type: '', text: '' });
  const [saving, setSaving] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setMessage({ type: '', text: '' });
    setSaving(true);
    try {
      const updated = await api.updateProfile(form);
      onProfileUpdated(updated);
      setForm((prev) => ({ ...prev, currentPassword: '', newPassword: '' }));
      setMessage({ type: 'success', text: 'Profile updated successfully!' });
      setTimeout(() => setMessage({ type: '', text: '' }), 3000);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setSaving(false);
    }
  }

  return (
    <div id="profile-view" className="max-w-4xl mx-auto card rounded-xl shadow-lg p-8">
      <h2 className="text-2xl font-semibold mb-2">Manage Your Profile</h2>
      <p className="text-sm text-gray-400 mb-6">
        Account ({user.maskedAccountNumber}) &amp; Phone Number are protected with AES-256-GCM encryption at rest.
      </p>
      <form id="profile-update-form" onSubmit={handleSubmit}>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <div className="mb-4">
            <label htmlFor="profile-username" className="block mb-2 text-sm font-medium text-gray-300">
              Username
            </label>
            <input
              type="text"
              id="profile-username"
              className="w-full p-3 rounded-lg form-input"
              value={form.username}
              onChange={(e) => setForm({ ...form, username: e.target.value })}
              required
            />
          </div>
          <div className="mb-4">
            <label htmlFor="profile-full-name" className="block mb-2 text-sm font-medium text-gray-300">
              Full Name
            </label>
            <input
              type="text"
              id="profile-full-name"
              className="w-full p-3 rounded-lg form-input"
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              required
            />
          </div>
          <div className="mb-4">
            <label htmlFor="profile-email" className="block mb-2 text-sm font-medium text-gray-300">
              Email (Cannot be changed)
            </label>
            <input
              type="email"
              id="profile-email"
              className="w-full p-3 rounded-lg form-input"
              value={user.email}
              disabled
            />
          </div>
          <div className="mb-4">
            <label htmlFor="profile-phone" className="block mb-2 text-sm font-medium text-gray-300">
              Phone Number
            </label>
            <input
              type="tel"
              id="profile-phone"
              className="w-full p-3 rounded-lg form-input"
              value={form.phoneNumber}
              onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })}
            />
          </div>
          <div className="mb-4 md:col-span-2">
            <label htmlFor="profile-country" className="block mb-2 text-sm font-medium text-gray-300">
              Country
            </label>
            <input
              type="text"
              id="profile-country"
              className="w-full p-3 rounded-lg form-input"
              value={form.country}
              onChange={(e) => setForm({ ...form, country: e.target.value })}
              required
            />
          </div>
        </div>

        <hr className="border-gray-600 my-8" />
        <h3 className="text-xl font-semibold mb-4">Security</h3>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <div className="mb-4">
            <label htmlFor="profile-current-password" className="block mb-2 text-sm font-medium text-gray-300">
              Current Password
            </label>
            <input
              type="password"
              id="profile-current-password"
              className="w-full p-3 rounded-lg form-input"
              placeholder="Enter to change password"
              value={form.currentPassword}
              onChange={(e) => setForm({ ...form, currentPassword: e.target.value })}
            />
          </div>
          <div className="mb-4">
            <label htmlFor="profile-new-password" className="block mb-2 text-sm font-medium text-gray-300">
              New Password
            </label>
            <input
              type="password"
              id="profile-new-password"
              className="w-full p-3 rounded-lg form-input"
              placeholder="Enter new password"
              value={form.newPassword}
              onChange={(e) => setForm({ ...form, newPassword: e.target.value })}
            />
          </div>
        </div>

        <div className="flex items-center space-x-4 mt-8">
          <button
            type="submit"
            className="w-full btn-primary text-white font-bold py-3 px-4 rounded-lg"
            disabled={saving}
          >
            {saving ? 'Updating...' : 'Update Profile'}
          </button>
          <button
            type="button"
            id="back-to-dashboard-btn"
            onClick={onBack}
            className="w-full btn-secondary text-white font-bold py-3 px-4 rounded-lg"
          >
            Back to Dashboard
          </button>
        </div>
      </form>

      {message.text && (
        <p
          id="profile-message"
          className={`text-center mt-4 ${message.type === 'error' ? 'text-red-400' : 'text-green-400'}`}
        >
          {message.text}
        </p>
      )}
    </div>
  );
}
