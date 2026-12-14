import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom';
import TaxProfile from './TaxProfile';
import { getTaxProfiles } from '../api/taxProfileApi';

jest.mock('../api/taxProfileApi', () => ({
  getTaxProfiles: jest.fn(),
  addTaxProfile: jest.fn(),
  updateTaxProfile: jest.fn(),
  deleteTaxProfile: jest.fn(),
}));

jest.mock('recharts', () => {
  const Original = jest.requireActual('recharts');
  return {
    ...Original,
    ResponsiveContainer: ({ children }) => <div data-testid="tax-chart">{children}</div>,
  };
});

beforeEach(() => {
  jest.clearAllMocks();
  getTaxProfiles.mockResolvedValue({ data: [] });
});

test('applies FY 2024-25 Section 87A rebate so ₹700,000 annual income calculates ₹0 tax', async () => {
  const { container } = render(<TaxProfile />);
  await waitFor(() => expect(getTaxProfiles).toHaveBeenCalled());

  const incomeInput = container.querySelector('input[name="annualIncome"]');
  const taxInput = container.querySelector('input[name="taxPaid"]');
  expect(incomeInput).toBeInTheDocument();

  fireEvent.change(incomeInput, { target: { name: 'annualIncome', value: '700000' } });
  expect(String(taxInput.value)).toBe('0');
});

test('calculates exact FY 2024-25 New Regime tax + 4% cess for ₹10,00,000 and ₹16,00,000', async () => {
  const { container } = render(<TaxProfile />);
  await waitFor(() => expect(getTaxProfiles).toHaveBeenCalled());

  const incomeInput = container.querySelector('input[name="annualIncome"]');
  const taxInput = container.querySelector('input[name="taxPaid"]');

  // ₹10,00,000 -> 45,000 + 1,00,000*0.15 = 60,000; + 4% cess = 62,400
  fireEvent.change(incomeInput, { target: { name: 'annualIncome', value: '1000000' } });
  expect(String(taxInput.value)).toBe('62400');

  // ₹16,00,000 -> 1,50,000 + 1,00,000*0.30 = 1,80,000; + 4% cess = 1,87,200
  fireEvent.change(incomeInput, { target: { name: 'annualIncome', value: '1600000' } });
  expect(String(taxInput.value)).toBe('187200');
});

test('handles zero or empty annual income gracefully', async () => {
  const { container } = render(<TaxProfile />);
  await waitFor(() => expect(getTaxProfiles).toHaveBeenCalled());

  const incomeInput = container.querySelector('input[name="annualIncome"]');
  const taxInput = container.querySelector('input[name="taxPaid"]');

  fireEvent.change(incomeInput, { target: { name: 'annualIncome', value: '0' } });
  expect(String(taxInput.value)).toBe('0');
});
