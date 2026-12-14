import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import '@testing-library/jest-dom';
import SIPCalculator from './SIPCalculator';

jest.mock('recharts', () => {
  const Original = jest.requireActual('recharts');
  return {
    ...Original,
    ResponsiveContainer: ({ children }) => <div data-testid="sip-chart">{children}</div>,
  };
});

test('renders SIP Calculator title, sliders, and summary labels', () => {
  render(<SIPCalculator />);
  expect(screen.getByText(/SIP Calculator/i)).toBeInTheDocument();
  expect(screen.getByText(/Monthly investment/i)).toBeInTheDocument();
  expect(screen.getByText(/Expected return rate/i)).toBeInTheDocument();
  expect(screen.getByText(/Time period/i)).toBeInTheDocument();
  expect(screen.getAllByText(/Invested amount/i).length).toBeGreaterThan(0);
});

test('recalculates invested amount and returns accurately when sliders change', () => {
  render(<SIPCalculator />);
  const sliders = screen.getAllByRole('slider');
  // ₹10,000/month, 12% p.a., 10 years -> Invested = ₹12,00,000
  fireEvent.change(sliders[0], { target: { value: '10000' } });
  fireEvent.change(sliders[1], { target: { value: '12' } });
  fireEvent.change(sliders[2], { target: { value: '10' } });

  expect(screen.getByText('₹10,000')).toBeInTheDocument();
  expect(screen.getByText('12%')).toBeInTheDocument();
  expect(screen.getByText('10 Yr')).toBeInTheDocument();
  expect(screen.getByText('₹12,00,000')).toBeInTheDocument();
});

test('handles minimum slider boundary values cleanly', () => {
  render(<SIPCalculator />);
  const sliders = screen.getAllByRole('slider');
  fireEvent.change(sliders[0], { target: { value: '1000' } });
  fireEvent.change(sliders[1], { target: { value: '1' } });
  fireEvent.change(sliders[2], { target: { value: '1' } });

  expect(screen.getByText('₹1,000')).toBeInTheDocument();
  expect(screen.getByText('1%')).toBeInTheDocument();
  expect(screen.getByText('1 Yr')).toBeInTheDocument();
  expect(screen.getByText('₹12,000')).toBeInTheDocument();
});
