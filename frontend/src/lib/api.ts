import axios, { type AxiosError, type InternalAxiosRequestConfig } from "axios";
import type { ApiErrorBody, AuthResponse } from "@/types/api";

// CHANGE: base URL from env (VITE_API_BASE_URL) - replaces the demo's hardcoded ApiConfig.BASE_URL
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080/api/v1";

// CHANGE: access token lives in memory ONLY (no localStorage) - XSS cannot steal a long-lived session
let accessToken: string | null = null;

export const getAccessToken = () => accessToken;
export const setAccessToken = (token: string | null) => {
  accessToken = token;
};

// CHANGE: registered by AuthProvider so a dead session routes the user to /login automatically
let sessionExpiryHandler: (() => void) | null = null;
export const setSessionExpiryHandler = (handler: (() => void) | null) => {
  sessionExpiryHandler = handler;
};

export const api = axios.create({
  baseURL: API_BASE_URL,
  // CHANGE: withCredentials sends the HttpOnly refresh cookie on every call
  withCredentials: true,
});

api.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

// CHANGE: single-flight refresh - parallel 401s (and StrictMode double-mounts) share ONE /auth/refresh call;
// this also prevents two concurrent refreshes from rotating the HttpOnly cookie against each other
let refreshInFlight: Promise<AuthResponse> | null = null;

export function refreshOnce(): Promise<AuthResponse> {
  refreshInFlight ??= api
    .post<AuthResponse>("/auth/refresh")
    .then((res) => {
      setAccessToken(res.data.accessToken);
      return res.data;
    })
    .finally(() => {
      refreshInFlight = null;
    });
  return refreshInFlight;
}

const isAuthEndpoint = (url?: string) =>
  !!url && (url.includes("/auth/login") || url.includes("/auth/register") || url.includes("/auth/refresh"));

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiErrorBody>) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retried?: boolean }) | undefined;
    const status = error.response?.status;

    if (status === 401 && original && !original._retried && !isAuthEndpoint(original.url)) {
      original._retried = true;
      try {
        const token = (await refreshOnce()).accessToken;
        original.headers.Authorization = `Bearer ${token}`;
        return api(original); // CHANGE: transparent retry with the fresh token
      } catch {
        setAccessToken(null);
        sessionExpiryHandler?.();
      }
    }
    return Promise.reject(error);
  }
);

// CHANGE: helper that unwraps the backend ApiError envelope for toasts/forms
export function getApiErrorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    const body = error.response?.data;
    if (body?.fieldErrors && Object.keys(body.fieldErrors).length > 0) {
      return Object.values(body.fieldErrors).join(", ");
    }
    return body?.message ?? error.message;
  }
  return "Unexpected error. Please try again.";
}

export function getApiFieldErrors(error: unknown): Record<string, string> | null {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    return error.response?.data?.fieldErrors ?? null;
  }
  return null;
}
