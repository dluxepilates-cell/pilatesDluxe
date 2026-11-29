import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { refreshOnce, setAccessToken, setSessionExpiryHandler } from "@/lib/api";
import { queryClient } from "@/lib/queryClient";
import { loginRequest, logoutRequest, registerRequest } from "./api";
import type { User } from "@/types/api";

// CHANGE: session context replaces the demo's useState-based currentUser (token in memory, refresh via HttpOnly cookie)
interface AuthContextValue {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<User>;
  register: (payload: { name: string; email: string; phone?: string; password: string }) => Promise<User>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  // CHANGE: on mount, restore the session from the refresh cookie via the shared single-flight call
  // (React StrictMode mounts effects twice - two parallel refreshes would rotate the cookie against each other)
  useEffect(() => {
    let cancelled = false;
    refreshOnce()
      .then((auth) => {
        if (!cancelled) setUser(auth.user);
      })
      .catch(() => {
        if (!cancelled) setUser(null);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const handleSessionExpired = useCallback(() => {
    setUser(null);
    queryClient.clear();
  }, []);

  useEffect(() => {
    setSessionExpiryHandler(handleSessionExpired);
    return () => setSessionExpiryHandler(null);
  }, [handleSessionExpired]);

  const login = useCallback(async (email: string, password: string) => {
    const auth = await loginRequest(email, password);
    setAccessToken(auth.accessToken);
    setUser(auth.user);
    queryClient.clear(); // CHANGE: per-user data must never leak between sessions
    return auth.user;
  }, []);

  const register = useCallback(async (payload: { name: string; email: string; phone?: string; password: string }) => {
    const auth = await registerRequest(payload);
    setAccessToken(auth.accessToken);
    setUser(auth.user);
    queryClient.clear();
    return auth.user;
  }, []);

  const logout = useCallback(async () => {
    try {
      await logoutRequest();
    } catch {
      // CHANGE: local cleanup happens even if the server call fails
    }
    setAccessToken(null);
    setUser(null);
    queryClient.clear();
  }, []);

  const value = useMemo(
    () => ({ user, loading, login, register, logout }),
    [user, loading, login, register, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used within AuthProvider");
  return ctx;
}
