import React, { useState, useEffect, useCallback } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  PieChart,
  Pie,
  Cell,
  Legend,
} from 'recharts';
import { FaSyncAlt } from 'react-icons/fa';
import { getAiExpenseAnalysis } from '../../api/aiAdvisorApi';

const CHART_COLORS = ['#2d0bff', '#00b894', '#ff8800', '#0984e3', '#e17055', '#6c5ce7', '#fdcb6e'];

const MONTH_OPTIONS = [
  { value: 1, label: 'January' },
  { value: 2, label: 'February' },
  { value: 3, label: 'March' },
  { value: 4, label: 'April' },
  { value: 5, label: 'May' },
  { value: 6, label: 'June' },
  { value: 7, label: 'July' },
  { value: 8, label: 'August' },
  { value: 9, label: 'September' },
  { value: 10, label: 'October' },
  { value: 11, label: 'November' },
  { value: 12, label: 'December' },
];

const formatINR = (val) =>
  `₹${Number(val || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 })}`;

export default function AiExpenseAnalysis({
  selectedMonth,
  selectedYear,
  onMonthChange,
  onYearChange,
  periodLabel,
}) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const currentYear = new Date().getFullYear();
  const yearOptions = Array.from({ length: 6 }, (_, idx) => currentYear - 4 + idx);

  const fetchAnalysis = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await getAiExpenseAnalysis(selectedMonth, selectedYear);
      setData(res.data);
    } catch (err) {
      setError(
        err.response?.status === 401
          ? 'Your session expired after the backend restart. Please log in again.'
          : err.response?.data?.error || 'Failed to generate AI expense analysis.'
      );
    } finally {
      setLoading(false);
    }
  }, [selectedMonth, selectedYear]);

  useEffect(() => {
    fetchAnalysis();
  }, [fetchAnalysis]);

  const activePeriodLabel = data?.periodLabel || periodLabel;

  return (
    <div>
      <div className="ai-card" style={{ marginBottom: 20 }}>
        <div className="ai-section-header">
          <div>
            <h2>AI Expense Analysis</h2>
            {activePeriodLabel && (
              <div style={{ marginTop: 6 }}>
                <span className="ai-period-badge">Analysis Period: {activePeriodLabel}</span>
              </div>
            )}
          </div>
          <div className="ai-period-controls">
            <select
              aria-label="Select Month"
              className="ai-period-select"
              value={selectedMonth}
              onChange={(e) => onMonthChange(Number(e.target.value))}
              disabled={loading}
            >
              {MONTH_OPTIONS.map((m) => (
                <option key={m.value} value={m.value}>
                  {m.label}
                </option>
              ))}
            </select>
            <select
              aria-label="Select Year"
              className="ai-period-select"
              value={selectedYear}
              onChange={(e) => onYearChange(Number(e.target.value))}
              disabled={loading}
            >
              {yearOptions.map((y) => (
                <option key={y} value={y}>
                  {y}
                </option>
              ))}
            </select>
            <button type="button" className="ai-primary-btn" onClick={fetchAnalysis} disabled={loading}>
              <FaSyncAlt /> {loading ? 'Analyzing...' : 'Refresh Analysis'}
            </button>
          </div>
        </div>

        {error && <div className="ai-error-box">{error}</div>}
        {loading && !data && <div className="ai-status-box">Calculating totals and generating AI spending insights...</div>}

        {data && (
          <>
            {!data.hasIncomeData && (
              <div className="ai-notice-box">
                No monthly income is recorded yet. Add your income on the Dashboard to see accurate savings rate and budget comparisons for {activePeriodLabel}.
              </div>
            )}
            {!data.hasExpenseData && (
              <div className="ai-notice-box">
                No expenses recorded for {activePeriodLabel}. Select a different month/year or add expenses on the Expenses page.
              </div>
            )}

            <div className="ai-kpi-grid">
              <div className="ai-kpi-card">
                <div className="ai-kpi-label">Monthly Income</div>
                <div className="ai-kpi-value accent">{formatINR(data.totalIncome)}</div>
              </div>
              <div className="ai-kpi-card">
                <div className="ai-kpi-label">Expenses ({data.expenseCount})</div>
                <div className="ai-kpi-value negative">{formatINR(data.totalExpenses)}</div>
              </div>
              <div className="ai-kpi-card">
                <div className="ai-kpi-label">Net Savings</div>
                <div className={`ai-kpi-value ${data.netSavings >= 0 ? 'positive' : 'negative'}`}>
                  {formatINR(data.netSavings)}
                </div>
              </div>
              <div className="ai-kpi-card">
                <div className="ai-kpi-label">Savings Rate</div>
                <div className={`ai-kpi-value ${data.hasIncomeData && data.savingsRate >= 20 ? 'positive' : 'accent'}`}>
                  {data.hasIncomeData ? `${Number(data.savingsRate || 0).toFixed(1)}%` : 'N/A'}
                </div>
              </div>
            </div>

            {data.highestSpendingCategories && data.highestSpendingCategories.length > 0 && (
              <>
                <h3 style={{ margin: '0 0 12px 0', fontSize: 17, color: '#1e293b' }}>
                  Highest Spending Categories
                </h3>
                <div className="ai-top-categories">
                  {data.highestSpendingCategories.map((cat, idx) => (
                    <div className="ai-top-cat-pill" key={cat.category}>
                      <div className="ai-top-cat-name">
                        #{idx + 1} {cat.category}
                      </div>
                      <div className="ai-top-cat-meta">
                        {formatINR(cat.amount)} ({Number(cat.percentage).toFixed(1)}% · {cat.transactionCount} txns)
                      </div>
                    </div>
                  ))}
                </div>
              </>
            )}

            {data.categoryBreakdown && data.categoryBreakdown.length > 0 ? (
              <div className="ai-charts-grid">
                <div className="ai-card">
                  <h3 style={{ margin: '0 0 12px 0', fontSize: 16 }}>Spending by Category (₹)</h3>
                  <div className="ai-chart-box">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={data.categoryBreakdown}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="category" />
                        <YAxis />
                        <Tooltip formatter={(v) => formatINR(v)} />
                        <Bar dataKey="amount" fill="#2d0bff" radius={[6, 6, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </div>

                <div className="ai-card">
                  <h3 style={{ margin: '0 0 12px 0', fontSize: 16 }}>Category Share (%)</h3>
                  <div className="ai-chart-box">
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie
                          data={data.categoryBreakdown}
                          dataKey="amount"
                          nameKey="category"
                          cx="50%"
                          cy="50%"
                          outerRadius={95}
                          label={({ category, percentage }) => `${category} (${percentage}%)`}
                        >
                          {data.categoryBreakdown.map((entry, idx) => (
                            <Cell key={entry.category} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                          ))}
                        </Pie>
                        <Tooltip formatter={(v) => formatINR(v)} />
                        <Legend />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                </div>
              </div>
            ) : (
              <div className="ai-status-box">
                No expense records found for {activePeriodLabel}. Select another period or add expenses on the Expenses page to see category charts.
              </div>
            )}

            {data.aiSummary && (
              <div className="ai-summary-box">
                <strong>AI Spending Summary:</strong> {data.aiSummary}
              </div>
            )}

            {data.aiInsights && data.aiInsights.length > 0 && (
              <div>
                <h3 style={{ margin: '0 0 12px 0', fontSize: 17, color: '#1e293b' }}>
                  AI-Powered Spending Insights
                </h3>
                <ul className="ai-insights-list">
                  {data.aiInsights.map((insight, idx) => (
                    <li key={idx}>{insight}</li>
                  ))}
                </ul>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
