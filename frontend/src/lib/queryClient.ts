import { QueryClient } from "@tanstack/react-query";

// CHANGE: React Query client - stale-while-revalidate keeps plans/schedules fresh but snappy
export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: true,
    },
  },
});
