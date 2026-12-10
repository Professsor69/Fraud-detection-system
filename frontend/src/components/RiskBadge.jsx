import React from 'react';

export function StatusBadge({ status }) {
  const normalized = (status || 'PENDING').toLowerCase();
  const label = normalized.charAt(0).toUpperCase() + normalized.slice(1);
  const colorClass =
    normalized === 'approved'
      ? 'status-approved'
      : normalized === 'flagged'
      ? 'status-flagged'
      : 'status-pending';

  return <span className={`font-semibold ${colorClass}`}>{label}</span>;
}

export function RiskMeter({ score }) {
  const safeScore = Math.max(0, Math.min(100, Number(score) || 0));
  const barColor = safeScore >= 60 ? '#EF4444' : safeScore >= 35 ? '#F59E0B' : '#10B981';

  return (
    <div className="flex items-center space-x-2 whitespace-nowrap">
      <div className="w-14 h-2 bg-gray-700 rounded-full overflow-hidden">
        <div
          className="h-full rounded-full"
          style={{ width: `${safeScore}%`, backgroundColor: barColor }}
        />
      </div>
      <span className="text-xs font-semibold" style={{ color: barColor }}>
        {safeScore}
      </span>
    </div>
  );
}

export function formatCurrency(amount) {
  return `$${Number(amount || 0).toLocaleString('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

export function formatTimestamp(ts) {
  if (!ts) return '-';
  return new Date(ts).toLocaleString();
}
