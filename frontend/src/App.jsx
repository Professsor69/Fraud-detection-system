import React, { useEffect, useState } from 'react';
import { api } from './api';
import AuthView from './components/AuthView';
import UserDashboard from './components/UserDashboard';
import AdminDashboard from './components/AdminDashboard';
import ProfileView from './components/ProfileView';

export default function App() {
  const [user, setUser] = useState(null);
  const [checkingSession, setCheckingSession] = useState(true);
  const [showProfile, setShowProfile] = useState(false);
  const [showAbout, setShowAbout] = useState(false);

  useEffect(() => {
    api.getMe()
      .then((u) => setUser(u))
      .catch(() => setUser(null))
      .finally(() => setCheckingSession(false));
  }, []);

  useEffect(() => {
    if (!user && !checkingSession) {
      document.body.classList.add('auth-background');
    } else {
      document.body.classList.remove('auth-background');
    }
  }, [user, checkingSession]);

  async function handleLogout() {
    try {
      await api.logout();
    } finally {
      setUser(null);
      setShowProfile(false);
    }
  }

  const roleLabel = user ? (user.role === 'ROLE_ADMIN' ? 'admin' : 'user') : '';

  return (
    <>
      <div id="app" className="container mx-auto p-4 sm:p-6 lg:p-8 flex-grow">
        <header className="mb-8 flex justify-between items-center">
          <div className="flex items-center space-x-4">
            <span className="text-blue-500 w-10 h-10 flex-shrink-0">
              <svg xmlns="http://www.w3.org/2000/svg" className="w-10 h-10" viewBox="0 0 24 24" fill="currentColor">
                <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 14H9V8h2v8zm4 0h-2V8h2v8z" />
              </svg>
            </span>
            <div>
              <h1 className="text-3xl font-bold text-white">Fraud Detection System</h1>
              <p id="user-info" className="text-gray-400">
                {user ? `Welcome, ${user.username} (${roleLabel})` : 'Please log in to continue.'}
              </p>
            </div>
          </div>

          {user && (
            <div id="user-actions" className="flex items-center space-x-4">
              <button
                type="button"
                id="about-btn"
                onClick={() => setShowAbout(true)}
                className="btn-secondary text-white font-bold py-2 px-4 rounded-lg"
              >
                About
              </button>
              <button
                type="button"
                id="logout-btn"
                onClick={handleLogout}
                className="btn-danger text-white font-bold py-2 px-4 rounded-lg"
              >
                Logout
              </button>
            </div>
          )}
        </header>

        <main>
          {checkingSession ? (
            <div className="card rounded-xl p-8 text-center text-gray-300">Loading session...</div>
          ) : !user ? (
            <AuthView onAuthenticated={(u) => { setUser(u); setShowProfile(false); }} />
          ) : showProfile ? (
            <ProfileView
              user={user}
              onProfileUpdated={(updated) => setUser(updated)}
              onBack={() => setShowProfile(false)}
            />
          ) : user.role === 'ROLE_ADMIN' ? (
            <AdminDashboard />
          ) : (
            <UserDashboard user={user} onOpenProfile={() => setShowProfile(true)} />
          )}

          {showAbout && (
            <div id="about-view">
              <div className="modal-overlay">
                <div className="w-full max-w-3xl card rounded-xl shadow-lg p-8 animated-card">
                  <h2 className="text-2xl font-semibold mb-4">About This Project</h2>
                  <div className="space-y-4 text-gray-300">
                    <p>
                      This <strong className="text-white">Transaction Fraud Detection System</strong> is a full-stack real-time monitoring application built with a <strong className="text-white">Java Spring Boot</strong> backend (<code className="text-blue-300">Controller → Service → Repository</code>) and a <strong className="text-white">React + Thymeleaf</strong> interface.
                    </p>
                    <p>Key features include:</p>
                    <ul className="list-disc list-inside pl-4 space-y-2">
                      <li><strong>Role-Based Access Control:</strong> Separate dashboards and Spring Security guards for regular users and administrators.</li>
                      <li><strong>Rule-Based Detection Engine:</strong> Evaluates every transaction by speed (velocity bursts &amp; impossible travel km/h), amount anomalies, and location risk.</li>
                      <li><strong>AES-256-GCM Storage:</strong> Sensitive financial fields (card numbers, account numbers, merchants, phone numbers) are encrypted at rest in MySQL/JPA.</li>
                      <li><strong>Audit Logging &amp; Telemetry:</strong> Immutable audit logs, live API latency tracking, and server-rendered Thymeleaf compliance reports.</li>
                    </ul>
                  </div>
                  <div className="mt-8 text-center">
                    <button
                      type="button"
                      id="close-about-btn"
                      onClick={() => setShowAbout(false)}
                      className="btn-primary text-white font-bold py-2 px-6 rounded-lg"
                    >
                      Back
                    </button>
                  </div>
                </div>
              </div>
            </div>
          )}
        </main>
      </div>

      {user && (
        <footer id="main-footer" className="text-center p-6 mt-auto text-gray-500 border-t border-gray-800">
          <div className="flex flex-col md:flex-row justify-between items-center max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <p>&copy; 2026 Fraud Detection System. All Rights Reserved.</p>
            <div className="mt-4 md:mt-0">
              <a href="#contact" onClick={(e) => e.preventDefault()} className="mx-2 hover:text-white">Contact Us</a> |
              <a href="#privacy" onClick={(e) => e.preventDefault()} className="mx-2 hover:text-white">Privacy Policy</a> |
              <a href="#terms" onClick={(e) => e.preventDefault()} className="mx-2 hover:text-white">Terms of Service</a>
            </div>
          </div>
        </footer>
      )}
    </>
  );
}
