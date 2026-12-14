import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom';
import Expenses from './Expenses';
import { getAllExpenses } from '../api/expenseApi';
import { getIncome } from '../api/incomeApi';

jest.mock(
  'react-router-dom',
  () => ({
    useNavigate: () => jest.fn(),
  }),
  { virtual: true }
);

jest.mock('../api/expenseApi', () => ({
  getAllExpenses: jest.fn(),
  addExpense: jest.fn(),
  deleteExpense: jest.fn(),
  updateExpense: jest.fn(),
  getExpensesByMonth: jest.fn(),
  getExpensesByMonthRange: jest.fn(),
}));

jest.mock('../api/incomeApi', () => ({
  getIncome: jest.fn(),
  setOrUpdateIncome: jest.fn(),
}));

jest.mock('recharts', () => {
  const Original = jest.requireActual('recharts');
  return {
    ...Original,
    ResponsiveContainer: ({ children }) => <div data-testid="expense-chart">{children}</div>,
  };
});

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.setItem('user', JSON.stringify({ id: 38, username: 'vedika' }));
});

afterEach(() => {
  localStorage.clear();
});

test('scales monthly income by distinct expense months for multi-month totals', async () => {
  getIncome.mockResolvedValueOnce({ data: { amount: 50000 } });
  getAllExpenses.mockResolvedValueOnce({
    data: [
      { id: 1, category: 'Shopping', amount: 10000, expenseDate: '2026-12-15' },
      { id: 2, category: 'food', amount: 10000, expenseDate: '2026-12-08' },
      { id: 3, category: 'rent', amount: 6200, expenseDate: '2026-12-01' },
      { id: 4, category: 'Trip', amount: 30000, expenseDate: '2026-11-18' },
    ],
  });

  render(<Expenses />);

  expect(await screen.findByText('Total Income (2 months)')).toBeInTheDocument();
  expect(screen.getByText('₹1,00,000.00')).toBeInTheDocument();
  expect(screen.getByText('₹56,200.00')).toBeInTheDocument();
  expect(screen.getByText('₹43,800.00')).toBeInTheDocument();
});

test('uses single-month income when all expenses belong to one month', async () => {
  getIncome.mockResolvedValueOnce({ data: { amount: 50000 } });
  getAllExpenses.mockResolvedValueOnce({
    data: [
      { id: 1, category: 'Food', amount: 10000, expenseDate: '2026-12-10' },
    ],
  });

  render(<Expenses />);

  expect(await screen.findByText('₹50,000.00')).toBeInTheDocument();
  expect(screen.getByText('Total Income')).toBeInTheDocument();
  expect(screen.getByText('₹10,000.00')).toBeInTheDocument();
  expect(screen.getByText('₹40,000.00')).toBeInTheDocument();
});
