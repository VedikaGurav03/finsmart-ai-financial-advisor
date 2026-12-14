import React, { useState, useEffect, useCallback } from 'react';
import { FaSyncAlt } from 'react-icons/fa';
import { getAiRecommendations } from '../../api/aiAdvisorApi';

const formatINR = (val) =>
  `₹${Number(val || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 })}`;

function RecommendationSection({ title, items }) {
  if (!items || items.length === 0) return null;
  return (
    <div style={{ marginBottom: 20 }}>
      <h3 style={{ margin: '0 0 12px 0', fontSize: 18, color: '#1e293b' }}>{title}</h3>
      <div className="ai-rec-grid">
        {items.map((item, idx) => (
          <div className="ai-rec-card" key={`${item.title}-${idx}`}>
            <div className="ai-rec-card-top">
              <div className="ai-rec-title">{item.title}</div>
              <span className={`ai-badge ${item.priority || 'MEDIUM'}`}>{item.priority || 'MEDIUM'}</span>
            </div>
            <div className="ai-rec-meta">
              <span>Category: {item.category}</span>
              {item.estimatedMonthlySavings > 0 && (
                <span className="ai-rec-savings">
                  Save ~{formatINR(item.estimatedMonthlySavings)}/mo
                </span>
              )}
            </div>
            <div className="ai-rec-action">{item.suggestedAction}</div>
            {item.reasoning && (
              <div className="ai-rec-reasoning">
                <strong>Why:</strong> {item.reasoning}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

export default function AiRecommendations({ selectedMonth, selectedYear, periodLabel }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchRecommendations = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await getAiRecommendations(selectedMonth, selectedYear);
      setData(res.data);
    } catch (err) {
      setError(
        err.response?.status === 401
          ? 'Your session expired after the backend restart. Please log in again.'
          : err.response?.data?.error || 'Failed to generate AI financial recommendations.'
      );
    } finally {
      setLoading(false);
    }
  }, [selectedMonth, selectedYear]);

  useEffect(() => {
    fetchRecommendations();
  }, [fetchRecommendations]);

  const activePeriodLabel = data?.periodLabel || periodLabel;

  return (
    <div className="ai-card">
      <div className="ai-section-header">
        <div>
          <h2>AI Financial Recommendations</h2>
          {activePeriodLabel && (
            <div style={{ marginTop: 6 }}>
              <span className="ai-period-badge">Analysis Period: {activePeriodLabel}</span>
            </div>
          )}
        </div>
        <button
          type="button"
          className="ai-primary-btn"
          onClick={fetchRecommendations}
          disabled={loading}
        >
          <FaSyncAlt /> {loading ? 'Generating...' : 'Regenerate Recommendations'}
        </button>
      </div>

      {error && <div className="ai-error-box">{error}</div>}
      {loading && !data && (
        <div className="ai-status-box">
          Building personalized budget and monthly savings recommendations...
        </div>
      )}

      {data && (
        <>
          {!data.hasIncomeData && (
            <div className="ai-notice-box">
              No monthly income is recorded yet. Add your income on the Dashboard for a tailored savings target in {activePeriodLabel}.
            </div>
          )}
          {!data.hasExpenseData && (
            <div className="ai-notice-box">
              No expenses recorded for {activePeriodLabel}. Recommendations are based on your available profile data.
            </div>
          )}

          <div className="ai-kpi-grid">
            <div className="ai-kpi-card">
              <div className="ai-kpi-label">Monthly Income</div>
              <div className="ai-kpi-value accent">{formatINR(data.totalIncome)}</div>
            </div>
            <div className="ai-kpi-card">
              <div className="ai-kpi-label">Expenses ({activePeriodLabel})</div>
              <div className="ai-kpi-value negative">{formatINR(data.totalExpenses)}</div>
            </div>
            <div className="ai-kpi-card">
              <div className="ai-kpi-label">Current Savings</div>
              <div className={`ai-kpi-value ${data.currentSavings >= 0 ? 'positive' : 'negative'}`}>
                {formatINR(data.currentSavings)}
              </div>
            </div>
            <div className="ai-kpi-card">
              <div className="ai-kpi-label">Target Monthly Savings</div>
              <div className="ai-kpi-value positive">{formatINR(data.targetMonthlySavings)}</div>
            </div>
          </div>

          {data.budgetSummary && (
            <div className="ai-summary-box">
              <strong>Personalized Budget Overview:</strong> {data.budgetSummary}
            </div>
          )}

          <RecommendationSection
            title="Personalized Budget Suggestions"
            items={data.budgetSuggestions}
          />

          <RecommendationSection
            title="Ways to Improve Monthly Savings"
            items={data.savingsImprovements}
          />

          {data.achievableSavingsPlan && (
            <div className="ai-summary-box" style={{ background: '#ecfdf5', borderColor: '#a7f3d0', color: '#065f46' }}>
              <strong>Achievable Monthly Savings Plan:</strong> {data.achievableSavingsPlan}
            </div>
          )}
        </>
      )}
    </div>
  );
}
