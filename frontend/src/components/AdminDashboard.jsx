import React, { useEffect, useState } from 'react';
import { api } from '../api';
import { DashboardStats } from './UserDashboard';
import { RiskMeter, StatusBadge, formatCurrency, formatTimestamp } from './RiskBadge';

function HorizontalBarChart({ title, items, barColor = '#3B82F6' }) {
  const maxVal = Math.max(1, ...items.map((i) => i.value));
  return (
    <div className="card rounded-xl p-5">
      <h4 className="text-base font-semibold text-white mb-4">{title}</h4>
      {items.length === 0 ? (
        <p className="text-sm text-gray-400">No data recorded yet.</p>
      ) : (
        <div className="space-y-3">
          {items.map((item) => (
            <div key={item.label}>
              <div className="flex justify-between text-xs text-gray-300 mb-1">
                <span className="truncate pr-2">{item.label}</span>
                <span className="font-semibold text-white">{item.value}{item.suffix || ''}</span>
              </div>
              <div className="w-full h-2.5 bg-gray-800 rounded-full overflow-hidden">
                <div
                  className="h-full rounded-full transition-all duration-300"
                  style={{
                    width: `${Math.max(4, Math.round((item.value / maxVal) * 100))}%`,
                    backgroundColor: item.color || barColor,
                  }}
                />
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default function AdminDashboard() {
  const [adminTab, setAdminTab] = useState('transactions');
  const [summary, setSummary] = useState(null);
  const [metrics, setMetrics] = useState(null);
  const [analytics, setAnalytics] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [disputedOnly, setDisputedOnly] = useState(false);

  const [auditLogs, setAuditLogs] = useState([]);
  const [auditActionFilter, setAuditActionFilter] = useState('');
  const [users, setUsers] = useState([]);
  const [watchlist, setWatchlist] = useState([]);
  const [watchForm, setWatchForm] = useState({
    entryType: 'IP_ADDRESS',
    matchValue: '',
    reason: '',
  });

  const [rules, setRules] = useState(null);
  const [simReport, setSimReport] = useState(null);
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  async function loadAll(
    filter = statusFilter,
    query = searchQuery,
    disputed = disputedOnly,
    action = auditActionFilter
  ) {
    try {
      const [sumData, metData, anaData, txnData, logData, userData, watchData, ruleData] =
        await Promise.all([
          api.getDashboardSummary(),
          api.getMetrics(),
          api.getAnalytics(),
          api.getAdminTransactions({ status: filter, query, disputedOnly: disputed }),
          api.getAuditLogs(action, ''),
          api.getAdminUsers(),
          api.getWatchlist(),
          api.getRules(),
        ]);
      setSummary(sumData);
      setMetrics(metData);
      setAnalytics(anaData);
      setTransactions(txnData);
      setAuditLogs(logData);
      setUsers(userData);
      setWatchlist(watchData);
      setRules(ruleData);
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    }
  }

  useEffect(() => {
    loadAll();
  }, []);

  async function applyTransactionFilters(nextStatus = statusFilter, nextQuery = searchQuery, nextDisputed = disputedOnly) {
    setStatusFilter(nextStatus);
    setSearchQuery(nextQuery);
    setDisputedOnly(nextDisputed);
    const txns = await api.getAdminTransactions({
      status: nextStatus,
      query: nextQuery,
      disputedOnly: nextDisputed,
    });
    setTransactions(txns);
  }

  async function handleAuditFilter(action) {
    setAuditActionFilter(action);
    const logs = await api.getAuditLogs(action, '');
    setAuditLogs(logs);
  }

  async function handleReview(id, status) {
    setBusy(true);
    setFeedback({ type: '', text: '' });
    try {
      await api.reviewTransaction(id, status, `Admin action -> ${status}`);
      await loadAll();
      setFeedback({ type: 'success', text: `Transaction #${id} marked ${status} and audit logged.` });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function handleAddRandom() {
    setBusy(true);
    setFeedback({ type: '', text: '' });
    try {
      const created = await api.generateRandomTransaction();
      await loadAll();
      setFeedback({
        type: 'success',
        text: `Added ${created.transactionRef} (${formatCurrency(created.amount)} in ${created.location}) -> ${created.status} (${created.evaluationTimeMs} ms)`,
      });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function handleToggleUserLock(u) {
    setBusy(true);
    setFeedback({ type: '', text: '' });
    try {
      const nextLocked = !u.accountLocked;
      await api.setUserLock(
        u.id,
        nextLocked,
        nextLocked ? 'Suspicious activity detected by SOC analyst' : 'Verified by administrator'
      );
      await loadAll();
      setFeedback({
        type: 'success',
        text: `${u.email} ${nextLocked ? 'frozen' : 'unfrozen'} and recorded in audit trail.`,
      });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function handleAddWatchlist(e) {
    e.preventDefault();
    setBusy(true);
    setFeedback({ type: '', text: '' });
    try {
      await api.addWatchlistEntry(watchForm);
      setWatchForm({ entryType: 'IP_ADDRESS', matchValue: '', reason: '' });
      await loadAll();
      setFeedback({ type: 'success', text: 'Watchlist entry added and enforced immediately.' });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function handleToggleWatchlist(entry) {
    setBusy(true);
    try {
      await api.toggleWatchlistEntry(entry.id, !entry.active);
      await loadAll();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function handleDeleteWatchlist(entry) {
    setBusy(true);
    try {
      await api.deleteWatchlistEntry(entry.id);
      await loadAll();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function handleSaveRules(e) {
    e.preventDefault();
    setBusy(true);
    setFeedback({ type: '', text: '' });
    try {
      const updated = await api.updateRules({
        ...rules,
        highAmountThreshold: Number(rules.highAmountThreshold),
        criticalAmountThreshold: Number(rules.criticalAmountThreshold),
        velocityWindowSeconds: Number(rules.velocityWindowSeconds),
        velocityMaxCount: Number(rules.velocityMaxCount),
        maxTravelSpeedKmh: Number(rules.maxTravelSpeedKmh),
        foreignLocationRiskPoints: Number(rules.foreignLocationRiskPoints),
        reviewRiskThreshold: Number(rules.reviewRiskThreshold),
        flagRiskThreshold: Number(rules.flagRiskThreshold),
      });
      setRules(updated);
      await loadAll();
      setFeedback({ type: 'success', text: 'Fraud rule thresholds updated & audit logged.' });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  async function handleRunSimulation(count) {
    setBusy(true);
    setFeedback({ type: '', text: '' });
    try {
      const report = await api.runSimulation(count);
      setSimReport(report);
      await loadAll();
      setFeedback({
        type: 'success',
        text: `Benchmark (${report.totalSimulated} txns): ${report.precisionPercent}% precision, median ${report.medianCheckLatencyMs} ms/check.`,
      });
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  }

  const activeAlerts = transactions.filter((t) => t.status === 'FLAGGED' || t.disputed).slice(0, 3);

  return (
    <div id="admin-dashboard-view">
      <DashboardStats summary={summary} />

      {activeAlerts.length > 0 && (
        <div className="mt-6 p-4 rounded-xl bg-red-950/35 border border-red-700/60 flex flex-wrap items-center justify-between gap-3">
          <div className="text-sm">
            <span className="font-bold text-red-400 mr-2">ACTIVE ALERTS ({activeAlerts.length}):</span>
            <span className="text-gray-200">
              {activeAlerts
                .map((a) => `${a.transactionRef} (${a.username} • ${formatCurrency(a.amount)} • ${a.location}${a.disputed ? ' • APPEALED' : ''})`)
                .join('  |  ')}
            </span>
          </div>
          <button
            type="button"
            onClick={() => { setAdminTab('transactions'); applyTransactionFilters('FLAGGED', '', false); }}
            className="btn-danger text-white text-xs font-bold py-1.5 px-3 rounded-lg"
          >
            Inspect Flagged
          </button>
        </div>
      )}

      <div className="flex flex-wrap items-center justify-between gap-4 my-6">
        <div>
          <h2 className="text-2xl font-semibold">Admin Review Panel</h2>
          {metrics && (
            <p className="text-xs text-gray-400 mt-1">
              Median API Latency: <span className="text-lime-400 font-semibold">{metrics.medianApiLatencyMs} ms</span>
              {' '}&bull; P95: {metrics.p95ApiLatencyMs} ms &bull; Avg Check: {metrics.averageFraudCheckMs} ms &bull; AES-256-GCM Storage Active
            </p>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <a
            href="/api/admin/transactions/export"
            className="btn-secondary text-white font-semibold py-2 px-3 rounded-lg text-sm"
          >
            Export CSV
          </a>
          <a
            href="/admin/audit-report"
            target="_blank"
            rel="noreferrer"
            className="btn-secondary text-white font-semibold py-2 px-3 rounded-lg text-sm"
          >
            Thymeleaf Audit Report
          </a>
          <button
            type="button"
            id="add-transaction-btn"
            onClick={handleAddRandom}
            disabled={busy}
            className="btn-primary text-white font-bold py-2 px-4 rounded-lg text-sm"
          >
            Add Random Transaction
          </button>
        </div>
      </div>

      <div className="flex flex-wrap gap-2 mb-4">
        {[
          ['transactions', `Transactions (${transactions.length})`],
          ['analytics', 'Analytics'],
          ['watchlist', `Users & Watchlist (${watchlist.length})`],
          ['audit', `Audit Logs (${auditLogs.length})`],
          ['rules', 'Rule Engine & Benchmark'],
        ].map(([key, label]) => (
          <button
            key={key}
            type="button"
            onClick={() => setAdminTab(key)}
            className={`px-4 py-2 rounded-lg text-sm font-semibold ${
              adminTab === key ? 'bg-blue-600 text-white' : 'bg-gray-800 text-gray-300 hover:bg-gray-700'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {feedback.text && (
        <p className={`mb-4 text-sm font-medium ${feedback.type === 'error' ? 'text-red-400' : 'text-green-400'}`}>
          {feedback.text}
        </p>
      )}

      {adminTab === 'transactions' && (
        <div className="card rounded-xl shadow-lg overflow-hidden">
          <div className="p-4 flex flex-wrap justify-between items-center gap-3 border-b border-gray-700">
            <input
              type="text"
              placeholder="Search ref, user, location, merchant..."
              className="form-input rounded-lg px-3 py-1.5 text-sm w-full sm:w-72"
              value={searchQuery}
              onChange={(e) => applyTransactionFilters(statusFilter, e.target.value, disputedOnly)}
            />
            <div className="flex flex-wrap items-center gap-3">
              <label className="flex items-center space-x-2 text-xs text-gray-300 cursor-pointer">
                <input
                  type="checkbox"
                  checked={disputedOnly}
                  onChange={(e) => applyTransactionFilters(statusFilter, searchQuery, e.target.checked)}
                />
                <span>Appealed Only</span>
              </label>
              <select
                className="form-input rounded-lg px-3 py-1.5 text-sm"
                value={statusFilter}
                onChange={(e) => applyTransactionFilters(e.target.value, searchQuery, disputedOnly)}
              >
                <option value="">All Statuses</option>
                <option value="FLAGGED">Flagged</option>
                <option value="PENDING">Pending</option>
                <option value="APPROVED">Approved</option>
              </select>
            </div>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left text-gray-300">
              <thead className="text-xs text-gray-100 uppercase table-header">
                <tr>
                  <th scope="col" className="px-6 py-3">Transaction ID</th>
                  <th scope="col" className="px-6 py-3">User</th>
                  <th scope="col" className="px-6 py-3">Amount</th>
                  <th scope="col" className="px-6 py-3">Location</th>
                  <th scope="col" className="px-6 py-3">Risk &amp; Rules</th>
                  <th scope="col" className="px-6 py-3">Timestamp</th>
                  <th scope="col" className="px-6 py-3">Status</th>
                  <th scope="col" className="px-6 py-3">Actions</th>
                </tr>
              </thead>
              <tbody id="admin-transactions-tbody">
                {transactions.length === 0 ? (
                  <tr>
                    <td colSpan={8} className="text-center p-4">No transactions found.</td>
                  </tr>
                ) : (
                  transactions.map((txn) => (
                    <tr key={txn.id} className="border-b border-gray-700 hover:bg-gray-800">
                      <td className="px-6 py-4">
                        <div>{txn.transactionRef}</div>
                        <div className="text-xs text-gray-500">{txn.maskedCardNumber}</div>
                        {txn.disputed && (
                          <div className="text-xs text-amber-400 mt-1">Appeal: {txn.disputeReason}</div>
                        )}
                      </td>
                      <td className="px-6 py-4">{txn.username}</td>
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
                        <div className="flex space-x-2">
                          <button
                            type="button"
                            disabled={busy || txn.status === 'APPROVED'}
                            onClick={() => handleReview(txn.id, 'APPROVED')}
                            className="approve-btn btn-success text-white text-xs font-bold py-1 px-2 rounded"
                          >
                            Approve
                          </button>
                          <button
                            type="button"
                            disabled={busy || txn.status === 'FLAGGED'}
                            onClick={() => handleReview(txn.id, 'FLAGGED')}
                            className="flag-btn btn-danger text-white text-xs font-bold py-1 px-2 rounded"
                          >
                            Flag
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {adminTab === 'analytics' && analytics && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <HorizontalBarChart
            title="Transaction Verdict Distribution"
            items={[
              { label: 'APPROVED', value: analytics.statusCounts.APPROVED || 0, color: '#10B981' },
              { label: 'PENDING REVIEW', value: analytics.statusCounts.PENDING || 0, color: '#F59E0B' },
              { label: 'FLAGGED FRAUD', value: analytics.statusCounts.FLAGGED || 0, color: '#EF4444' },
            ]}
          />
          <HorizontalBarChart
            title="Risk Score Buckets"
            items={analytics.riskDistribution.map((b, idx) => ({
              label: b.label,
              value: b.count,
              color: idx === 3 ? '#EF4444' : idx === 2 ? '#F59E0B' : idx === 1 ? '#38BDF8' : '#10B981',
            }))}
          />
          <HorizontalBarChart
            title="Triggered Fraud Rule Frequency"
            barColor="#3B82F6"
            items={Object.entries(analytics.ruleHits).map(([label, value]) => ({ label, value }))}
          />
          <HorizontalBarChart
            title="Top Locations by Volume"
            barColor="#8B5CF6"
            items={analytics.topLocations.map((l) => ({
              label: `${l.location} (${l.flaggedCount} flagged)`,
              value: l.totalCount,
              color: l.flaggedCount > 0 ? '#F59E0B' : '#3B82F6',
            }))}
          />
        </div>
      )}

      {adminTab === 'watchlist' && (
        <div className="space-y-6">
          <div className="card rounded-xl shadow-lg p-6">
            <h3 className="text-xl font-semibold mb-4">Add Watchlist / Blocklist Rule</h3>
            <form onSubmit={handleAddWatchlist} className="grid grid-cols-1 md:grid-cols-4 gap-4 items-end">
              <div>
                <label className="block text-xs text-gray-400 mb-1">Type</label>
                <select
                  className="w-full p-2.5 rounded-lg form-input"
                  value={watchForm.entryType}
                  onChange={(e) => setWatchForm({ ...watchForm, entryType: e.target.value })}
                >
                  <option value="IP_ADDRESS">IP Address</option>
                  <option value="MERCHANT">Merchant Name</option>
                  <option value="CARD_NUMBER">Card / Last 4</option>
                  <option value="LOCATION">Location / Country</option>
                </select>
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Match Value</label>
                <input
                  type="text"
                  required
                  placeholder="e.g., 198.51.100.66 or RoguePay"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={watchForm.matchValue}
                  onChange={(e) => setWatchForm({ ...watchForm, matchValue: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Reason</label>
                <input
                  type="text"
                  required
                  placeholder="e.g., Confirmed chargeback ring"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={watchForm.reason}
                  onChange={(e) => setWatchForm({ ...watchForm, reason: e.target.value })}
                />
              </div>
              <button type="submit" disabled={busy} className="btn-primary text-white font-bold py-2.5 px-4 rounded-lg">
                Add to Blocklist
              </button>
            </form>

            <div className="overflow-x-auto mt-6">
              <table className="w-full text-sm text-left text-gray-300">
                <thead className="text-xs text-gray-100 uppercase table-header">
                  <tr>
                    <th className="px-4 py-3">Type</th>
                    <th className="px-4 py-3">Value</th>
                    <th className="px-4 py-3">Reason</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {watchlist.map((w) => (
                    <tr key={w.id} className="border-b border-gray-700">
                      <td className="px-4 py-3"><span className="rule-chip">{w.entryType}</span></td>
                      <td className="px-4 py-3 font-medium text-white">{w.matchValue}</td>
                      <td className="px-4 py-3">{w.reason}</td>
                      <td className="px-4 py-3">
                        <span className={w.active ? 'status-flagged font-semibold' : 'text-gray-500'}>
                          {w.active ? 'Active' : 'Disabled'}
                        </span>
                      </td>
                      <td className="px-4 py-3 flex gap-2">
                        <button
                          type="button"
                          onClick={() => handleToggleWatchlist(w)}
                          className="btn-secondary text-white text-xs py-1 px-2.5 rounded"
                        >
                          {w.active ? 'Disable' : 'Enable'}
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDeleteWatchlist(w)}
                          className="btn-danger text-white text-xs py-1 px-2.5 rounded"
                        >
                          Remove
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card rounded-xl shadow-lg overflow-hidden">
            <div className="p-4 border-b border-gray-700">
              <h3 className="text-lg font-semibold">User Risk &amp; Account Freeze Control</h3>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-sm text-left text-gray-300">
                <thead className="text-xs text-gray-100 uppercase table-header">
                  <tr>
                    <th className="px-6 py-3">User</th>
                    <th className="px-6 py-3">Email</th>
                    <th className="px-6 py-3">Country</th>
                    <th className="px-6 py-3">Txns / Flagged</th>
                    <th className="px-6 py-3">Status</th>
                    <th className="px-6 py-3">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {users.map((u) => (
                    <tr key={u.id} className="border-b border-gray-700">
                      <td className="px-6 py-3 font-medium text-white">{u.username}</td>
                      <td className="px-6 py-3">{u.email}</td>
                      <td className="px-6 py-3">{u.country}</td>
                      <td className="px-6 py-3">{u.transactionCount} / <span className="text-red-400">{u.flaggedCount}</span></td>
                      <td className="px-6 py-3">
                        {u.accountLocked ? (
                          <span className="status-flagged font-semibold">Frozen</span>
                        ) : (
                          <span className="status-approved font-semibold">Active</span>
                        )}
                      </td>
                      <td className="px-6 py-3">
                        {u.role === 'ROLE_ADMIN' ? (
                          <span className="text-xs text-gray-500">Protected</span>
                        ) : (
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => handleToggleUserLock(u)}
                            className={`${u.accountLocked ? 'btn-success' : 'btn-danger'} text-white text-xs font-bold py-1 px-3 rounded`}
                          >
                            {u.accountLocked ? 'Unfreeze' : 'Freeze Account'}
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {adminTab === 'audit' && (
        <div className="card rounded-xl shadow-lg overflow-hidden">
          <div className="p-4 flex flex-wrap justify-between items-center gap-3 border-b border-gray-700">
            <span className="text-sm text-gray-300 font-medium">Security &amp; Decision Audit Trail</span>
            <div className="flex items-center gap-2">
              <a
                href="/api/admin/audit-logs/export"
                className="btn-secondary text-white text-xs font-semibold py-1.5 px-3 rounded-lg"
              >
                Export Audit CSV
              </a>
              <select
                className="form-input rounded-lg px-3 py-1.5 text-sm"
                value={auditActionFilter}
                onChange={(e) => handleAuditFilter(e.target.value)}
              >
                <option value="">All Events</option>
                <option value="FRAUD_FLAGGED">FRAUD_FLAGGED</option>
                <option value="TRANSACTION_APPROVED">TRANSACTION_APPROVED</option>
                <option value="TRANSACTION_HELD_FOR_REVIEW">TRANSACTION_HELD_FOR_REVIEW</option>
                <option value="USER_DISPUTE_SUBMITTED">USER_DISPUTE_SUBMITTED</option>
                <option value="ADMIN_TXN_APPROVED">ADMIN_TXN_APPROVED</option>
                <option value="ADMIN_TXN_FLAGGED">ADMIN_TXN_FLAGGED</option>
                <option value="WATCHLIST_ENTRY_ADDED">WATCHLIST_ENTRY_ADDED</option>
                <option value="USER_ACCOUNT_LOCKED">USER_ACCOUNT_LOCKED</option>
                <option value="RULE_CONFIG_UPDATED">RULE_CONFIG_UPDATED</option>
                <option value="SIMULATION_EXECUTED">SIMULATION_EXECUTED</option>
                <option value="USER_LOGIN">USER_LOGIN</option>
              </select>
            </div>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left text-gray-300">
              <thead className="text-xs text-gray-100 uppercase table-header">
                <tr>
                  <th className="px-6 py-3">Timestamp</th>
                  <th className="px-6 py-3">Actor</th>
                  <th className="px-6 py-3">Action</th>
                  <th className="px-6 py-3">Target</th>
                  <th className="px-6 py-3">Details</th>
                  <th className="px-6 py-3">IP</th>
                </tr>
              </thead>
              <tbody>
                {auditLogs.map((log) => (
                  <tr key={log.id} className="border-b border-gray-700 hover:bg-gray-800">
                    <td className="px-6 py-3">{formatTimestamp(log.timestamp)}</td>
                    <td className="px-6 py-3">{log.actorEmail}</td>
                    <td className="px-6 py-3"><span className="rule-chip">{log.action}</span></td>
                    <td className="px-6 py-3">{log.targetType}:{log.targetId}</td>
                    <td className="px-6 py-3">{log.details}</td>
                    <td className="px-6 py-3">{log.ipAddress}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {adminTab === 'rules' && rules && (
        <div className="space-y-6">
          <div className="card rounded-xl shadow-lg p-6">
            <h3 className="text-xl font-semibold mb-4">Rule Engine Thresholds (Speed, Amount &amp; Location)</h3>
            <form onSubmit={handleSaveRules} className="grid grid-cols-1 md:grid-cols-4 gap-4">
              <div>
                <label className="block text-xs text-gray-400 mb-1">High Amount ($)</label>
                <input
                  type="number"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.highAmountThreshold}
                  onChange={(e) => setRules({ ...rules, highAmountThreshold: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Critical Amount ($)</label>
                <input
                  type="number"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.criticalAmountThreshold}
                  onChange={(e) => setRules({ ...rules, criticalAmountThreshold: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Velocity Window (s)</label>
                <input
                  type="number"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.velocityWindowSeconds}
                  onChange={(e) => setRules({ ...rules, velocityWindowSeconds: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Velocity Max Txns</label>
                <input
                  type="number"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.velocityMaxCount}
                  onChange={(e) => setRules({ ...rules, velocityMaxCount: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Max Travel Speed (km/h)</label>
                <input
                  type="number"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.maxTravelSpeedKmh}
                  onChange={(e) => setRules({ ...rules, maxTravelSpeedKmh: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Foreign Location Points</label>
                <input
                  type="number"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.foreignLocationRiskPoints}
                  onChange={(e) => setRules({ ...rules, foreignLocationRiskPoints: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">Flag Risk Score</label>
                <input
                  type="number"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.flagRiskThreshold}
                  onChange={(e) => setRules({ ...rules, flagRiskThreshold: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs text-gray-400 mb-1">High-Risk Countries</label>
                <input
                  type="text"
                  className="w-full p-2.5 rounded-lg form-input"
                  value={rules.highRiskCountries || ''}
                  onChange={(e) => setRules({ ...rules, highRiskCountries: e.target.value })}
                />
              </div>
              <div className="md:col-span-4">
                <button type="submit" disabled={busy} className="btn-primary text-white font-bold py-2.5 px-5 rounded-lg">
                  Save Rule Configuration
                </button>
              </div>
            </form>
          </div>

          <div className="card rounded-xl shadow-lg p-6">
            <div className="flex flex-wrap justify-between items-center gap-4 mb-4">
              <div>
                <h3 className="text-xl font-semibold">Simulated Load &amp; Precision Benchmark</h3>
                <p className="text-sm text-gray-400">Runs mixed legitimate &amp; synthetic fraud traffic across speed, amount, and location rules.</p>
              </div>
              <div className="flex gap-2">
                <button type="button" onClick={() => handleRunSimulation(200)} disabled={busy} className="btn-secondary text-white font-bold py-2 px-4 rounded-lg text-sm">
                  Run 200-Txn Benchmark
                </button>
                <button type="button" onClick={() => handleRunSimulation(500)} disabled={busy} className="btn-primary text-white font-bold py-2 px-4 rounded-lg text-sm">
                  Run 500-Txn Benchmark
                </button>
              </div>
            </div>

            {simReport && (
              <div className="grid grid-cols-1 md:grid-cols-4 gap-4 mt-4">
                <div className="stat-card p-4 rounded-lg">
                  <p className="text-xs text-gray-400">Precision</p>
                  <p className="text-2xl font-bold text-lime-400">{simReport.precisionPercent}%</p>
                  <p className="text-xs text-gray-500">TP={simReport.truePositives}, FP={simReport.falsePositives}</p>
                </div>
                <div className="stat-card p-4 rounded-lg">
                  <p className="text-xs text-gray-400">Recall / F1</p>
                  <p className="text-2xl font-bold text-blue-400">{simReport.recallPercent}% / {simReport.f1Percent}%</p>
                  <p className="text-xs text-gray-500">TN={simReport.trueNegatives}, FN={simReport.falseNegatives}</p>
                </div>
                <div className="stat-card p-4 rounded-lg">
                  <p className="text-xs text-gray-400">Median Check Latency</p>
                  <p className="text-2xl font-bold text-lime-400">{simReport.medianCheckLatencyMs} ms</p>
                  <p className="text-xs text-gray-500">Avg: {simReport.averageCheckLatencyMs} ms</p>
                </div>
                <div className="stat-card p-4 rounded-lg">
                  <p className="text-xs text-gray-400">P95 Check Latency</p>
                  <p className="text-2xl font-bold text-white">{simReport.p95CheckLatencyMs} ms</p>
                  <p className="text-xs text-gray-500">{simReport.totalSimulated} checks</p>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
