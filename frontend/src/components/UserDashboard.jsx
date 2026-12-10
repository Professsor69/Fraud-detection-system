import React, { useEffect, useState } from 'react';
import { api } from '../api';
import { RiskMeter, StatusBadge, formatCurrency, formatTimestamp } from './RiskBadge';

export function DashboardStats({ summary }) {
  const total = summary ? summary.totalTransactions : 0;
  const approvedAmt = summary ? summary.approvedAmount : 0;
  const flagged = summary ? summary.flagged : 0;

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
      <div className="stat-card p-6 rounded-xl flex items-center justify-between">
        <div>
          <p className="text-sm font-medium text-gray-400">Total Transactions</p>
          <p id="total-transactions-stat" className="text-3xl font-bold">{total}</p>
        </div>
        <span className="text-blue-500">
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="w-8 h-8">
            <path fillRule="evenodd" d="M2 4.75A.75.75 0 012.75 4h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 4.75zM2 10a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 10zm0 5.25a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75a.75.75 0 01-.75-.75z" clipRule="evenodd" />
          </svg>
        </span>
      </div>

      <div className="stat-card p-6 rounded-xl flex items-center justify-between">
        <div>
          <p className="text-sm font-medium text-gray-400">Approved Amount</p>
          <p id="approved-amount-stat" className="text-3xl font-bold text-lime-400">
            {formatCurrency(approvedAmt)}
          </p>
        </div>
        <span className="text-lime-400">
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="w-8 h-8">
            <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.857-9.809a.75.75 0 00-1.214-.882l-3.483 4.79-1.88-1.88a.75.75 0 10-1.06 1.061l2.5 2.5a.75.75 0 001.137-.089l4-5.5z" clipRule="evenodd" />
          </svg>
        </span>
      </div>

      <div className="stat-card p-6 rounded-xl flex items-center justify-between">
        <div>
          <p className="text-sm font-medium text-gray-400">Flagged Transactions</p>
          <p id="flagged-transactions-stat" className="text-3xl font-bold text-red-500">{flagged}</p>
        </div>
        <span className="text-red-500">
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="w-8 h-8">
            <path fillRule="evenodd" d="M8.485 2.495c.673-1.167 2.357-1.167 3.03 0l6.28 10.875c.673 1.167-.17 2.625-1.516 2.625H3.72c-1.347 0-2.189-1.458-1.515-2.625L8.485 2.495zM10 5a.75.75 0 01.75.75v3.5a.75.75 0 01-1.5 0v-3.5A.75.75 0 0110 5zm0 9a1 1 0 100-2 1 1 0 000 2z" clipRule="evenodd" />
          </svg>
        </span>
      </div>
    </div>
  );
}

