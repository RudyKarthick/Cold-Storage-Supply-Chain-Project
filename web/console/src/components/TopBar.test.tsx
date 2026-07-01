import { render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { TopBar } from './TopBar';

describe('TopBar', () => {
  it('shows the mock auth local dev indicator when mock auth is active', () => {
    render(<TopBar operatorName="Mock Local Operator" mockAuth onLogout={vi.fn()} />);

    expect(screen.getByText('Mock Auth / Local Dev')).toBeInTheDocument();
    expect(screen.getByText('Mock Local Operator')).toBeInTheDocument();
  });

  it('does not show the mock auth indicator for normal auth', () => {
    render(<TopBar operatorName="operator" onLogout={vi.fn()} />);

    expect(screen.queryByText('Mock Auth / Local Dev')).not.toBeInTheDocument();
  });

  it('shows the mock API local dev indicator when mock API is active', () => {
    render(<TopBar operatorName="operator" mockApi onLogout={vi.fn()} />);

    expect(screen.getByText('Mock API / Local Dev')).toBeInTheDocument();
  });

  it('shows the live mock simulation indicator when live mock mode is active', () => {
    render(<TopBar operatorName="operator" mockApi mockLive onLogout={vi.fn()} />);

    expect(screen.getByText('Live Mock Simulation')).toBeInTheDocument();
  });
});
