import React, { useState, useRef, useEffect } from 'react';
import ReactMarkdown from 'react-markdown';
import { FaPaperPlane } from 'react-icons/fa';
import { sendAiAdvisorMessage } from '../../api/aiAdvisorApi';

const SUGGESTED_PROMPTS = [
  'How can I reduce my highest expenses this month?',
  'Suggest a realistic monthly budget based on my income.',
  'How much should I save and invest each month?',
  'Review my current savings rate and investment goals.',
];

export default function AiAdvisorChatbot({ selectedMonth, selectedYear, periodLabel }) {
  const [messages, setMessages] = useState([
    {
      role: 'assistant',
      content:
        'Hello! I am your **FinSmart AI Financial Advisor**. I can answer questions about your budgeting, expenses, savings, and investments using your FinSmart financial records. What would you like to discuss?',
    },
  ]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const endRef = useRef(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading]);

  const handleSend = async (textOverride) => {
    const trimmed = (textOverride ?? input).trim();
    if (!trimmed || loading) return;

    setError('');
    const historyToSend = messages.map((m) => ({ role: m.role, content: m.content }));
    const updatedMessages = [...messages, { role: 'user', content: trimmed }];
    setMessages(updatedMessages);
    setInput('');
    setLoading(true);

    try {
      const res = await sendAiAdvisorMessage(trimmed, historyToSend, selectedMonth, selectedYear);
      const reply = res.data?.reply || 'No response received from AI Advisor.';
      setMessages((prev) => [...prev, { role: 'assistant', content: reply }]);
    } catch (err) {
      const msg =
        err.response?.status === 401
          ? 'Your session expired after the backend restart. Please log in again.'
          : err.response?.data?.error || 'Unable to reach AI Financial Advisor. Please try again.';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="ai-card ai-chat-wrapper">
      <div className="ai-section-header">
        <h2>AI Financial Advisor Chatbot</h2>
        {periodLabel && (
          <span className="ai-period-badge">Selected Period: {periodLabel}</span>
        )}
      </div>

      <div className="ai-chat-prompts">
        {SUGGESTED_PROMPTS.map((prompt) => (
          <button
            key={prompt}
            type="button"
            className="ai-prompt-chip"
            disabled={loading}
            onClick={() => handleSend(prompt)}
          >
            {prompt}
          </button>
        ))}
      </div>

      {error && <div className="ai-error-box">{error}</div>}

      <div className="ai-chat-messages">
        {messages.map((msg, idx) => (
          <div key={idx} className={`ai-chat-bubble ${msg.role}`}>
            {msg.role === 'assistant' ? (
              <ReactMarkdown>{msg.content}</ReactMarkdown>
            ) : (
              msg.content
            )}
          </div>
        ))}
        {loading && (
          <div className="ai-chat-bubble assistant">Analyzing your financial profile...</div>
        )}
        <div ref={endRef} />
      </div>

      <form
        className="ai-chat-input-row"
        onSubmit={(e) => {
          e.preventDefault();
          handleSend();
        }}
      >
        <input
          type="text"
          className="ai-chat-input"
          placeholder="Ask about your budget, expenses, savings, or investments..."
          value={input}
          onChange={(e) => setInput(e.target.value)}
          disabled={loading}
        />
        <button type="submit" className="ai-primary-btn" disabled={loading || !input.trim()}>
          <FaPaperPlane /> Send
        </button>
      </form>
    </div>
  );
}
