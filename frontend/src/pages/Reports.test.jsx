import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom';
import Reports from './Reports';
import axiosInstance from '../api/axiosConfig';
import { getAllExpenses } from '../api/expenseApi';
import { getAllStocks, getAllStockTransactions } from '../api/stockApi';
import { getTaxProfiles } from '../api/taxProfileApi';
import { getInvestments, getTransactions } from '../api/investmentApi';

jest.mock('../api/axiosConfig', () => ({
  __esModule: true,
  default: { get: jest.fn() },
}));
jest.mock('../api/expenseApi', () => ({ getAllExpenses: jest.fn() }));
jest.mock('../api/stockApi', () => ({ getAllStocks: jest.fn(), getAllStockTransactions: jest.fn() }));
jest.mock('../api/taxProfileApi', () => ({ getTaxProfiles: jest.fn() }));
jest.mock('../api/investmentApi', () => ({
  getInvestments: jest.fn(),
  getTransactions: jest.fn(),
}));

jest.mock('recharts', () => {
  const Original = jest.requireActual('recharts');
  return {
    ...Original,
    ResponsiveContainer: ({ children }) => <div data-testid="report-chart">{children}</div>,
  };
});

beforeEach(() => {
  jest.clearAllMocks();
});

test('fetches income and renders accurate expense, investment, stock, and tax summary metrics', async () => {
  axiosInstance.get.mockResolvedValueOnce({ data: { amount: 50000 } });
  getAllExpenses.mockResolvedValueOnce({
    data: [
      { id: 1, category: 'Rent', amount: 12000, expenseDate: '2026-12-01' },
      { id: 2, category: 'Food', amount: 8000, expenseDate: '2026-12-05' },
    ],
  });
  getInvestments.mockResolvedValueOnce({ data: [{ id: 1, goalName: 'House', targetAmount: 200000 }] });
  getAllStocks.mockResolvedValueOnce({ data: [{ id: 1, symbol: 'TCS', currentPrice: 3500 }] });
  getAllStockTransactions.mockResolvedValueOnce({
    data: [{ id: 1, stockId: 1, symbol: 'TCS', transactionType: 'BUY', quantity: 4, purchasePrice: 3000, currentPrice: 3500 }],
  });
  getTaxProfiles.mockResolvedValueOnce({ data: [{ id: 1, financialYear: '2024-25', taxPaid: 0 }] });
  getTransactions.mockResolvedValueOnce({ data: [] });

  render(<Reports />);

  await waitFor(() => expect(axiosInstance.get).toHaveBeenCalledWith('/incomes'));
  expect(await screen.findByText('₹20,000')).toBeInTheDocument();
  expect(screen.getByText(/Avg:\s*₹10,000\s*\|\s*Min:\s*₹8,000\s*\|\s*Max:\s*₹12,000/)).toBeInTheDocument();
  expect(screen.getByText(/Total Investment/i)).toBeInTheDocument();
  expect(screen.getByText(/Total Stock Value/i)).toBeInTheDocument();
  expect(await screen.findByText('₹14,000')).toBeInTheDocument();
  expect(screen.getByText(/Total Tax Paid/i)).toBeInTheDocument();
});

test('handles missing income and empty records without crashing', async () => {
  axiosInstance.get.mockRejectedValueOnce(new Error('No income'));
  getAllExpenses.mockResolvedValueOnce({ data: [] });
  getInvestments.mockResolvedValueOnce({ data: [] });
  getAllStocks.mockResolvedValueOnce({ data: [] });
  getAllStockTransactions.mockResolvedValueOnce({ data: [] });
  getTaxProfiles.mockResolvedValueOnce({ data: [] });
  getTransactions.mockResolvedValueOnce({ data: [] });

  render(<Reports />);

  await waitFor(() => expect(getAllExpenses).toHaveBeenCalled());
  expect(screen.getByText(/Total Expenses/i)).toBeInTheDocument();
});
