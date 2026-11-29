import { useEffect } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { QueryClientProvider } from "@tanstack/react-query";
import { queryClient } from "@/lib/queryClient";
import { applyTheme, initialTheme } from "@/lib/theme";
import { ToastProvider } from "@/lib/toast";
import { AuthProvider } from "@/features/auth/AuthContext";
import { LoginPage } from "@/features/auth/LoginPage";
import { RegisterPage } from "@/features/auth/RegisterPage";
import { PlansPage } from "@/features/plans/PlansPage";
import { BookPage } from "@/features/schedules/BookPage";
import { DashboardPage } from "@/features/dashboard/DashboardPage";
import { PlansAdminPage } from "@/features/admin/PlansAdminPage";
import { SchedulesAdminPage } from "@/features/admin/SchedulesAdminPage";
import { MembersAdminPage } from "@/features/admin/MembersAdminPage";
import { AppLayout } from "@/components/layout/AppLayout";
import { AdminRoute, ProtectedRoute } from "@/components/layout/guards";

// CHANGE: feature-based router replaces the demo's single monolithic App.jsx with conditional views
export default function App() {
  useEffect(() => {
    // CHANGE: 4 PM auto-dark theme carried over from the demo, applied once at boot
    applyTheme(initialTheme());
  }, []);

  return (
    <QueryClientProvider client={queryClient}>
      <ToastProvider>
        <BrowserRouter>
          <AuthProvider>
            <AppLayout>
              <Routes>
                <Route path="/" element={<PlansPage />} />
                <Route path="/login" element={<LoginPage />} />
                <Route path="/register" element={<RegisterPage />} />
                <Route path="/plans" element={<PlansPage />} />
                <Route
                  path="/book"
                  element={
                    <ProtectedRoute>
                      <BookPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="/dashboard"
                  element={
                    <ProtectedRoute>
                      <DashboardPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="/admin/plans"
                  element={
                    <AdminRoute>
                      <PlansAdminPage />
                    </AdminRoute>
                  }
                />
                <Route
                  path="/admin/members"
                  element={
                    <AdminRoute>
                      <MembersAdminPage />
                    </AdminRoute>
                  }
                />
                <Route
                  path="/admin/schedules"
                  element={
                    <AdminRoute>
                      <SchedulesAdminPage />
                    </AdminRoute>
                  }
                />
                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
            </AppLayout>
          </AuthProvider>
        </BrowserRouter>
      </ToastProvider>
    </QueryClientProvider>
  );
}
