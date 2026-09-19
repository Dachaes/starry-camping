"use client";

import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useEffect, useState, type PropsWithChildren } from "react";

import { useLocationStore } from "@/stores/use-location-store";

export function Providers({ children }: PropsWithChildren) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            staleTime: 60 * 1000,
            refetchOnWindowFocus: false,
          },
        },
      }),
  );

  const requestLocation = useLocationStore((state) => state.requestLocation);

  useEffect(() => {
    requestLocation();
  }, [requestLocation]);

  return <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
}
