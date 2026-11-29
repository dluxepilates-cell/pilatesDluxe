import { api } from "@/lib/api";
import type { AuthResponse, User } from "@/types/api";

// CHANGE: auth API calls with credentials:'include' baked into the shared axios instance
export function loginRequest(email: string, password: string) {
  return api.post<AuthResponse>("/auth/login", { email, password }).then((r) => r.data);
}

export function registerRequest(payload: { name: string; email: string; phone?: string; password: string }) {
  return api.post<AuthResponse>("/auth/register", payload).then((r) => r.data);
}

export function meRequest() {
  return api.get<User>("/auth/me").then((r) => r.data);
}

export function logoutRequest() {
  return api.post<void>("/auth/logout").then((r) => r.data);
}
