import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom';
import AiAdvisor from './AiAdvisor';
import {
  sendAiAdvisorMessage,
  getAiExpenseAnalysis,
  getAiRecommendations,
} from '../api/aiAdvisorApi';

jest.mock('../api/aiAdvisorApi', () => ({
  sendAiAdvisorMessage: jest.fn(),
  getAiExpenseAnalysis: jest.fn(),
  getAiRecommendations: jest.fn(),
}));

jest.mock('react-markdown', () => ({ children }) => <div>{children}</div>);

jest.mock('recharts', () => {
  const Original = jest.requireActual('recharts');
  return {
    ...Original,
    ResponsiveContainer: ({ children }) => <div data-testid="chart-container">{children}</div>,
  };
});

beforeEach(() => {
  jest.clearAllMocks();
  Element.prototype.scrollIntoView = jest.fn();
});

test('renders AI Advisor tabs and current month period badge by default', () => {
  render(<AiAdvisor />);
  expect(screen.getByText(/AI Financial Advisory System/i)).toBeInTheDocument();
  expect(screen.getByRole('tab', { name: /AI Advisor Chatbot/i })).toBeInTheDocument();
  expect(screen.getByRole('tab', { name: /AI Expense Analysis/i })).toBeInTheDocument();
  expect(screen.getByRole('tab', { name: /AI Recommendations/i })).toBeInTheDocument();
  expect(screen.getByText(/Selected Period:/i)).toBeInTheDocument();
});

test('chatbot sends message with selected month/year and preserves history across tab switches', async () => {
  sendAiAdvisorMessage.mockResolvedValueOnce({
    data: { reply: 'Your highest expense is Shopping at ₹10,000.' },
  });
  getAiExpenseAnalysis.mockResolvedValueOnce({
    data: {
      month: 12,
      year: 2026,
      periodLabel: 'December 2026',
      hasIncomeData: true,
      hasExpenseData: true,
      totalIncome: 50000,
      totalExpenses: 26200,
      netSavings: 23800,
      savingsRate: 47.6,
      expenseCount: 4,
      highestSpendingCategories: [{ category: 'Shopping', amount: 10000, percentage: 38.2, transactionCount: 1 }],
      categoryBreakdown: [{ category: 'Shopping', amount: 10000, percentage: 38.2, transactionCount: 1 }],
      aiSummary: 'Healthy savings rate in December 2026.',
      aiInsights: ['Shopping is your top category.'],
    },
  });

  render(<AiAdvisor />);
  const input = screen.getByPlaceholderText(/Ask about your budget/i);
  fireEvent.change(input, { target: { value: 'What is my top expense?' } });
  fireEvent.click(screen.getByRole('button', { name: /Send/i }));

  await waitFor(() =>
    expect(screen.getByText(/Your highest expense is Shopping at ₹10,000\./i)).toBeInTheDocument()
  );

  const now = new Date();
  expect(sendAiAdvisorMessage).toHaveBeenCalledWith(
    'What is my top expense?',
    expect.any(Array),
    now.getMonth() + 1,
    now.getFullYear()
  );

  // Switch to Expense Analysis and back to Chat — history stays intact
  fireEvent.click(screen.getByRole('tab', { name: /AI Expense Analysis/i }));
  await waitFor(() => expect(screen.getByText(/Healthy savings rate/i)).toBeInTheDocument());

  fireEvent.click(screen.getByRole('tab', { name: /AI Advisor Chatbot/i }));
  expect(screen.getByText(/Your highest expense is Shopping at ₹10,000\./i)).toBeInTheDocument();
});

test('expense analysis refetches when month filter changes and handles missing data', async () => {
  getAiExpenseAnalysis
    .mockResolvedValueOnce({
      data: {
        month: 12,
        year: 2026,
        periodLabel: 'December 2026',
        hasIncomeData: true,
        hasExpenseData: true,
        totalIncome: 50000,
        totalExpenses: 26200,
        netSavings: 23800,
        savingsRate: 47.6,
        expenseCount: 4,
        highestSpendingCategories: [],
        categoryBreakdown: [],
        aiSummary: 'December summary.',
        aiInsights: [],
      },
    })
    .mockResolvedValueOnce({
      data: {
        month: 10,
        year: 2026,
        periodLabel: 'October 2026',
        hasIncomeData: false,
        hasExpenseData: false,
        totalIncome: 0,
        totalExpenses: 0,
        netSavings: 0,
        savingsRate: 0,
        expenseCount: 0,
        highestSpendingCategories: [],
        categoryBreakdown: [],
        aiSummary: 'No October data.',
        aiInsights: [],
      },
    });

  render(<AiAdvisor />);
  fireEvent.click(screen.getByRole('tab', { name: /AI Expense Analysis/i }));
  await waitFor(() => expect(screen.getByText(/December summary\./i)).toBeInTheDocument());

  fireEvent.change(screen.getByLabelText(/Select Month/i), { target: { value: '10' } });
  await waitFor(() => expect(screen.getByText(/No monthly income is recorded yet/i)).toBeInTheDocument());
  expect(screen.getByText(/No expenses recorded for October 2026/i)).toBeInTheDocument();
  expect(screen.getByText('N/A')).toBeInTheDocument();
});

test('recommendations tab renders budget suggestions, priorities, reasoning, and handles 401 session expiry', async () => {
  getAiRecommendations.mockResolvedValueOnce({
    data: {
      month: 12,
      year: 2026,
      periodLabel: 'December 2026',
      hasIncomeData: true,
      hasExpenseData: true,
      totalIncome: 50000,
      totalExpenses: 26200,
      currentSavings: 23800,
      currentSavingsRate: 47.6,
      targetMonthlySavings: 20000,
      budgetSummary: 'Great December budget.',
      budgetSuggestions: [
        {
          title: 'Reduce Shopping',
          category: 'Shopping',
          suggestedAction: 'Limit shopping to ₹7,000',
          estimatedMonthlySavings: 3000,
          reasoning: 'Shopping is 38% of December spend.',
          priority: 'HIGH',
        },
      ],
      savingsImprovements: [],
      achievableSavingsPlan: 'Invest ₹20,000 monthly.',
    },
  });

  render(<AiAdvisor />);
  fireEvent.click(screen.getByRole('tab', { name: /AI Recommendations/i }));

  await waitFor(() => expect(screen.getByText(/Reduce Shopping/i)).toBeInTheDocument());
  expect(screen.getByText('HIGH')).toBeInTheDocument();
  expect(screen.getByText(/Shopping is 38% of December spend\./i)).toBeInTheDocument();

  // Trigger 401 on regenerate
  getAiRecommendations.mockRejectedValueOnce({ response: { status: 401 } });
  fireEvent.click(screen.getByRole('button', { name: /Regenerate Recommendations/i }));
  await waitFor(() =>
    expect(screen.getByText(/Your session expired/i)).toBeInTheDocument()
  );
});
