import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom';
import StockPortfolio from './StockPortfolio';
import { getAllStockTransactions, getAllStocks } from '../api/stockApi';

jest.mock('../api/stockApi', () => ({
  getAllStockTransactions: jest.fn(),
  createStockTransaction: jest.fn(),
  updateStockTransaction: jest.fn(),
  deleteStockTransaction: jest.fn(),
  getAllStocks: jest.fn(),
  createStock: jest.fn(),
  updateStock: jest.fn(),
  deleteStock: jest.fn(),
}));

jest.mock('recharts', () => {
  const Original = jest.requireActual('recharts');
  return {
    ...Original,
    ResponsiveContainer: ({ children }) => <div data-testid="stock-chart">{children}</div>,
  };
});

beforeEach(() => {
  jest.clearAllMocks();
});

test('computes unrealized gains accurately when holding bought shares without selling', async () => {
  getAllStocks.mockResolvedValueOnce({
    data: [{ id: 1, symbol: 'TCS', currentPrice: 1200, exchange: 'NSE', sector: 'IT' }],
  });
  getAllStockTransactions.mockResolvedValueOnce({
    data: [
      { id: 10, stockId: 1, symbol: 'TCS', transactionType: 'BUY', quantity: 10, purchasePrice: 1000, currentPrice: 1200, transactionDate: '2026-12-01' },
    ],
  });

  render(<StockPortfolio />);

  // Holdings value = 10 * 1200 = ₹12,000; Buy cost = ₹10,000; Unrealized Gain = +₹2,000; Loss = -₹0
  expect(await screen.findByText('₹12,000')).toBeInTheDocument();
  expect(screen.getByText('+₹2,000')).toBeInTheDocument();
  expect(screen.getByText('-₹0')).toBeInTheDocument();
});

test('subtracts SELL quantity from holdings value and calculates combined realized + unrealized P&L', async () => {
  getAllStocks.mockResolvedValueOnce({
    data: [{ id: 1, symbol: 'INFY', currentPrice: 120, exchange: 'NSE', sector: 'IT' }],
  });
  getAllStockTransactions.mockResolvedValueOnce({
    data: [
      { id: 1, stockId: 1, symbol: 'INFY', transactionType: 'BUY', quantity: 10, purchasePrice: 100, currentPrice: 120, transactionDate: '2026-12-01' },
      { id: 2, stockId: 1, symbol: 'INFY', transactionType: 'SELL', quantity: 4, purchasePrice: 125, currentPrice: 120, transactionDate: '2026-12-05' },
    ],
  });

  render(<StockPortfolio />);

  // Remaining 6 shares * 120 = ₹720; Buy = ₹1,000; Sell = ₹500; Net P&L = (720 + 500) - 1000 = +₹220
  expect(await screen.findByText('₹720')).toBeInTheDocument();
  expect(screen.getByText('+₹220')).toBeInTheDocument();
  expect(screen.getByText('-₹0')).toBeInTheDocument();
});

test('shows losses accurately when current stock price drops below purchase price', async () => {
  getAllStocks.mockResolvedValueOnce({
    data: [{ id: 1, symbol: 'WIPRO', currentPrice: 80, exchange: 'NSE', sector: 'IT' }],
  });
  getAllStockTransactions.mockResolvedValueOnce({
    data: [
      { id: 1, stockId: 1, symbol: 'WIPRO', transactionType: 'BUY', quantity: 10, purchasePrice: 100, currentPrice: 80, transactionDate: '2026-12-01' },
    ],
  });

  render(<StockPortfolio />);

  // Holdings value = ₹800; Buy = ₹1,000; Net P&L = -₹200 -> Gains = +₹0, Losses = -₹200
  expect(await screen.findByText('₹800')).toBeInTheDocument();
  expect(screen.getByText('+₹0')).toBeInTheDocument();
  expect(screen.getByText('-₹200')).toBeInTheDocument();
});
