import React, { useState } from 'react';
import { FaRobot, FaComments, FaChartBar, FaLightbulb } from 'react-icons/fa';
import AiAdvisorChatbot from '../components/ai/AiAdvisorChatbot';
import AiExpenseAnalysis from '../components/ai/AiExpenseAnalysis';
import AiRecommendations from '../components/ai/AiRecommendations';
import './AiAdvisor.css';

const TABS = [
  { id: 'chat', label: 'AI Advisor Chatbot', icon: <FaComments /> },
  { id: 'analysis', label: 'AI Expense Analysis', icon: <FaChartBar /> },
  { id: 'recommendations', label: 'AI Recommendations', icon: <FaLightbulb /> },
];

const MONTH_NAMES = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
];

export default function AiAdvisor() {
  const now = new Date();
  const [activeTab, setActiveTab] = useState('chat');
  const [selectedMonth, setSelectedMonth] = useState(now.getMonth() + 1);
  const [selectedYear, setSelectedYear] = useState(now.getFullYear());

  const periodLabel = `${MONTH_NAMES[selectedMonth - 1]} ${selectedYear}`;

  return (
    <div className="ai-advisor-page">
      <div className="ai-advisor-header">
        <h1>
          <FaRobot /> AI Financial Advisory System
        </h1>
        <p>
          Personalized financial Q&amp;A, AI expense analysis, and actionable savings recommendations powered by Google Gemini.
        </p>
      </div>

      <div className="ai-tabs" role="tablist">
        {TABS.map((tab) => (
          <button
            key={tab.id}
            type="button"
            role="tab"
            aria-selected={activeTab === tab.id}
            className={`ai-tab-btn${activeTab === tab.id ? ' active' : ''}`}
            onClick={() => setActiveTab(tab.id)}
          >
            {tab.icon} {tab.label}
          </button>
        ))}
      </div>

      <div style={{ display: activeTab === 'chat' ? 'block' : 'none' }}>
        <AiAdvisorChatbot
          selectedMonth={selectedMonth}
          selectedYear={selectedYear}
          periodLabel={periodLabel}
        />
      </div>
      {activeTab === 'analysis' && (
        <AiExpenseAnalysis
          selectedMonth={selectedMonth}
          selectedYear={selectedYear}
          onMonthChange={setSelectedMonth}
          onYearChange={setSelectedYear}
          periodLabel={periodLabel}
        />
      )}
      {activeTab === 'recommendations' && (
        <AiRecommendations
          selectedMonth={selectedMonth}
          selectedYear={selectedYear}
          periodLabel={periodLabel}
        />
      )}
    </div>
  );
}
