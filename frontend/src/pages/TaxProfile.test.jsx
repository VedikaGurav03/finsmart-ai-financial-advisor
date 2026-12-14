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

  // FY 2024-25 (Budget July 2024): ₹10,00,000 -> (20,000 + 30,000) * 1.04 = 52,000
  fireEvent.change(incomeInput, { target: { name: 'annualIncome', value: '1000000' } });
  expect(String(taxInput.value)).toBe('52000');

  // FY 2024-25: ₹16,00,000 -> (1,40,000 + 30,000) * 1.04 = 1,76,800
  fireEvent.change(incomeInput, { target: { name: 'annualIncome', value: '1600000' } });
  expect(String(taxInput.value)).toBe('176800');
});

test('handles zero or empty annual income gracefully', async () => {
  const { container } = render(<TaxProfile />);
  await waitFor(() => expect(getTaxProfiles).toHaveBeenCalled());

  const incomeInput = container.querySelector('input[name="annualIncome"]');
  const taxInput = container.querySelector('input[name="taxPaid"]');

  fireEvent.change(incomeInput, { target: { name: 'annualIncome', value: '0' } });
  expect(String(taxInput.value)).toBe('0');
});