export default function UserDashboard({ user, onOpenProfile }) {
  const [activeView, setActiveView] = useState('dashboard');
  const [summary, setSummary] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [amount, setAmount] = useState('');
  const [location, setLocation] = useState(user.country || 'USA');
  const [merchantName, setMerchantName] = useState('Online Merchant');
  const [cardNumber, setCardNumber] = useState('4111-8821-9044-4242');
  const [successMsg, setSuccessMsg] = useState('');
  const [errorMsg, setErrorMsg] = useState('');
  const [lastResult, setLastResult] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [disputeTarget, setDisputeTarget] = useState(null);
  const [disputeReason, setDisputeReason] = useState('');

  async function refreshData() {
    try {
      const [sumData, histData] = await Promise.all([
        api.getDashboardSummary(),
        api.getMyTransactions(),
      ]);
      setSummary(sumData);
      setTransactions(histData);
    } catch (err) {
      setErrorMsg(err.message);
    }
  }

  useEffect(() => {
    refreshData();
  }, []);

  async function handleTransactionRequest(e) {
    e.preventDefault();
    setSuccessMsg('');
    setErrorMsg('');
    const parsedAmount = parseFloat(amount);
    if (Number.isNaN(parsedAmount) || parsedAmount <= 0 || !location.trim()) {
      setErrorMsg('Please enter a valid amount and location.');
      return;
    }

    setSubmitting(true);
    try {
      const res = await api.submitTransaction({
        amount: parsedAmount,
        location: location.trim(),
        currency: 'USD',
        merchantName: merchantName.trim(),
        cardNumber: cardNumber.trim(),
      });
      setLastResult(res);
      setAmount('');
      setSuccessMsg(`Transaction ${res.transactionRef} evaluated as ${res.status} in ${res.evaluationTimeMs} ms.`);
      await refreshData();
    } catch (err) {
      setErrorMsg(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDisputeSubmit(e) {
    e.preventDefault();
    if (!disputeTarget || disputeReason.trim().length < 5) return;
    setErrorMsg('');
    setSuccessMsg('');
    try {
      await api.disputeTransaction(disputeTarget.id, disputeReason);
      setDisputeTarget(null);
      setDisputeReason('');
      setSuccessMsg('Verification appeal submitted for administrator review.');
      await refreshData();
    } catch (err) {
      setErrorMsg(err.message);
    }
  }

  return (
    <div id="user-dashboard-container" className="md:flex md:space-x-8">
      <aside id="dashboard-sidebar" className="md:w-1/4 lg:w-1/5 mb-6 md:mb-0">
        <div className="card rounded-xl p-4">
          <nav id="sidebar-nav" className="flex flex-col space-y-2">
            <button
              type="button"
              onClick={() => setActiveView('dashboard')}
              className={`sidebar-nav-btn flex items-center space-x-3 ${activeView === 'dashboard' ? 'active' : ''}`}
            >
              <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" />
              </svg>
              <span>Dashboard</span>
            </button>
            <button
              type="button"
              onClick={() => setActiveView('request')}
              className={`sidebar-nav-btn flex items-center space-x-3 ${activeView === 'request' ? 'active' : ''}`}
            >
              <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3m0 0v3m0-3h3m-3 0H9m12 0a9 9 0 11-18 0 9 9 0 0118 0z" />
              </svg>
              <span>Request Transaction</span>
            </button>
            <button
              type="button"
              onClick={() => { setActiveView('history'); refreshData(); }}
              className={`sidebar-nav-btn flex items-center space-x-3 ${activeView === 'history' ? 'active' : ''}`}
            >
              <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
              </svg>
              <span>Transaction History</span>
            </button>
            <button
              type="button"
              onClick={onOpenProfile}
              className="sidebar-nav-btn flex items-center space-x-3"
            >
              <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
              </svg>
              <span>Manage Profile</span>
            </button>
          </nav>
        </div>
      </aside>

      <div id="dashboard-main-content" className="md:w-3/4 lg:w-4/5">
        {user.accountLocked && (
          <div className="mb-6 p-4 rounded-xl bg-red-950/60 border border-red-600 text-red-200 text-sm">
            Your account is currently frozen for security review. New transactions are blocked.
          </div>
        )}

        {activeView === 'dashboard' && (
          <>
            <DashboardStats summary={summary} />
            <div className="card p-8 rounded-xl mt-8">
              <h2 className="text-3xl font-bold text-white mb-8 text-center">Why Choose Our Platform?</h2>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-8">
                <div className="text-center">
                  <div className="flex justify-center mb-4">
                    <svg className="w-10 h-10 text-blue-400" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M12 6.042A8.967 8.967 0 006 3.75c-1.052 0-2.062.18-3 .512v14.25A8.987 8.987 0 016 18c2.305 0 4.408.867 6 2.292m0-14.25a8.966 8.966 0 016-2.292c1.052 0 2.062.18 3 .512v14.25A8.987 8.987 0 0018 18a8.967 8.967 0 00-6 2.292m0-14.25v14.25" />
                    </svg>
                  </div>
                  <h3 className="text-xl font-semibold mb-2">Real-time Monitoring</h3>
                  <p className="text-gray-400 text-sm">Instantly detect and flag suspicious activities with sub-20ms REST API latency.</p>
                </div>
                <div className="text-center">
                  <div className="flex justify-center mb-4">
                    <svg className="w-10 h-10 text-blue-400" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M15 19.128a9.38 9.38 0 002.625.372 9.337 9.337 0 004.121-.952 4.125 4.125 0 00-7.533-2.493M15 19.128v-.003c0-1.113-.285-2.16-.786-3.07M15 19.128v.106A12.318 12.318 0 018.624 21c-2.331 0-4.512-.645-6.374-1.766l-.001-.109a6.375 6.375 0 0111.964-4.663l.001.109m-8.625-1.066a3.375 3.375 0 116.75 0 3.375 3.375 0 01-6.75 0z" />
                    </svg>
                  </div>
                  <h3 className="text-xl font-semibold mb-2">AES-Encrypted Storage</h3>
                  <p className="text-gray-400 text-sm">Sensitive financial attributes are encrypted at rest in MySQL/JPA via AES-256-GCM.</p>
                </div>
                <div className="text-center">
                  <div className="flex justify-center mb-4">
                    <svg className="w-10 h-10 text-blue-400" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M3.75 13.5l10.5-11.25L12 10.5h8.25L9.75 21.75 12 13.5H3.75z" />
                    </svg>
                  </div>
                  <h3 className="text-xl font-semibold mb-2">Intelligent Rules</h3>
                  <p className="text-gray-400 text-sm">Rule-based engine evaluates speed, amount anomalies, location risk, and watchlists.</p>
                </div>
              </div>
              <div className="max-w-2xl mx-auto mt-12 text-center">
                <h2 className="text-2xl font-bold text-white mb-4">About Our System</h2>
                <p className="text-gray-300">
                  Powered by Java Spring Boot, Spring Data JPA, MySQL, React, and Thymeleaf, FraudShield secures your transactions in real time with role-based access control, appeal workflows, and full audit logging.
                </p>
              </div>
            </div>
          </>
        )}

        {activeView === 'request' && (
          <div className="card rounded-xl shadow-lg p-6">
            <h3 className="text-2xl font-semibold mb-6">Request a New Transaction</h3>
            <form id="transaction-request-form" onSubmit={handleTransactionRequest} className="grid grid-cols-1 md:grid-cols-2 gap-6 items-end">
              <div>
                <label htmlFor="request-amount" className="block mb-2 text-sm font-medium text-gray-300">
                  Amount ($)
                </label>
                <input
                  type="number"
                  id="request-amount"
                  className="w-full p-3 rounded-lg form-input"
                  placeholder="e.g., 250.75"
                  step="0.01"
                  min="0.01"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  required
                />
              </div>
              <div>
                <label htmlFor="request-location" className="block mb-2 text-sm font-medium text-gray-300">
                  Location
                </label>
                <input
                  type="text"
                  id="request-location"
                  className="w-full p-3 rounded-lg form-input"
                  placeholder="e.g., France"
                  value={location}
                  onChange={(e) => setLocation(e.target.value)}
                  required
                />
              </div>
              <div>
                <label htmlFor="request-merchant" className="block mb-2 text-sm font-medium text-gray-300">
                  Merchant (AES-Encrypted)
                </label>
                <input
                  type="text"
                  id="request-merchant"
                  className="w-full p-3 rounded-lg form-input"
                  value={merchantName}
                  onChange={(e) => setMerchantName(e.target.value)}
                />
              </div>
              <div>
                <label htmlFor="request-card" className="block mb-2 text-sm font-medium text-gray-300">
                  Card Number (AES-Encrypted)
                </label>
                <input
                  type="text"
                  id="request-card"
                  className="w-full p-3 rounded-lg form-input"
                  value={cardNumber}
                  onChange={(e) => setCardNumber(e.target.value)}
                />
              </div>
              <button
                type="submit"
                className="w-full btn-primary text-white font-bold py-3 px-4 rounded-lg h-12 md:col-span-2"
                disabled={submitting}
              >
                {submitting ? 'Evaluating...' : 'Submit Request'}
              </button>
            </form>

            {successMsg && <p id="request-success" className="text-green-400 text-center mt-4">{successMsg}</p>}
            {errorMsg && <p className="text-red-400 text-center mt-4">{errorMsg}</p>}

            {lastResult && (
              <div className="mt-6 p-4 rounded-lg bg-gray-900 border border-gray-700">
                <div className="flex flex-wrap justify-between items-center gap-2 mb-2">
                  <span className="font-semibold text-white">{lastResult.transactionRef}</span>
                  <StatusBadge status={lastResult.status} />
                </div>
                <div className="flex flex-wrap items-center gap-6 text-sm text-gray-300">
                  <span>Amount: <strong className="text-white">{formatCurrency(lastResult.amount)}</strong></span>
                  <span className="flex items-center gap-2">Risk Score: <RiskMeter score={lastResult.riskScore} /></span>
                  <span>Card: <strong className="text-white">{lastResult.maskedCardNumber}</strong></span>
                  <span>Check Time: <strong className="text-blue-400">{lastResult.evaluationTimeMs} ms</strong></span>
                </div>
                <div className="mt-3">
                  {lastResult.triggeredRules.length === 0 ? (
                    <span className="rule-chip">CLEAN_TRANSACTION</span>
                  ) : (
                    lastResult.triggeredRules.map((rule, i) => (
                      <span key={i} className="rule-chip">{rule}</span>
                    ))
                  )}
                </div>
              </div>
            )}
          </div>
        )}

        {activeView === 'history' && (
          <div className="card rounded-xl shadow-lg overflow-hidden">
            <div className="p-6 flex justify-between items-center">
              <h2 className="text-2xl font-semibold">My Transaction History</h2>
              <button type="button" onClick={refreshData} className="btn-secondary text-white text-sm font-semibold py-1.5 px-3 rounded-lg">
                Refresh
              </button>
            </div>
            {successMsg && <p className="text-green-400 px-6 pb-3 text-sm">{successMsg}</p>}
            {errorMsg && <p className="text-red-400 px-6 pb-3 text-sm">{errorMsg}</p>}

            <div className="overflow-x-auto">
              <table className="w-full text-sm text-left text-gray-300">
                <thead className="text-xs text-gray-100 uppercase table-header">
                  <tr>
                    <th scope="col" className="px-6 py-3">Transaction ID</th>
                    <th scope="col" className="px-6 py-3">Amount</th>
                    <th scope="col" className="px-6 py-3">Location</th>
                    <th scope="col" className="px-6 py-3">Risk &amp; Rules</th>
                    <th scope="col" className="px-6 py-3">Timestamp</th>
                    <th scope="col" className="px-6 py-3">Status</th>
                    <th scope="col" className="px-6 py-3">Appeal</th>
                  </tr>
                </thead>
                <tbody id="user-transactions-tbody">
                  {transactions.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="text-center p-4">No transactions.</td>
                    </tr>
                  ) : (
                    transactions.map((txn) => (
                      <tr key={txn.id} className="border-b border-gray-700 hover:bg-gray-800">
                        <td className="px-6 py-4">
                          <div>{txn.transactionRef}</div>
                          <div className="text-xs text-gray-500">{txn.maskedCardNumber}</div>
                        </td>
                        <td className="px-6 py-4">{formatCurrency(txn.amount)}</td>
                        <td className="px-6 py-4">{txn.location}</td>
                        <td className="px-6 py-4">
                          <RiskMeter score={txn.riskScore} />
                          <div className="mt-1">
                            {txn.triggeredRules.map((r, i) => (
                              <span key={i} className="rule-chip">{r}</span>
                            ))}
                          </div>
                        </td>
                        <td className="px-6 py-4">{formatTimestamp(txn.timestamp)}</td>
                        <td className="px-6 py-4"><StatusBadge status={txn.status} /></td>
                        <td className="px-6 py-4">
                          {txn.disputed ? (
                            <span className="text-xs text-blue-300">Appealed</span>
                          ) : txn.status !== 'APPROVED' ? (
                            <button
                              type="button"
                              onClick={() => { setDisputeTarget(txn); setDisputeReason(''); }}
                              className="btn-secondary text-white text-xs font-semibold py-1 px-2.5 rounded"
                            >
                              Verify / Appeal
                            </button>
                          ) : (
                            <span className="text-xs text-gray-500">—</span>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {disputeTarget && (
          <div className="modal-overlay">
            <div className="w-full max-w-md card rounded-xl shadow-lg p-6 animated-card">
              <h3 className="text-xl font-semibold mb-2">Submit Verification Appeal</h3>
              <p className="text-sm text-gray-400 mb-4">
                Confirm legitimacy for <strong className="text-white">{disputeTarget.transactionRef}</strong> ({formatCurrency(disputeTarget.amount)} in {disputeTarget.location}).
              </p>
              <form onSubmit={handleDisputeSubmit}>
                <textarea
                  className="w-full p-3 rounded-lg form-input mb-4"
                  rows={3}
                  minLength={5}
                  required
                  placeholder="e.g., Traveling abroad for conference, authorized purchase"
                  value={disputeReason}
                  onChange={(e) => setDisputeReason(e.target.value)}
                />
                <div className="flex justify-end gap-2">
                  <button type="button" onClick={() => setDisputeTarget(null)} className="btn-secondary text-white py-2 px-4 rounded-lg text-sm">
                    Cancel
                  </button>
                  <button type="submit" className="btn-primary text-white font-semibold py-2 px-4 rounded-lg text-sm">
                    Submit Appeal
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
