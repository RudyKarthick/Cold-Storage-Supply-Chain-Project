import { useEffect } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { mockLiveEnabled } from './client';
import { advanceMockLiveSimulation } from './mockData';

const mockLiveIntervalMs = Number(import.meta.env.VITE_MOCK_LIVE_INTERVAL_MS ?? 4000);

export function useMockLiveSimulation(): void {
  const queryClient = useQueryClient();

  useEffect(() => {
    if (!mockLiveEnabled) {
      return undefined;
    }

    const refreshMockQueries = () => {
      advanceMockLiveSimulation();
      queryClient.invalidateQueries({ queryKey: ['fleet'] });
      queryClient.invalidateQueries({ queryKey: ['alerts', 'open'] });
      queryClient.invalidateQueries({ queryKey: ['agent'] });
      queryClient.invalidateQueries({ queryKey: ['analytics', 'summary'] });
    };

    const interval = window.setInterval(refreshMockQueries, mockLiveIntervalMs);
    return () => window.clearInterval(interval);
  }, [queryClient]);
}
